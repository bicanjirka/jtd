package td.tower.splash;

import td.enemy.EnemyMob;
import td.stat.StatModifiers;
import td.tower.AbilityBars;
import td.tower.TowerStatPublisher;
import td.tower.TowerStatus;
import td.tower.TowerStatuses;
import td.tower.TowerTerm;
import td.tower.ability.AbilityCharge;

import java.util.List;

/**
 * What a Burst's abilities do when their bars are full: prime the next stone with an Arc, strike with the
 * Stormcaller's lightning, or send the Hexer's hexes, on the enemies in reach; each casts only when it finds a target.
 */
final class SplashCasts {

    private final TowerStatPublisher published;
    private final TowerStatuses statuses;
    private final AbilityBars abilityBars;
    private final SplashLightning lightning;
    private final SplashHexes hexes;

    SplashCasts(TowerStatPublisher published, TowerStatuses statuses, AbilityBars abilityBars,
                SplashLightning lightning, SplashHexes hexes) {
        this.published = published;
        this.statuses = statuses;
        this.abilityBars = abilityBars;
        this.lightning = lightning;
        this.hexes = hexes;
    }

    /** Whether an ability in {@code owned} is full and waits for a target. */
    static boolean anyReady(List<SplashMechanic> owned) {
        // Asked of every Burst in every frame, so it reads the bars in place rather than listing their states.
        for (SplashMechanic mechanic : owned) {
            if (mechanic.ability().filter(AbilityCharge::isReady).isPresent()) {
                return true;
            }
        }
        return false;
    }

    /** Every full ability in {@code owned} casts, in purchase order, on {@code inReach} as {@code spec} makes it. */
    void castReady(List<SplashMechanic> owned, SplashSpec spec, List<EnemyMob> inReach) {
        this.abilityBars.castReady(owned, mechanic -> mechanic.cast(new Casting(spec, inReach,
                spec.spellsMark() && mechanic.ability().map(AbilityCharge::ability)
                        .filter(SpellMarkMechanic::isSpell).isPresent())));
    }

    /** What one ability may make the tower do, on the enemies in range this tick. */
    private final class Casting implements CastActions {

        private final SplashSpec spec;
        private final List<EnemyMob> inReach;
        // Whether the ability casting is a spell while spells mark what they reach.
        private final boolean marks;

        private Casting(SplashSpec spec, List<EnemyMob> inReach, boolean marks) {
            this.spec = spec;
            this.inReach = inReach;
            this.marks = marks;
        }

        @Override
        public boolean primeArc() {
            SplashCasts.this.statuses.grant(TowerStatus.primedShot(TowerTerm.ARC, StatModifiers.none()));
            return true;
        }

        @Override
        public boolean shockwave(float points) {
            SplashCasts.this.lightning.shockwave(this.inReach, points, SplashCasts.this.published.stats(), this.marks);
            return true;
        }

        @Override
        public boolean thunderstrike(float points, float dazeSeconds) {
            return SplashCasts.this.lightning.thunderstrike(this.inReach, points, dazeSeconds,
                    SplashCasts.this.published.stats(), this.marks);
        }

        @Override
        public boolean hex(Hex hex) {
            return SplashCasts.this.hexes.cast(hex, this.inReach, this.spec.hexes(), this.marks);
        }
    }
}
