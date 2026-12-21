package td.tower.burst;

import td.term.TermNumbers;
import td.term.TermText;
import td.tower.TowerTerm;
import td.tower.ability.Ability;
import td.tower.ability.AbilityCharge;

import java.util.Optional;

/**
 * Storm Cloud: once its Sparks are in, the Stormcaller calls a cloud over the thickest crowd in range, which follows its
 * enemy and strikes the healthiest enemy under it, again and again; one at a time.
 */
public final class StormCloudMechanic implements BurstMechanic {

    public static final int COST = 5;
    /** How near where it is cast an enemy must stand for the cloud to take it. */
    public static final float SNAP_CELLS = 1.5f;

    private final AbilityCharge charge = new AbilityCharge(Ability.of(TowerTerm.STORM_CLOUD, TowerTerm.SPARK, COST)
            .castByPlayer());
    private final float boltPoints;
    private final float seconds;
    private final float paceSeconds;
    private final float radiusCells;

    /**
     * A cloud {@code radiusCells} wide that lasts {@code seconds} and strikes for {@code boltPoints} every
     * {@code paceSeconds}.
     */
    public StormCloudMechanic(float boltPoints, float seconds, float paceSeconds, float radiusCells) {
        this.boltPoints = boltPoints;
        this.seconds = seconds;
        this.paceSeconds = paceSeconds;
        this.radiusCells = radiusCells;
    }

    @Override
    public Optional<AbilityCharge> ability() {
        return Optional.of(this.charge);
    }

    @Override
    public Optional<BurstSpell> playerSpell() {
        return Optional.of(new BurstSpell.Cloud(this.boltPoints, this.seconds, this.paceSeconds, this.radiusCells));
    }

    @Override
    public TermText describe() {
        return TermText.of("costs " + COST + " ").plus(TowerTerm.SPARK).plus("s: a ").plus(TowerTerm.STORM_CLOUD)
                .plus(" forms over the enemy in range with the most visible others within " + TermNumbers.cells(this.radiusCells)
                        + " and follows it, out of range too, for " + TermNumbers.seconds(this.seconds) + "; every "
                        + TermNumbers.seconds(this.paceSeconds) + " a bolt strikes the enemy under it with the most health"
                        + " for " + TermNumbers.number(this.boltPoints) + " magic damage, leaving ")
                .plus(TowerTerm.STATIC).plus("; if the tower owns the ").plus(TowerTerm.ARC).plus(", each bolt also sends one on from its"
                        + " enemy, for no ").plus(TowerTerm.SPARK).plus(" and leaving a primed stone primed; one cloud at a"
                        + " time: while it stands, the bar waits full");
    }
}
