package td.tower.burst;

import td.term.TermNumbers;
import td.term.TermText;
import td.tower.TowerTerm;
import td.tower.ability.Cooldown;
import td.tower.ability.SpellCooldown;

import java.util.Optional;

/**
 * Storm Cloud: where the player casts it, the Stormcaller calls a cloud, which follows its enemy and strikes the healthiest
 * enemy under it, again and again; one at a time.
 */
public final class StormCloudMechanic implements BurstMechanic {

    static final float COOLDOWN_SECONDS = 30f;
    /** How near where it is cast an enemy must stand for the cloud to take it. */
    public static final float SNAP_CELLS = 1f;

    private static final Cooldown COOLDOWN = Cooldown.of(TowerTerm.STORM_CLOUD, COOLDOWN_SECONDS,
            WispYield.shortens("spark"));

    // Asked for every tick: kept, so asking builds nothing.
    private final Optional<SpellCooldown> cooldown = Optional.of(new SpellCooldown(COOLDOWN));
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
    public Optional<SpellCooldown> cooldown() {
        return this.cooldown;
    }

    @Override
    public Optional<BurstSpell> playerSpell() {
        return Optional.of(new BurstSpell.Cloud(this.boltPoints, this.seconds, this.paceSeconds, this.radiusCells));
    }

    @Override
    public TermText describe() {
        return TermText.of("a cloud takes the enemy nearest where it is cast, within " + TermNumbers.cells(SNAP_CELLS) + ", and follows it for "
                        + TermNumbers.seconds(this.seconds) + ", moving on to the nearest one under it when that dies; every " + TermNumbers.seconds(this.paceSeconds)
                        + " a bolt strikes the healthiest enemy within " + TermNumbers.cells(this.radiusCells) + " of it for "
                        + TermNumbers.number(this.boltPoints) + " magic damage and leaves ")
                .plus(TowerTerm.STATIC).plus("; once the tower owns ").plus(TowerTerm.ARC)
                .plus(", each bolt also jumps on as one, for free; one cloud at a time; ").plus(COOLDOWN.words());
    }
}
