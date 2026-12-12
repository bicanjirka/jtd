package td.enemy;

import td.term.TermText;
import td.world.LoadedLevel;

/**
 * The bodies of {@code kinId} its mob called walk with it: each catches up, at its own pace, with its slot behind the
 * caller along their course, {@code firstCells} for the first that came and {@code apartCells} more for each after,
 * and from there walks no faster than the caller. Set off, as its caller dies, it lets them all go at their own pace.
 * It sits on the caller, so the same kind sent by a wave walks as it always does.
 */
public record AttendRule(String kinId, float firstCells, float apartCells) implements CastMechanic {

    @Override
    public MobMechanic begin(EnemyDefinition definition, LoadedLevel level, int pathIndex) {
        return new MobAttendance(this);
    }

    /** Nothing shows: what it lets go walks on. */
    @Override
    public boolean cast(MobAbilityContext cast) {
        cast.caster().mechanics().find(MobAttendance.class).ifPresent(attendance -> attendance.letGo(cast.caster()));
        return false;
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
        return TermText.of("lets those that walked with it go at their own pace");
    }
}
