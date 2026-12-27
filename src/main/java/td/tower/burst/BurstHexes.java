package td.tower.burst;

import td.damage.Damage;
import td.damage.DamageUnits;
import td.effect.DamageSink;
import td.effect.Effect;
import td.effect.EffectKind;
import td.enemy.EnemyMob;
import td.enemy.EnemyRegistry;
import td.path.Vec2;
import td.tower.Arrivals;
import td.tower.MomentMemory;
import td.tower.ShotFlight;
import td.tower.TowerHits;
import td.tower.TowerSite;
import td.tower.TowerStatPublisher;
import td.tower.TurnClock;
import td.tower.targeting.InRangeTargetQuery;
import td.tower.targeting.SoonestOutSelector;
import td.util.ThreadConfined;
import td.util.TickRate;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.function.Supplier;
import java.util.stream.Stream;

/**
 * The Hexer's hexes: the curses a cast sends and a Blight Cloud forks, each laid as it arrives, and the
 * {@link HexKeeper} that watches every hex laid and pays it out or jumps it on. What is on its way and watched is fight
 * state, which {@link #endFight()} replaces whole; the bites and strikes outlast a wave's end.
 */
@ThreadConfined(value = ThreadConfined.Owner.GAME_LOOP)
final class BurstHexes {

    private static final float CURSE_CELLS_PER_TICK = 0.35f;

    private final TowerSite site;
    private final TurnClock clock;
    private final EnemyRegistry enemies;
    private final TowerStatPublisher published;
    private final TowerHits hits;
    private final Supplier<BurstSpec> spec;
    private final Hexing hexing = new Hexing();
    private final List<DoomBite> bites = new ArrayList<>();
    private final List<BacklashStrike> strikes = new ArrayList<>();
    private Cursing cursing = new Cursing(this.hexing);

    /** The hexes of a Hexer at {@code site}, whose owned mechanics make {@code spec} now. */
    BurstHexes(TowerSite site, TurnClock clock, EnemyRegistry enemies, TowerStatPublisher published, TowerHits hits,
               Supplier<BurstSpec> spec) {
        this.site = site;
        this.clock = clock;
        this.enemies = enemies;
        this.published = published;
        this.hits = hits;
        this.spec = spec;
    }

    /** What the hexes it watches pay out as they end, and where they jump as their carriers are killed. */
    void keep(HexSpec hexes) {
        this.bites.removeIf(bite -> MomentMemory.forgets(bite.tick(), this.clock.now()));
        this.strikes.removeIf(strike -> MomentMemory.forgets(strike.tick(), this.clock.now()));
        this.cursing.hexKeeper.doTick(hexes);
        this.cursing.effigyKeeper.doTick(HexSpec.bare());
    }

    /**
     * Lays every hex on each of {@code enemies} at once, as its node gives it and no other changes it: an Effigy's, kept
     * apart from those its Hexer casts, so they mark nobody and take no place among the ones it may hold.
     */
    void layBare(List<EnemyMob> enemies) {
        for (EnemyMob enemy : enemies) {
            HexRoster.ALL.forEach(hex -> this.lay(hex, enemy, Dose.cast(ticksOf(hex), false), this.cursing.effigyKeeper));
        }
    }

    private static int ticksOf(Hex hex) {
        return Math.round(hex.seconds() * TickRate.TICKS_PER_SECOND);
    }

    /** Each hex it holds on a living enemy, as strong as {@code hexes} make it, its Effigies' as strong as they are bare. */
    List<HexHold> held(HexSpec hexes) {
        List<HexHold> own = this.cursing.hexKeeper.held(hexes);
        List<HexHold> ofEffigies = this.cursing.effigyKeeper.held(HexSpec.bare());
        return ofEffigies.isEmpty() ? own : Stream.concat(own.stream(), ofEffigies.stream()).toList();
    }

    /** The Dooms that paid out in the last moments. */
    List<DoomBite> recentBites() {
        return List.copyOf(this.bites);
    }

    /** The Backlash strikes of the last moments. */
    List<BacklashStrike> recentStrikes() {
        return List.copyOf(this.strikes);
    }

    /**
     * A cast of {@code hex}: up to {@code hexes}' curses a cast, each at an enemy in {@code inReach} the hex picks, one
     * pick per enemy; {@code marks} as a spell. A hex it holds one a curse at a time sends only as many as it lacks of
     * that, counting those on their way. Tells whether it found any.
     */
    boolean cast(Hex hex, List<EnemyMob> inReach, HexSpec hexes, boolean marks) {
        int curses = hex.heldOneACurse() ? hexes.cursesPerCast() - this.holding(hex.kind()) : hexes.cursesPerCast();
        List<EnemyMob> left = new ArrayList<>(inReach);
        List<EnemyMob> cursed = new ArrayList<>();
        for (int i = 0; i < curses; i++) {
            Optional<EnemyMob> target = hex.target(left);
            if (target.isEmpty()) {
                break;
            }
            cursed.add(target.get());
            left.remove(target.get());
        }
        Vec2 from = BurstFlight.centerOf(this.site);
        cursed.forEach(target -> this.sendCurse(hex, from, target, Dose.cast(ticksOf(hex), marks)));
        return !cursed.isEmpty();
    }

    /** How many hexes of {@code kind} it holds on living enemies or has on their way. */
    private int holding(EffectKind kind) {
        return this.cursing.hexKeeper.holding(kind)
                + (int) this.cursing.curses.stream().filter(pending -> pending.curse().kind() == kind).count();
    }

    /** Sends {@code hex} from {@code from} to {@code target}; it takes hold when it arrives. */
    private void sendCurse(Hex hex, Vec2 from, EnemyMob target, Dose dose) {
        Curse curse = new Curse(hex.kind(), from, target, this.flightOver(from, target.position()));
        PendingCurse pending = PendingCurse.of(curse, hex, dose);
        this.cursing.curses.add(hex.kind() == EffectKind.BLIGHT
                ? pending.withForkAt(Math.max(curse.flight().firedAt(), curse.flight().landsAt()
                        - (int) Math.ceil(HexSpec.CLOUD_FORK_CELLS / CURSE_CELLS_PER_TICK)))
                : pending);
    }

    private ShotFlight flightOver(Vec2 from, Vec2 to) {
        return BurstFlight.over(this.clock, this.site, from, to, CURSE_CELLS_PER_TICK);
    }

    /**
     * With Blight Cloud, a Blight curse that is {@code CLOUD_FORK_CELLS} short of its enemy forks: it picks the enemies
     * around its target that would leave soonest, and a curse of its own leaves the fork point for each, while it flies
     * on to its target.
     */
    void forkClouds(HexSpec hexes) {
        if (!hexes.cloud()) {
            return;
        }
        int now = this.clock.now();
        List<PendingCurse> curses = this.cursing.curses;
        for (int i = 0; i < curses.size(); i++) {
            PendingCurse pending = curses.get(i);
            if (pending.forkAt() > now) {
                continue;
            }
            curses.set(i, pending.unforking());
            EnemyMob target = pending.curse().target();
            if (!target.validTarget()) {
                continue;
            }
            ShotFlight flight = pending.curse().flight();
            double flown = Math.min(1d, (double) (now - flight.firedAt()) / Math.max(1, flight.landsAt() - flight.firedAt()));
            Vec2 from = pending.curse().from();
            Vec2 at = new Vec2(from.x() + (target.getX() - from.x()) * flown, from.y() + (target.getY() - from.y()) * flown);
            List<EnemyMob> around = new ArrayList<>(InRangeTargetQuery.around(target, HexSpec.CLOUD_CELLS * this.site.cellPixels())
                    .matching(this.enemies).stream()
                    .filter(enemy -> enemy != target && !enemy.isDead())
                    .toList());
            for (int taken = 0; taken < HexSpec.CLOUD_TARGETS; taken++) {
                Optional<EnemyMob> next = new SoonestOutSelector().selectFrom(around);
                next.ifPresent(enemy -> curses.add(PendingCurse.of(new Curse(pending.curse().kind(), at, enemy,
                        this.flightOver(at, enemy.position())), pending.hex(), pending.dose())));
                next.ifPresent(around::remove);
            }
        }
    }

    /** Every curse that arrives now takes hold; one whose enemy is gone is lost. */
    void landArrived(HexSpec hexes) {
        Arrivals.takeDue(this.cursing.curses, curse -> curse.curse().flight().landsAt(), this.clock.now())
                .forEach(curse -> this.landCurse(curse, hexes));
    }

    private void landCurse(PendingCurse pending, HexSpec hexes) {
        EnemyMob target = pending.curse().target();
        if (!target.validTarget()) {
            return;
        }
        int ticks = pending.dose().ticks();
        if (this.lay(pending.hex(), target, pending.dose(), this.cursing.hexKeeper) && hexes.choking()) {
            this.hits.apply(target, sink -> Effect.silenced(ticks, sink));
        }
    }

    /** Puts {@code hex} on {@code target} for {@code keeper} to watch; tells whether it took hold. */
    private boolean lay(Hex hex, EnemyMob target, Dose dose, HexKeeper keeper) {
        boolean anothers = keeper.anothersDoom(target, hex.kind());
        int ticks = dose.ticks();
        hex.lay(target, ticks, dose.grownSlow(), new Laying());
        if (!target.hasEffect(hex.kind())) {
            return false;
        }
        if (!anothers) {
            dose.record(keeper, target, hex.kind());
        }
        if (dose.marks()) {
            this.hits.apply(target, sink -> Effect.vulnerable(1, ticks, sink));
        }
        return true;
    }

    /** The curses on their way. */
    List<Curse> cursesInFlight() {
        return this.cursing.curses.stream().map(PendingCurse::curse).toList();
    }

    /** A wave's end: no curse on its way and no hex watched. */
    void endFight() {
        this.cursing = new Cursing(this.hexing);
    }

    /** What a hex puts on an enemy as it lands. */
    private final class Laying implements HexHand {

        @Override
        public void curse(EnemyMob target, EffectKind kind, int ticks) {
            BurstHexes.this.hits.apply(target, sink -> Effect.hex(kind, ticks, sink));
        }

        @Override
        public void backlash(EnemyMob target, int ticks, float points) {
            float units = DamageUnits.ofPoints(points);
            BurstHexes.this.hits.apply(target, sink -> Effect.backlash(ticks, units, this.striking(target, sink)));
        }

        /** {@code sink}, telling each strike it deals to {@code target}. */
        private DamageSink striking(EnemyMob target, DamageSink sink) {
            return damage -> {
                BurstHexes.this.strikes.add(new BacklashStrike(target, HexKeeper.share(target, damage.amount()), BurstHexes.this.clock.now()));
                sink.apply(damage);
            };
        }

        @Override
        public void blight(EnemyMob target, int ticks, float slowPerTick, float start) {
            float held = target.activeEffect(EffectKind.BLIGHT).map(Effect::grownSlow).orElse(0f);
            BurstHexes.this.hits.apply(target, sink -> Effect.blight(ticks, slowPerTick, start, held, sink));
        }

        @Override
        public void poison(EnemyMob target, float points) {
            Damage fuel = Damage.physical(DamageUnits.ofPoints(points));
            BurstHexes.this.hits.apply(target, sink -> Effect.poison(fuel, sink));
        }
    }

    /** What its hexes may make it do as they pay out. */
    private final class Hexing implements HexCaster {

        @Override
        public void payDoom(EnemyMob target, Damage damage, boolean ranItsTime) {
            BurstHexes.this.bites.add(new DoomBite(target, HexKeeper.doomShare(target, damage.amount()),
                    BurstHexes.this.clock.now(), ranItsTime));
            BurstHexes.this.hits.land(target, damage, BurstHexes.this.published.stats().attack().withoutCrits().asShadow());
        }

        @Override
        public float distance(float cells) {
            return cells * BurstHexes.this.site.cellPixels();
        }

        @Override
        public EnemyRegistry enemies() {
            return BurstHexes.this.enemies;
        }

        // A hex starts only from a cast that costs Souls, so one jumping on is still a spell's.
        @Override
        public void jump(HexJump jump) {
            HexRoster.ALL.stream().filter(hex -> hex.kind() == jump.hex().kind()).findFirst().ifPresent(hex ->
                    BurstHexes.this.sendCurse(hex, jump.from(), jump.to(), Dose.jumped(jump.hex().castTicks(),
                            jump.grownSlow(), jump.hex().stored(), BurstHexes.this.spec.get().spellsMark())));
        }
    }

    /** A curse on its way, and the tick it forks on, for a Blight that a cloud may fork. */
    private record PendingCurse(Curse curse, Hex hex, Dose dose, int forkAt) {

        static final int NEVER = Integer.MAX_VALUE;

        static PendingCurse of(Curse curse, Hex hex, Dose dose) {
            return new PendingCurse(curse, hex, dose, NEVER);
        }

        PendingCurse withForkAt(int tick) {
            return new PendingCurse(this.curse, this.hex, this.dose, tick);
        }

        PendingCurse unforking() {
            return this.withForkAt(NEVER);
        }
    }

    /**
     * How long a hex lasts as cast, the slow it starts from, for one that jumped on from a dead carrier the damage it
     * recorded there, and whether it leaves its carrier Vulnerable while it lasts.
     */
    private record Dose(int ticks, float grownSlow, boolean jumped, long stored, boolean marks) {

        static Dose cast(int ticks, boolean marks) {
            return new Dose(ticks, 0f, false, 0, marks);
        }

        static Dose jumped(int ticks, float grownSlow, long stored, boolean marks) {
            return new Dose(ticks, grownSlow, true, stored, marks);
        }

        void record(HexKeeper keeper, EnemyMob target, EffectKind kind) {
            if (this.jumped) {
                keeper.recordJump(target, kind, this.ticks, this.stored);
            } else {
                keeper.record(target, kind, this.ticks);
            }
        }
    }

    /**
     * The curses on their way, the keeper of the hexes they laid and that of the ones its Effigies laid; a wave's end
     * replaces it whole.
     */
    @ThreadConfined(value = ThreadConfined.Owner.GAME_LOOP)
    private static final class Cursing {
        private final List<PendingCurse> curses = new ArrayList<>();
        private final HexKeeper hexKeeper;
        private final HexKeeper effigyKeeper;

        private Cursing(HexCaster caster) {
            this.hexKeeper = new HexKeeper(caster);
            this.effigyKeeper = new HexKeeper(caster);
        }
    }
}
