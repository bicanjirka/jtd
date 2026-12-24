package td.tower.aerie;

import td.board.BoardGeometry;
import td.damage.Damage;
import td.damage.DamageUnits;
import td.effect.Effect;
import td.effect.IceKind;
import td.effect.StackingDebuff;
import td.enemy.EnemyInspection;
import td.enemy.EnemyMob;
import td.enemy.EnemyRegistry;
import td.enemy.ExitWatch;
import td.path.Vec2;
import td.tower.AbilityBars;
import td.tower.IceLedger;
import td.tower.TowerHits;
import td.tower.TowerSite;
import td.tower.TowerStat;
import td.tower.TowerStatPublisher;
import td.tower.TowerStats;
import td.tower.TurnClock;
import td.tower.spell.AimRefusal;
import td.util.ThreadConfined;

import java.util.ArrayList;
import java.util.Collections;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Optional;
import java.util.OptionalInt;
import java.util.Set;
import java.util.function.Supplier;
import java.util.stream.Stream;

/**
 * The spell of an Aerie's stone: what charges its bar, the cast the player makes, and the eagles and rings of ice on
 * their way, which go on while the tower is frozen. What is on its way is fight state, which {@link #endFight}
 * replaces whole; the bar is the stone's own, kept from wave to wave.
 */
@ThreadConfined(value = ThreadConfined.Owner.GAME_LOOP)
final class AerieSpells implements SpellMarks {

    /** A ring's ice is Ruby's: the one that holds an enemy immune to freezing. */
    private static final MissileKind RING_ICE = MissileKind.RUBY;

    private final TowerSite site;
    private final TurnClock clock;
    private final EnemyRegistry enemies;
    private final ExitWatch exitWatch;
    private final TowerHits hits;
    private final TowerStatPublisher published;
    private final AbilityBars abilityBars;
    private final AerieIce ice;
    private final AerieBrood brood;
    /** How far a ring grows before it has passed every place on the board, in pixels. */
    private final float boardReach;
    private final Supplier<AerieSpec> spec;
    private Flights flights = new Flights();
    /** Rings whose fight ended while they grew: they go on off the board, where they are seen, and do nothing more. */
    private final List<Ring> spent = new ArrayList<>();
    /** The tick a spell was last cast on, while this fight lasts. */
    private OptionalInt castOn = OptionalInt.empty();

    AerieSpells(TowerSite site, TurnClock clock, EnemyRegistry enemies, ExitWatch exitWatch, TowerHits hits,
                TowerStatPublisher published, AbilityBars abilityBars, AerieIce ice, AerieBrood brood,
                BoardGeometry board, Supplier<AerieSpec> spec) {
        this.site = site;
        this.clock = clock;
        this.enemies = enemies;
        this.exitWatch = exitWatch;
        this.hits = hits;
        this.published = published;
        this.abilityBars = abilityBars;
        this.ice = ice;
        this.brood = brood;
        this.boardReach = farthestCorner(site, board) + site.cellPixels();
        this.spec = spec;
    }

    private static float farthestCorner(TowerSite site, BoardGeometry board) {
        double across = Math.max(site.centerX(), board.pixelWidth() - site.centerX());
        double down = Math.max(site.centerY(), board.pixelHeight() - site.centerY());
        return (float) Math.hypot(across, down);
    }

    /** A freeze a missile of the tower landed: as much into the spell's bar as {@code spec} says. */
    void earnFreeze(AerieSpec spec) {
        if (spec.charge().charges()) {
            this.abilityBars.earn(spec.charge().perFreeze());
        }
    }

    /** A tick its Alarm sounded on: as much into the spell's bar as {@code spec} says. */
    void earnAlarmTick(AerieSpec spec) {
        if (spec.charge().charges()) {
            this.abilityBars.earn(spec.charge().perAlarmTick());
        }
    }

    /** Whether what a spell sent is still out: eagles flying or carrying, or a ring growing. */
    boolean atWork() {
        return !this.flights.eagles.isEmpty() || !this.flights.rings.isEmpty();
    }

    /** Whether a spell was cast on {@code tick}. */
    boolean castOn(int tick) {
        return this.castOn.isPresent() && this.castOn.getAsInt() == tick;
    }

    /** Whether an enemy the tower may aim at stands in its range now. */
    boolean seesAnEnemy() {
        return this.spec.get().reach().seesAnyOf(this.enemies);
    }

    /**
     * Whether eagles may take {@code enemy}: one a tower may aim at, as a visible query asks, within {@code nearCells}
     * of its exit along its lane, of a rank others may sway, and none another tower's eagles carry already.
     */
    boolean eaglesMayTake(EnemyMob enemy, float nearCells) {
        return this.refusalOf(enemy, nearCells).isEmpty();
    }

    /** Why eagles may not take {@code enemy} within {@code nearCells} of its exit, if they may not. */
    Optional<AimRefusal> refusalOf(EnemyMob enemy, float nearCells) {
        if (!enemy.canBeTargeted()) {
            return Optional.of(AimRefusal.UNSEEN);
        }
        if (!enemy.getRank().swayedByOthers()) {
            return Optional.of(AimRefusal.UNMOVED);
        }
        if (enemy.isCarried()) {
            return Optional.of(AimRefusal.CARRIED);
        }
        return enemy.distanceToExit() <= nearCells * this.site.cellPixels() ? Optional.empty()
                : Optional.of(AimRefusal.FAR_FROM_EXIT);
    }

    /** The enemy the tower's own eye would send eagles for: the nearest its exit of those at their lane's end. */
    Optional<EnemyMob> prey(float nearCells) {
        return this.exitWatch.nearestItsExit(this.clock.now(), enemy -> this.eaglesMayTake(enemy, nearCells));
    }

    /**
     * Sends eagles at {@code flyCells} cells a second for {@code prey}, to carry it back {@code backCells} along its
     * lane at {@code carryCells} a second.
     */
    void sendEagles(EnemyMob prey, float flyCells, float backCells, float carryCells) {
        int tick = this.clock.now();
        Vec2 nest = new Vec2(this.site.centerX(), this.site.centerY());
        float flies = this.site.pixelsPerTick(flyCells);
        int ticks = Math.max(1, (int) Math.ceil(distance(nest, prey.position()) / flies));
        // Taken on its own advance the tick the eagles come, which runs before the tower's turn.
        prey.carryBack(ticks - 1, backCells * this.site.cellPixels(), this.site.pixelsPerTick(carryCells));
        this.flights.eagles.add(new Eagles(prey, nest, tick, tick + ticks, flies));
        this.castOn = OptionalInt.of(tick);
    }

    /** Sends a ring growing at {@code cellsPerSecond} from the tower, dealing {@code points} to each enemy it passes. */
    void sendRing(float cellsPerSecond, float points) {
        int tick = this.clock.now();
        this.flights.rings.add(new Ring(new Vec2(this.site.centerX(), this.site.centerY()), tick,
                this.site.pixelsPerTick(cellsPerSecond), Damage.magic(DamageUnits.ofPoints(points)),
                this.published.stats()));
        this.castOn = OptionalInt.of(tick);
    }

    /**
     * One tick of what is on its way: each ring grows and strikes whoever it passes, with the tower's Release and
     * Feeding counting its freezes; eagles whose enemy fell or was set down turn home, and those home are gone.
     */
    void settle() {
        Flights now = this.flights;
        if (now.rings.isEmpty() && now.eagles.isEmpty() && this.spent.isEmpty()) {
            return;
        }
        int tick = this.clock.now();
        this.spent.removeIf(ring -> ring.radiusAt(tick) >= this.boardReach);
        AerieSpec spec = this.spec.get();
        now.rings.removeIf(ring -> this.grow(ring, tick, spec));
        now.eagles.removeIf(eagles -> eagles.settle(tick));
    }

    /** {@code ring} at {@code tick}: it strikes everyone it has come to; whether it has passed the whole board. */
    private boolean grow(Ring ring, int tick, AerieSpec spec) {
        float radius = ring.radiusAt(tick);
        float reach2 = radius * radius;
        // One walk over the enemies, with no list of them: a ring grows on every tick until it has crossed the board.
        for (EnemyMob enemy : this.enemies.getEnemies()) {
            double dx = enemy.getX() - ring.center.x();
            double dy = enemy.getY() - ring.center.y();
            if (dx * dx + dy * dy < reach2 && enemy.validTarget() && ring.passed.add(enemy)) {
                this.strike(enemy, ring, spec);
            }
        }
        return radius >= this.boardReach;
    }

    /**
     * The ring passes {@code enemy}: its damage, then, unless that killed it, a freeze for the tower's freeze time that
     * no immunity and no Shield keeps off, as long without healing, and one Unravel. A new freeze counts for Release
     * and Feeding, and charges nothing.
     */
    private void strike(EnemyMob enemy, Ring ring, AerieSpec spec) {
        Optional<IceKind> iceBefore = IceLedger.iceOn(enemy);
        this.hits.land(enemy, ring.damage, ring.stats.attack().withoutCrits());
        if (enemy.isDead()) {
            return;
        }
        int ticks = Math.round(ring.stats.value(TowerStat.FREEZE_DURATION));
        this.hits.apply(enemy, sink -> Effect.freeze(ticks, RING_ICE.ice(), sink));
        this.hits.apply(enemy, sink -> Effect.withered(ticks, sink));
        this.hits.applyStacks(enemy, StackingDebuff.UNRAVELED, 1);
        if (this.ice.froze(enemy, RING_ICE, ring.stats, iceBefore)) {
            this.brood.countFreeze(spec);
        }
    }

    @Override
    public List<EaglesMark> eagles() {
        List<Eagles> eagles = this.flights.eagles;
        if (eagles.isEmpty()) {
            return List.of();
        }
        int tick = this.clock.now();
        return eagles.stream().map(each -> each.mark(tick)).toList();
    }

    @Override
    public List<RingMark> rings() {
        List<Ring> rings = this.flights.rings;
        return rings.isEmpty() && this.spent.isEmpty() ? List.of()
                : Stream.concat(this.spent.stream(), rings.stream()).map(ring -> new RingMark(ring.center, ring.castAt, ring.pixelsPerTick, this.boardReach)).toList();
    }

    /** A wave's end: nothing on its way but a ring, which goes on spent. */
    void endFight() {
        this.spent.addAll(this.flights.rings);
        this.flights = new Flights();
        this.castOn = OptionalInt.empty();
    }

    private static double distance(Vec2 from, Vec2 to) {
        return Math.hypot(to.x() - from.x(), to.y() - from.y());
    }

    /** What a fight sends out; a wave's end replaces it whole. */
    private static final class Flights {
        private final List<Eagles> eagles = new ArrayList<>();
        private final List<Ring> rings = new ArrayList<>();
    }

    /**
     * A ring growing from {@code center}, cast on tick {@code castAt}, striking with the stats it was cast with; whom it
     * has passed already only answers membership.
     */
    private static final class Ring {
        private final Vec2 center;
        private final int castAt;
        private final float pixelsPerTick;
        private final Damage damage;
        private final TowerStats stats;
        private final Set<EnemyMob> passed = Collections.newSetFromMap(new IdentityHashMap<>());

        Ring(Vec2 center, int castAt, float pixelsPerTick, Damage damage, TowerStats stats) {
            this.center = center;
            this.castAt = castAt;
            this.pixelsPerTick = pixelsPerTick;
            this.damage = damage;
            this.stats = stats;
        }

        float radiusAt(int tick) {
            return (tick - this.castAt) * this.pixelsPerTick;
        }
    }

    /** Eagles sent from {@code nest} for {@code prey}, coming on tick {@code arrivesAt}, flying home once it is set down. */
    @ThreadConfined(value = ThreadConfined.Owner.GAME_LOOP)
    private static final class Eagles {
        private final EnemyMob prey;
        private final Vec2 nest;
        private final int leftAt;
        private final int arrivesAt;
        private final float pixelsPerTick;
        /** Where they turned home, and when; empty while they are out. */
        private Optional<EaglesMark> home = Optional.empty();

        Eagles(EnemyMob prey, Vec2 nest, int leftAt, int arrivesAt, float pixelsPerTick) {
            this.prey = prey;
            this.nest = nest;
            this.leftAt = leftAt;
            this.arrivesAt = arrivesAt;
            this.pixelsPerTick = pixelsPerTick;
        }

        /**
         * Holds their enemy up while they fly for it or carry it, so a carry ends where it is once the tower is sold;
         * turns home once it is gone, a hatched one too, or is set down; whether they are home on {@code tick}.
         */
        boolean settle(int tick) {
            if (this.home.isEmpty() && (this.prey.fate() != EnemyInspection.Fate.ALIVE || tick >= this.arrivesAt && !this.prey.isCarried())) {
                Vec2 from = this.prey.position();
                int ticks = Math.max(1, (int) Math.ceil(distance(from, this.nest) / this.pixelsPerTick));
                this.home = Optional.of(new EaglesMark(from, this.nest, tick, tick + ticks));
            }
            if (this.home.isEmpty()) {
                this.prey.holdUp();
            }
            return this.home.filter(flight -> tick >= flight.arrivesAt()).isPresent();
        }

        EaglesMark mark(int tick) {
            return this.home.orElseGet(() -> {
                Vec2 at = this.prey.position();
                return tick < this.arrivesAt ? new EaglesMark(this.nest, at, this.leftAt, this.arrivesAt)
                        : new EaglesMark(at, at, tick, tick);
            });
        }
    }
}
