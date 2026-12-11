package td.enemy;

import td.term.TermText;
import td.world.LoadedLevel;

/** Sets, as it is set off, every lane of the level running forward again, for those still to come. */
public record LaneForwardRule() implements CastMechanic, MobMechanic {

    /** It remembers nothing of its own. */
    @Override
    public MobMechanic begin(EnemyDefinition definition, LoadedLevel level, int pathIndex) {
        return this;
    }

    @Override
    public boolean cast(MobAbilityContext cast) {
        LaneTurns.forward(cast.world());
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
    public TermText says() {
        return TermText.of("sets every lane running forward again; those on the board walk on as they are");
    }
}
