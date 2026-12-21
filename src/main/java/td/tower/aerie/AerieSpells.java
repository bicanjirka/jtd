package td.tower.aerie;

import td.board.BoardGeometry;
import td.damage.Damage;
import td.damage.DamageUnits;
import td.effect.Effect;
import td.effect.IceKind;
import td.effect.StackingDebuff;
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
import td.tower.ability.AbilityCharge;
import td.util.ThreadConfined;

import java.util.ArrayList;
import java.util.Collections;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.function.Predicate;
import java.util.function.Supplier;

/**
 * The spell of an Aerie's stone: what charges its bar, the cast once the bar is full, and the eagles and rings of ice
 * on their way, which go on while the tower is frozen. What is on its way is fight state, which {@link #endFight}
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
    private final SpellActions trial = new Trial();
    private final SpellActions casting = new Casting();
    private final Predicate<AerieMechanic> cast = mechanic -> mechanic.cast(this.casting);
    private Flights flights = new Flights();
    /** The enemies in range on the turn a spell is tried; none between turns. */
    private List<EnemyMob> inReach = List.of();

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

    /**
     * Casts the spell in {@code owned} whose bar is full, if it finds its target; {@code inReach} are the enemies in
     * range. A full bar waits for its target on every turn, so it is first tried by a trial that makes nothing.
     * Returns whether a spell was cast.
     */
    boolean castReady(List<AerieMechanic> owned, AerieSpec spec, List<EnemyMob> inReach) {
        if (!spec.charge().charges()) {
            return false;
        }
        this.inReach = inReach;
        boolean casts = this.anyReadyFindsItsTarget(owned);
        if (casts) {
            this.abilityBars.castReady(owned, this.cast);
        }
        this.inReach = List.of();
        return casts;
    }

    private boolean anyReadyFindsItsTarget(List<AerieMechanic> owned) {
        for (AerieMechanic mechanic : owned) {
            if (mechanic.ability().filter(AbilityCharge::isReady).isPresent() && mechanic.cast(this.trial)) {
                return true;
            }
        }
        return false;
    }

    /** The enemy eagles would take now: the nearest its exit of those they may take at their lane's end. */
    private Optional<EnemyMob> prey() {
        return this.exitWatch.nearestItsExit(this.clock.now(), AerieSpells::mayBeTaken);
    }

    /**
     * One tick of what is on its way: each ring grows and strikes whoever it passes, with the tower's Release and
     * Feeding counting its freezes; eagles whose enemy fell or was set down turn home, and those home are gone.
     */
    void settle() {
        Flights now = this.flights;
        if (now.rings.isEmpty() && now.eagles.isEmpty()) {
            return;
        }
        int tick = this.clock.now();
        AerieSpec spec = this.spec.get();
        now.rings.removeIf(ring -> this.grow(ring, tick, spec));
        now.eagles.removeIf(eagles -> eagles.settle(tick));
    }

    /** {@code ring} at {@code tick}: it strikes everyone it has come to; whether it has passed the whole board. */
    private boolean grow(Ring ring, int tick, AerieSpec spec) {
        float radius = (tick - ring.castAt) * ring.pixelsPerTick;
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
        return rings.isEmpty() ? List.of()
                : rings.stream().map(ring -> new RingMark(ring.center, ring.castAt, ring.pixelsPerTick)).toList();
    }

    /** A wave's end: nothing on its way. */
    void endFight() {
        this.flights = new Flights();
    }

    /**
     * May eagles take {@code enemy}: one a tower may aim at, as a visible query asks, of a rank others may sway, and
     * none another tower's eagles fly for already.
     */
    private static boolean mayBeTaken(EnemyMob enemy) {
        return enemy.canBeTargeted() && enemy.getRank().swayedByOthers() && !enemy.isCarried();
    }

    /** Whether a spell would find its target on the enemies in range this tick; it does nothing. */
    private final class Trial implements SpellActions {

        @Override
        public boolean eagles(float flyCells, float backCells, float carryCells) {
            return AerieSpells.this.prey().isPresent();
        }

        @Override
        public boolean ring(float cellsPerSecond, float points) {
            return !AerieSpells.this.inReach.isEmpty();
        }
    }

    /** What a spell does when it casts, on the enemies in range this tick. */
    private final class Casting implements SpellActions {

        @Override
        public boolean eagles(float flyCells, float backCells, float carryCells) {
            AerieSpells spells = AerieSpells.this;
            int tick = spells.clock.now();
            Optional<EnemyMob> prey = spells.prey();
            prey.ifPresent(enemy -> {
                Vec2 nest = new Vec2(spells.site.centerX(), spells.site.centerY());
                float flies = spells.site.pixelsPerTick(flyCells);
                int ticks = Math.max(1, (int) Math.ceil(distance(nest, enemy.position()) / flies));
                // Taken on its own advance the tick the eagles come, which runs before the tower's turn.
                enemy.carryBack(ticks - 1, backCells * spells.site.cellPixels(), spells.site.pixelsPerTick(carryCells));
                spells.flights.eagles.add(new Eagles(enemy, nest, tick, tick + ticks, flies));
            });
            return prey.isPresent();
        }

        @Override
        public boolean ring(float cellsPerSecond, float points) {
            AerieSpells spells = AerieSpells.this;
            if (spells.inReach.isEmpty()) {
                return false;
            }
            spells.flights.rings.add(new Ring(new Vec2(spells.site.centerX(), spells.site.centerY()),
                    spells.clock.now(), spells.site.pixelsPerTick(cellsPerSecond),
                    Damage.magic(DamageUnits.ofPoints(points)), spells.published.stats()));
            return true;
        }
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
         * turns home once it fell or is set down; whether they are home on {@code tick}.
         */
        boolean settle(int tick) {
            if (this.home.isEmpty() && (this.prey.isDead() || tick >= this.arrivesAt && !this.prey.isCarried())) {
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
