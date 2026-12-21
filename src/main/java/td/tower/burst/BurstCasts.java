package td.tower.burst;

import td.enemy.EnemyMob;
import td.stat.StatModifiers;
import td.term.Term;
import td.tower.AbilityBars;
import td.tower.MomentMemory;
import td.tower.TowerStatPublisher;
import td.tower.TowerStatus;
import td.tower.TowerStatuses;
import td.tower.TowerTerm;
import td.tower.TurnClock;
import td.tower.ability.AbilityBar;
import td.tower.ability.AbilityCharge;
import td.tower.ability.AbilityUnits;
import td.util.ThreadConfined;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.OptionalInt;

/**
 * What a Burst's abilities do when their bars are full: prime the next stone with an Arc, strike with the
 * Stormcaller's lightning or call its Storm Cloud, or send the Hexer's hexes or bind its Effigy, on the enemies in
 * reach; each casts only when it finds a target. It remembers the last cast of the fight.
 */
@ThreadConfined(value = ThreadConfined.Owner.GAME_LOOP)
final class BurstCasts {

    private final TurnClock clock;
    private final TowerStatPublisher published;
    private final TowerStatuses statuses;
    private final AbilityBars abilityBars;
    private final BurstLightning lightning;
    private final BurstHexes hexes;
    private final BurstClouds clouds;
    private final BurstEffigies effigies;
    private Optional<CastMoment> lastCast = Optional.empty();

    BurstCasts(TurnClock clock, TowerStatPublisher published, TowerStatuses statuses, AbilityBars abilityBars,
               BurstLightning lightning, BurstHexes hexes, BurstClouds clouds, BurstEffigies effigies) {
        this.clock = clock;
        this.published = published;
        this.statuses = statuses;
        this.abilityBars = abilityBars;
        this.lightning = lightning;
        this.hexes = hexes;
        this.clouds = clouds;
        this.effigies = effigies;
    }

    /** Whether an ability in {@code owned} is full and waits for a target. */
    static boolean anyReady(List<BurstMechanic> owned) {
        // Asked of every Burst in every frame, so it reads the bars in place rather than listing their states.
        for (BurstMechanic mechanic : owned) {
            if (mechanic.ability().filter(AbilityCharge::isReady).isPresent()) {
                return true;
            }
        }
        return false;
    }

    /**
     * Every full ability in {@code owned} casts, in purchase order, on {@code inReach} as {@code spec} makes it; the
     * last that cast is remembered.
     */
    void castReady(List<BurstMechanic> owned, BurstSpec spec, List<EnemyMob> inReach) {
        List<Term> cast = new ArrayList<>(1);
        this.abilityBars.castReady(owned, mechanic -> {
            boolean casts = mechanic.cast(new Casting(spec, inReach,
                    spec.spellsMark() && mechanic.ability().map(AbilityCharge::ability)
                            .filter(SpellMarkMechanic::isSpell).isPresent()));
            if (casts) {
                mechanic.ability().ifPresent(charge -> cast.add(charge.ability().term()));
            }
            return casts;
        });
        if (!cast.isEmpty()) {
            this.lastCast = Optional.of(new CastMoment(cast.getLast(), this.clock.now()));
        }
    }

    /** The ability cast last this fight, if any. */
    Optional<Term> lastCast() {
        return this.lastCast.map(CastMoment::ability);
    }

    /** The ticks since the last cast, if it was no more than {@code window} ticks before {@code gameTime}. */
    OptionalInt ticksSinceCast(int gameTime, int window) {
        return this.lastCast.map(cast -> MomentMemory.ticksSince(OptionalInt.of(cast.atTick()), gameTime, window))
                .orElse(OptionalInt.empty());
    }

    /** A wave's end: the last cast is forgotten, and with {@code barsStartFull} every spell bar is full. */
    void endFight(boolean barsStartFull) {
        this.lastCast = Optional.empty();
        if (barsStartFull) {
            this.abilityBars.earn(AbilityUnits.whole(AbilityBar.CAPACITY));
        }
    }

    /**
     * What one ability may make the tower do, on the enemies in range this tick: each side of the fork casts through its
     * own part, so a mechanic reaches only its side's spells.
     */
    private final class Casting implements CastActions {

        private final BurstSpec spec;
        private final List<EnemyMob> inReach;
        // Whether the ability casting is a spell while spells mark what they reach.
        private final boolean marks;

        private Casting(BurstSpec spec, List<EnemyMob> inReach, boolean marks) {
            this.spec = spec;
            this.inReach = inReach;
            this.marks = marks;
        }

        @Override
        public StormCasts storm() {
            return new StormCasting();
        }

        @Override
        public HexCasts hexer() {
            return new HexCasting();
        }

        /** The Stormcaller's spells, on the enemies in range this tick. */
        private final class StormCasting implements StormCasts {

            @Override
            public boolean primeArc() {
                BurstCasts.this.statuses.grant(TowerStatus.primedShot(TowerTerm.ARC, StatModifiers.none()));
                return true;
            }

            @Override
            public boolean shockwave(float points) {
                BurstCasts.this.lightning.shockwave(Casting.this.inReach, points, BurstCasts.this.published.stats(),
                        Casting.this.marks);
                return true;
            }

            @Override
            public boolean thunderstrike(float points, float dazeSeconds) {
                return BurstCasts.this.lightning.thunderstrike(Casting.this.inReach, points, dazeSeconds,
                        BurstCasts.this.published.stats(), Casting.this.marks);
            }

            @Override
            public boolean stormCloud(float boltPoints, float seconds, float paceSeconds, float radiusCells) {
                return BurstCasts.this.clouds.form(Casting.this.inReach, boltPoints, seconds, paceSeconds, radiusCells,
                        Casting.this.marks);
            }
        }

        /** The Hexer's spells, on the enemies in range this tick. */
        private final class HexCasting implements HexCasts {

            @Override
            public boolean hex(Hex hex) {
                return BurstCasts.this.hexes.cast(hex, Casting.this.inReach, Casting.this.spec.hexes(),
                        Casting.this.marks);
            }

            @Override
            public boolean effigy(float seconds, float share, float radiusCells) {
                return BurstCasts.this.effigies.bind(Casting.this.inReach, seconds, share, radiusCells,
                        Casting.this.marks);
            }
        }
    }

    /** The ability cast last, and the tick it was cast on. */
    private record CastMoment(Term ability, int atTick) {
    }
}
