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

/**
 * The Hexer's hexes: the curses a cast sends and a Blight Cloud forks, each laid as it arrives, and the
 * {@link HexKeeper} that watches every hex laid and pays it out or jumps it on. What is on its way and watched is fight
 * state, which {@link #endFight()} replaces whole.
 */
@ThreadConfined(value = ThreadConfined.Owner.GAME_LOOP)
final class BurstHexes {

    private static final float CURSE_CELLS_PER_TICK = 0.35f;
    /** How long a Doom's bite and a Backlash strike are told about after they happen. */
    private static final int MOMENT_TICKS = Math.round(TickRate.TICKS_PER_SECOND);

    private final TowerSite site;
    private final TurnClock clock;
    private final EnemyRegistry enemies;
    private final TowerStatPublisher published;
    private final TowerHits hits;
    private final Supplier<BurstSpec> spec;
    private final Hexing hexing = new Hexing();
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
        int since = this.clock.now() - MOMENT_TICKS;
        this.cursing.bites.removeIf(bite -> bite.tick() < since);
        this.cursing.strikes.removeIf(strike -> strike.tick() < since);
        this.cursing.hexKeeper.doTick(hexes);
    }

    /** Each hex it holds on a living enemy, as strong as {@code hexes} make it. */
    List<HexHold> held(HexSpec hexes) {
        return this.cursing.hexKeeper.watched().stream()
                .map(watched -> new HexHold(watched.enemy(), watched.kind(), strength(watched, hexes),
                        watched.enemy().activeEffect(watched.kind()).map(Effect::remainingTicks).orElse(0)))
                .toList();
    }

    private static float strength(HexLedger.Watched watched, HexSpec hexes) {
        if (watched.kind() == EffectKind.DOOM) {
            return share(watched.enemy(), Math.round(watched.stored() * hexes.doomShare()));
        }
        if (watched.kind() == EffectKind.BLIGHT) {
            return Math.clamp(watched.enemy().activeEffect(EffectKind.BLIGHT).map(Effect::grownSlow).orElse(0f)
                    / BlightHex.SLOW_AT_END, 0f, 1f);
        }
        return 0f;
    }

    /** {@code units} against {@code enemy}'s maximum health, at most {@code 1}. */
    private static float share(EnemyMob enemy, long units) {
        return Math.min(1f, (float) units / Math.max(1, DamageUnits.ofPoints(enemy.getMaxHealthPoints())));
    }

    /** The Dooms that paid out in the last second. */
    List<DoomBite> recentBites() {
        return List.copyOf(this.cursing.bites);
    }

    /** The Backlash strikes of the last second. */
    List<BacklashStrike> recentStrikes() {
        return List.copyOf(this.cursing.strikes);
    }

    /**
     * A cast of {@code hex}: up to {@code hexes}' curses a cast, each at an enemy in {@code inReach} the hex picks, one
     * pick per enemy; {@code marks} as a spell. Tells whether it found any.
     */
    boolean cast(Hex hex, List<EnemyMob> inReach, HexSpec hexes, boolean marks) {
        List<EnemyMob> left = new ArrayList<>(inReach);
        List<EnemyMob> cursed = new ArrayList<>();
        for (int i = 0; i < hexes.cursesPerCast(); i++) {
            Optional<EnemyMob> target = hex.target(left);
            if (target.isEmpty()) {
                break;
            }
            cursed.add(target.get());
            left.remove(target.get());
        }
        Vec2 from = BurstFlight.centerOf(this.site);
        int ticks = Math.round(hex.seconds() * TickRate.TICKS_PER_SECOND);
        cursed.forEach(target -> this.sendCurse(hex, from, target, Dose.cast(ticks, marks)));
        return !cursed.isEmpty();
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
            if (target.isDead()) {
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

    /** Every curse that arrives now takes hold; one whose enemy died is lost. */
    void landArrived(HexSpec hexes) {
        Arrivals.takeDue(this.cursing.curses, curse -> curse.curse().flight().landsAt(), this.clock.now())
                .forEach(curse -> this.landCurse(curse, hexes));
    }

    private void landCurse(PendingCurse pending, HexSpec hexes) {
        EnemyMob target = pending.curse().target();
        if (target.isDead()) {
            return;
        }
        Hex hex = pending.hex();
        int ticks = pending.dose().ticks();
        hex.lay(target, ticks, pending.dose().grownSlow(), new Laying());
        if (!target.hasEffect(hex.kind())) {
            return;
        }
        if (pending.dose().jumped()) {
            this.cursing.hexKeeper.recordJump(target, hex.kind(), ticks, pending.dose().stored());
        } else {
            this.cursing.hexKeeper.record(target, hex.kind(), ticks);
        }
        if (pending.dose().marks()) {
            this.hits.apply(target, sink -> Effect.vulnerable(1, ticks, sink));
        }
        if (hexes.choking()) {
            this.hits.apply(target, sink -> Effect.silenced(ticks, sink));
        }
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
            BurstHexes.this.hits.apply(target, sink -> Effect.hex(kind, ticks,
                    kind == EffectKind.BACKLASH ? this.striking(target, sink) : sink));
        }

        /** {@code sink}, telling each strike it deals to {@code target}. */
        private DamageSink striking(EnemyMob target, DamageSink sink) {
            List<BacklashStrike> strikes = BurstHexes.this.cursing.strikes;
            return damage -> {
                strikes.add(new BacklashStrike(target, share(target, damage.amount()), BurstHexes.this.clock.now()));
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
            Damage fuel = Damage.magic(DamageUnits.ofPoints(points));
            BurstHexes.this.hits.apply(target, sink -> Effect.poison(fuel, sink));
        }
    }

    /** What its hexes may make it do as they pay out. */
    private final class Hexing implements HexCaster {

        @Override
        public void payDoom(EnemyMob target, Damage damage, boolean ranItsTime) {
            BurstHexes.this.cursing.bites.add(new DoomBite(target, share(target, damage.amount()),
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
            BurstUpgrades.HEXES.stream().filter(hex -> hex.kind() == jump.hex().kind()).findFirst().ifPresent(hex ->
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
    }

    /**
     * The curses on their way, the keeper of the hexes laid and their latest bites and strikes; a wave's end replaces it
     * whole.
     */
    @ThreadConfined(value = ThreadConfined.Owner.GAME_LOOP)
    private static final class Cursing {
        private final List<PendingCurse> curses = new ArrayList<>();
        private final List<DoomBite> bites = new ArrayList<>();
        private final List<BacklashStrike> strikes = new ArrayList<>();
        private final HexKeeper hexKeeper;

        private Cursing(HexCaster caster) {
            this.hexKeeper = new HexKeeper(caster);
        }
    }
}
