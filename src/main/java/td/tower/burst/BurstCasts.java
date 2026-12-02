package td.tower.burst;

import td.enemy.EnemyMob;
import td.stat.StatModifiers;
import td.term.Term;
import td.tower.AbilityBars;
import td.tower.TowerStatPublisher;
import td.tower.TowerStatus;
import td.tower.TowerStatuses;
import td.tower.TowerTerm;
import td.tower.ability.AbilityCharge;
import td.tower.upgrade.Mechanic;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

/**
 * What a Burst's abilities do when their bars are full: prime the next stone with an Arc, strike with the
 * Stormcaller's lightning, or send the Hexer's hexes, on the enemies in reach; each casts only when it finds a target.
 */
final class BurstCasts {

    private final TowerStatPublisher published;
    private final TowerStatuses statuses;
    private final AbilityBars abilityBars;
    private final BurstLightning lightning;
    private final BurstHexes hexes;

    BurstCasts(TowerStatPublisher published, TowerStatuses statuses, AbilityBars abilityBars,
               BurstLightning lightning, BurstHexes hexes) {
        this.published = published;
        this.statuses = statuses;
        this.abilityBars = abilityBars;
        this.lightning = lightning;
        this.hexes = hexes;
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
     * The most whole units of {@code currency} any ability in {@code owned} that charges with it holds now; 0 when none
     * does.
     */
    static int held(List<? extends Mechanic> owned, Term currency) {
        int most = 0;
        for (Mechanic mechanic : owned) {
            most = Math.max(most, mechanic.ability().filter(charge -> charge.ability().currency().equals(currency))
                    .map(charge -> (int) Math.floor(charge.state().bar().fill().inUnits())).orElse(0));
        }
        return most;
    }

    /**
     * Every full ability in {@code owned} casts, in purchase order, on {@code inReach} as {@code spec} makes it; the
     * ability that cast last, if one did.
     */
    Optional<Term> castReady(List<BurstMechanic> owned, BurstSpec spec, List<EnemyMob> inReach) {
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
        return cast.isEmpty() ? Optional.empty() : Optional.of(cast.getLast());
    }

    /** What one ability may make the tower do, on the enemies in range this tick. */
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
        public boolean primeArc() {
            BurstCasts.this.statuses.grant(TowerStatus.primedShot(TowerTerm.ARC, StatModifiers.none()));
            return true;
        }

        @Override
        public boolean shockwave(float points) {
            BurstCasts.this.lightning.shockwave(this.inReach, points, BurstCasts.this.published.stats(), this.marks);
            return true;
        }

        @Override
        public boolean thunderstrike(float points, float dazeSeconds) {
            return BurstCasts.this.lightning.thunderstrike(this.inReach, points, dazeSeconds,
                    BurstCasts.this.published.stats(), this.marks);
        }

        @Override
        public boolean hex(Hex hex) {
            return BurstCasts.this.hexes.cast(hex, this.inReach, this.spec.hexes(), this.marks);
        }
    }
}
