package td.enemy;

import td.world.LoadedLevel;

/**
 * The bodies of {@code kinId} its mob called walk with it, each at its place along the caller's course as {@code places}
 * has it. Once the caller lies dead they walk at their own pace again: that is no cast, so nothing keeps them to a dead
 * caller's last pace. What they spread on those around them never reaches the caller: whatever it is given by them comes
 * by its own rules. It sits on the caller, so the same kind sent by a wave walks as it always does.
 */
public record AttendRule(String kinId, RetinuePlaces places) implements EnemyMechanic {

    @Override
    public MobMechanic begin(EnemyDefinition definition, LoadedLevel level, int pathIndex) {
        return new MobAttendance(this);
    }
}
