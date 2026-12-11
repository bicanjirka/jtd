package td.enemy;

import td.damage.AttackOrigin;
import td.damage.DamageUnits;
import td.effect.EffectKind;
import td.enemy.MobMoments.Moment;
import td.path.Vec2;
import td.util.ThreadConfined;
import td.world.GameWorld;

import java.util.HashSet;
import java.util.List;
import java.util.OptionalInt;
import java.util.Set;
import java.util.stream.Stream;

/** How one mob's {@link SealRule seals} go: the shell it lies in, who fed it, and every seal it lay in. */
@ThreadConfined(value = ThreadConfined.Owner.GAME_LOOP)
public final class MobSeal implements MobMechanic {

    private final SealRule rule;
    /** The ids of those that fed the seal it lies in: membership only. */
    private final Set<Long> fed = new HashSet<>();

    private boolean open;
    private boolean whole;
    private int hurt;
    private int worth;
    /** Replaced whole at each change, so the frame build reads it as it is. */
    private List<Egg> eggs = List.of();

    MobSeal(SealRule rule) {
        this.rule = rule;
    }

    /** A feed at {@code tick} by one that stood {@code from}, in board pixels. */
    public record Feed(int tick, Vec2 from) {
    }

    /**
     * One seal it lay in.
     *
     * @param at        where it lay, in board pixels
     * @param brokenAt  the tick its shell broke, if it did
     * @param hatchedAt the tick it came out, if it has
     */
    public record Egg(Vec2 at, int sealedAt, List<Feed> feeds, OptionalInt brokenAt, OptionalInt hatchedAt) {

        public Egg {
            feeds = List.copyOf(feeds);
        }

        static Egg laid(Vec2 at, int tick) {
            return new Egg(at, tick, List.of(), OptionalInt.empty(), OptionalInt.empty());
        }

        Egg withFeed(Feed feed) {
            return new Egg(this.at, this.sealedAt, Stream.concat(this.feeds.stream(), Stream.of(feed)).toList(),
                    this.brokenAt, this.hatchedAt);
        }

        Egg withBrokenAt(int tick) {
            return new Egg(this.at, this.sealedAt, this.feeds, OptionalInt.of(tick), this.hatchedAt);
        }

        Egg withHatchedAt(int tick) {
            return new Egg(this.at, this.sealedAt, this.feeds, this.brokenAt, OptionalInt.of(tick));
        }
    }

    /** It lies sealed from {@code gameTime}: in a whole shell that nothing has fed. */
    void sealed(DefinedEnemyMob mob, int gameTime) {
        this.fed.clear();
        this.hurt = 0;
        this.worth = Math.max(1, Math.round(DamageUnits.ofPoints(mob.getMaxHealthPoints()) * this.rule.shell()));
        this.open = true;
        this.whole = true;
        this.eggs = Stream.concat(this.eggs.stream(), Stream.of(Egg.laid(new Vec2(mob.getX(), mob.getY()), gameTime))).toList();
    }

    /** Through the last tick of its seal: once the shell breaks it is given nothing more, and out of it, it hatched. */
    @Override
    public void follow(DefinedEnemyMob mob, GameWorld world, int gameTime) {
        if (!this.open) {
            return;
        }
        if (this.whole && this.hurt >= this.worth) {
            this.whole = false;
            this.replaceLast(this.eggs.getLast().withBrokenAt(gameTime));
        }
        if (this.whole) {
            mob.mend(this.rule.regrows() / this.rule.seal().durationTicks(), "regrown");
            this.feed(mob, world, gameTime);
        }
        if (!mob.hasEffect(EffectKind.SEALED)) {
            this.open = false;
            this.replaceLast(this.eggs.getLast().withHatchedAt(gameTime));
            mob.moments().record(Moment.HATCHED, gameTime);
        }
    }

    private void feed(DefinedEnemyMob mob, GameWorld world, int gameTime) {
        SealRule.Feeding feeding = this.rule.feeding();
        double reach = feeding.reachCells() * mob.cellSize();
        for (DefinedEnemyMob kin : world.enemies().allOnBoard()) {
            if (this.fed.size() >= feeding.most()) {
                return;
            }
            if (kin != mob && kin.definition().id().equals(feeding.kin().id()) && !this.fed.contains(kin.id())
                    && Math.hypot(kin.getX() - mob.getX(), kin.getY() - mob.getY()) <= reach) {
                mob.mend(feeding.share(), "fed");
                this.fed.add(kin.id());
                this.replaceLast(this.eggs.getLast().withFeed(new Feed(gameTime, new Vec2(kin.getX(), kin.getY()))));
            }
        }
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

    /** Every seal it lay in, the first first, the one it lies in last. */
    public List<Egg> eggs() {
        return this.eggs;
    }

    /** How many ticks a seal lasts. */
    public int term() {
        return this.rule.seal().durationTicks();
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
