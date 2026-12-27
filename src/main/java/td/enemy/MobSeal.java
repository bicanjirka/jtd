package td.enemy;

import td.damage.AttackOrigin;
import td.damage.DamageUnits;
import td.effect.DamageSink;
import td.effect.EffectKind;
import td.enemy.MobMoments.Moment;
import td.path.Vec2;
import td.term.TermNumbers;
import td.term.TermText;
import td.util.ThreadConfined;
import td.world.GameWorld;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Optional;
import java.util.OptionalInt;
import java.util.Set;
import java.util.stream.Stream;

/** How one mob's {@link SealRule seals} go: the shell it lies in, who is tied to it, and every seal it lay in. */
@ThreadConfined(value = ThreadConfined.Owner.GAME_LOOP)
public final class MobSeal implements MobMechanic {

    private final SealRule rule;
    private final AttackOrigin source = AttackOrigin.fresh();
    /** The ids of the kin within reach this tick: membership only. */
    private final Set<Long> near = new HashSet<>();

    /** The phase it last sealed itself in, 0 before its first seal. */
    private int sealedIn;
    private boolean open;
    private boolean whole;
    private int hurt;
    private int worth;
    /** Replaced whole at each change, so the frame build reads it as it is. */
    private List<Egg> eggs = List.of();

    MobSeal(SealRule rule) {
        this.rule = rule;
    }

    /**
     * One of its kin tied to a seal from {@code tick}, last seen {@code at}, in board pixels, until it was killed or walked
     * off, or the shell broke.
     *
     * @param kin the id of the one tied
     */
    public record Tie(long kin, int tick, Vec2 at, OptionalInt cutAt) {

        static Tie tied(long kin, int tick, Vec2 at) {
            return new Tie(kin, tick, at, OptionalInt.empty());
        }

        Tie movedTo(Vec2 to) {
            return new Tie(this.kin, this.tick, to, this.cutAt);
        }

        Tie cut(int at) {
            return this.cutAt.isPresent() ? this : new Tie(this.kin, this.tick, this.at, OptionalInt.of(at));
        }
    }

    /**
     * One seal it lay in.
     *
     * @param at        where it lay, in board pixels
     * @param ties      who was tied to it, in the order they came
     * @param brokenAt  the tick its shell broke, if it did
     * @param hatchedAt the tick it came out, if it has
     */
    public record Egg(Vec2 at, int sealedAt, List<Tie> ties, OptionalInt brokenAt, OptionalInt hatchedAt) {

        public Egg {
            ties = List.copyOf(ties);
        }

        static Egg laid(Vec2 at, int tick) {
            return new Egg(at, tick, List.of(), OptionalInt.empty(), OptionalInt.empty());
        }

        Egg withTies(List<Tie> now) {
            return new Egg(this.at, this.sealedAt, now, this.brokenAt, this.hatchedAt);
        }

        /** Its shell broke at {@code tick}, and every cord with it. */
        Egg withBrokenAt(int tick) {
            return new Egg(this.at, this.sealedAt, this.ties.stream().map(tie -> tie.cut(tick)).toList(), OptionalInt.of(tick),
                    this.hatchedAt);
        }

        Egg withHatchedAt(int tick) {
            return new Egg(this.at, this.sealedAt, this.ties, this.brokenAt, OptionalInt.of(tick));
        }
    }

    /** Through the last tick of its seal: once the shell breaks it is given nothing more, and out of it, it hatched. */
    @Override
    public void follow(DefinedEnemyMob mob, GameWorld world, int gameTime) {
        int phase = mob.life().phase().reached();
        if (!this.open && phase != this.sealedIn && this.rule.sealsIn().contains(phase)) {
            this.sealedIn = phase;
            this.seal(mob, gameTime);
            return;
        }
        if (!this.open) {
            return;
        }
        if (this.whole && this.hurt >= this.worth) {
            this.whole = false;
            mob.stats().guarded(FightGuard.none());
            this.replaceLast(this.eggs.getLast().withBrokenAt(gameTime));
        }
        if (this.whole) {
            mob.mend(this.rule.shell().regrows() / this.term(), "regrown");
            this.feed(mob, world, gameTime);
        }
        if (!mob.hasEffect(EffectKind.SEALED)) {
            this.open = false;
            mob.stats().guarded(FightGuard.none());
            this.replaceLast(this.eggs.getLast().withHatchedAt(gameTime));
            mob.moments().record(Moment.HATCHED, gameTime);
        }
    }

    /**
     * It lies sealed from {@code gameTime}, if the seal lands: in a whole shell that nothing is tied to, and those of its
     * retinue out of feeding reach fly in.
     */
    private void seal(DefinedEnemyMob mob, int gameTime) {
        mob.applyEffect(this.rule.seal().toEffect(DamageSink.none()).from(this.source));
        if (!mob.hasEffect(EffectKind.SEALED)) {
            return;
        }
        this.hurt = 0;
        this.worth = Math.max(1, Math.round(DamageUnits.ofPoints(mob.getMaxHealthPoints()) * this.rule.shell().worth()));
        this.open = true;
        this.whole = true;
        mob.stats().guarded(FightGuard.againstAll(this.rule.shell().taken()));
        this.eggs = Stream.concat(this.eggs.stream(), Stream.of(Egg.laid(new Vec2(mob.getX(), mob.getY()), gameTime))).toList();
        double reach = this.rule.feeding().reachCells() * mob.cellSize();
        mob.mechanics().find(MobAttendance.class).ifPresent(retinue -> retinue.callIn(mob, reach, this.rule.feeding().kin().flies()));
    }

    /**
     * Each kin within reach is tied while there is room, and each tied one that lives and stays within reach feeds its
     * share of the seal's tick; one that is gone or walked off is cut and never tied again in this seal.
     */
    private void feed(DefinedEnemyMob mob, GameWorld world, int gameTime) {
        SealRule.Feeding feeding = this.rule.feeding();
        double reach = feeding.reachCells() * mob.cellSize();
        List<Tie> ties = new ArrayList<>(this.eggs.getLast().ties());
        boolean changed = false;
        this.near.clear();
        for (DefinedEnemyMob kin : world.enemies().allOnBoard()) {
            if (kin == mob || !kin.definition().id().equals(feeding.kin().id())
                    || Math.hypot(kin.getX() - mob.getX(), kin.getY() - mob.getY()) > reach) {
                continue;
            }
            this.near.add(kin.id());
            Vec2 at = new Vec2(kin.getX(), kin.getY());
            int tied = indexOf(ties, kin.id());
            if (tied < 0 && ties.size() < feeding.most()) {
                ties.add(Tie.tied(kin.id(), gameTime, at));
                tied = ties.size() - 1;
                changed = true;
            }
            if (tied >= 0 && ties.get(tied).cutAt().isEmpty()) {
                mob.mend(feeding.share() / this.term(), "fed");
                if (!ties.get(tied).at().equals(at)) {
                    ties.set(tied, ties.get(tied).movedTo(at));
                    changed = true;
                }
            }
        }
        for (int i = 0; i < ties.size(); i++) {
            Tie tie = ties.get(i);
            if (tie.cutAt().isEmpty() && !this.near.contains(tie.kin())) {
                ties.set(i, tie.cut(gameTime));
                changed = true;
            }
        }
        if (changed) {
            this.replaceLast(this.eggs.getLast().withTies(ties));
        }
    }

    private static int indexOf(List<Tie> ties, long kin) {
        for (int i = 0; i < ties.size(); i++) {
            if (ties.get(i).kin() == kin) {
                return i;
            }
        }
        return -1;
    }

    private void replaceLast(Egg egg) {
        this.eggs = Stream.concat(this.eggs.stream().limit(this.eggs.size() - 1L), Stream.of(egg)).toList();
    }

    @Override
    public void hurtBy(DefinedEnemyMob mob, AttackOrigin attacker, int units) {
        if (this.open && this.whole) {
            this.hurt += units;
        }
    }

    @Override
    public Optional<TraitEntry> traitEntry(DefinedEnemyMob mob) {
        TermText rule = TermText.of("while it lies sealed in a whole shell, only " + TermNumbers.percent(this.rule.shell().taken())
                + " of each hit gets through, damage over time and true damage as much as any");
        if (!this.open || !this.whole) {
            return Optional.of(TraitEntry.of(TraitTerm.AMBER_SHELL, rule).asDormant());
        }
        return Optional.of(TraitEntry.of(TraitTerm.AMBER_SHELL, rule.plus("; " + TermNumbers.percent(this.shellLeft())
                + " of the shell is left")));
    }

    /** Every seal it lay in, the first first, the one it lies in last. */
    public List<Egg> eggs() {
        return this.eggs;
    }

    /** How many ticks a seal lasts. */
    public int term() {
        return this.rule.seal().durationTicks();
    }

    /** How much of each hit gets through its shell while it is whole. */
    float letsThrough() {
        return this.rule.shell().taken();
    }

    /** Whether it lies sealed now. */
    public boolean isSealed() {
        return this.open;
    }

    /** How much of the shell it lies in is left, 1 whole to 0 broken; 0 when it lies in none. */
    public float shellLeft() {
        return this.open && this.whole ? Math.clamp(1f - (float) this.hurt / this.worth, 0f, 1f) : 0f;
    }
}
