package td.enemy;

import td.term.TermNumbers;
import td.term.TermText;
import td.world.LoadedLevel;

/**
 * Stops its enemy where another lane crosses its own, from crossing {@code firstStop} on (the first being 0), for as
 * long as the ability that sets it off ({@link CrossingStopTrigger}) is cast. While it stands open, what hurts it is
 * carried off the body that takes its place, as a share of full health for a share, and each enemy that comes within
 * {@code reachCells} of the crossing gains a shield of {@code shieldShare} of its own full health, once a stop.
 * <p>
 * Once its fight is past its first phase it is emptied: it stops no more, and comes to its end at the next crossing it
 * reaches, or at once past the last; what answers that gives way to what it holds.
 *
 * @param floorShare the least share of its health the body taking its place keeps, whatever was carried
 */
public record CrossingStopRule(int firstStop, float reachCells, float shieldShare, float floorShare) implements CastMechanic {

    public CrossingStopRule {
        if (firstStop < 0 || reachCells <= 0f || shieldShare <= 0f || floorShare <= 0f || floorShare > 1f) {
            throw new IllegalArgumentException("A stop begins at a crossing, plates within a reach and leaves its heir some health: "
                    + firstStop + ", " + reachCells + ", " + shieldShare + ", " + floorShare);
        }
    }

    @Override
    public MobMechanic begin(EnemyDefinition definition, LoadedLevel level, int pathIndex) {
        return new MobCrossingStops(this, CrossingStation.along(level, pathIndex), pathIndex);
    }

    /** Its stop ends as the cast is released. */
    @Override
    public boolean cast(MobAbilityContext cast) {
        cast.caster().mechanics().find(MobCrossingStops.class).ifPresent(MobCrossingStops::shut);
        return true;
    }

    /** It opens as the cast is called for, which marks the crossing spent: a broken stop is not cast there again. */
    @Override
    public void calledFor(DefinedEnemyMob caster) {
        caster.mechanics().find(MobCrossingStops.class).ifPresent(stops -> stops.open(caster));
    }

    @Override
    public CastFamily family() {
        return CastFamily.WARD;
    }

    @Override
    public boolean appliesEffects() {
        return true;
    }

    @Override
    public TermText says() {
        return TermText.of("stands open where another lane crosses its own, from crossing " + (this.firstStop + 1)
                + " on: what hurts it then is carried into what it holds, which keeps at least " + TermNumbers.percent(this.floorShare)
                + " of its health, and each enemy that runs past gains a shield of " + TermNumbers.percent(this.shieldShare)
                + " of its own full health, until broken");
    }
}
