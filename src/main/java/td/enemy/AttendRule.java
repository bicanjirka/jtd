package td.enemy;

import td.world.LoadedLevel;

/**
 * The bodies of {@code kinId} its mob called walk with it: each catches up, at its own pace, with its slot behind the
 * caller along their course, {@code firstCells} for the first that came and {@code apartCells} more for each after,
 * and from there walks no faster than the caller. Once the caller lies dead they walk at their own pace again: that is
 * no cast, so nothing keeps them to a dead caller's last pace. What they spread on those around them never reaches the
 * caller: whatever it is given by them comes by its own rules. Called in (as its caller seals itself), one beyond a reach
 * that has yet to come to its slot flies straight there, over a cut of their lane, Airborne, at {@code flies} pixels a
 * tick or what its own speed's share now makes of that, and walks on from there. It sits on the caller, so the same
 * kind sent by a wave walks as it always does.
 */
public record AttendRule(String kinId, float firstCells, float apartCells, float flies) implements EnemyMechanic {

    @Override
    public MobMechanic begin(EnemyDefinition definition, LoadedLevel level, int pathIndex) {
        return new MobAttendance(this);
    }
}
