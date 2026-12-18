package td.enemy;

import td.term.TermNumbers;
import td.term.TermText;
import td.world.LoadedLevel;

/**
 * Turns, as it is set off, every lane of the level over, as {@link LaneTurns#over} says: the board turns about, and
 * those within {@code graceCells} of their entrance walk out by it and round again.
 */
public record LaneTurnRule(float graceCells) implements CastMechanic, MobMechanic {

    /** It remembers nothing of its own. */
    @Override
    public MobMechanic begin(EnemyDefinition definition, LoadedLevel level, int pathIndex) {
        return this;
    }

    @Override
    public boolean cast(MobAbilityContext cast) {
        LaneTurns.over(cast.world(), this.graceCells, cast.gameTime());
        cast.caster().moments().record(MobMoments.Moment.TURNED_ABOUT, cast.gameTime());
        return true;
    }

    @Override
    public CastFamily family() {
        return CastFamily.SHOVE;
    }

    @Override
    public boolean appliesEffects() {
        return false;
    }

    @Override
    public TermText says(AbilityText.Words words) {
        return TermText.of("turns every lane over, to run from its exit to its entrance: every other enemy turns about, and one within "
                + TermNumbers.cells(this.graceCells) + " of where it came in walks out there and round the whole lane again");
    }
}
