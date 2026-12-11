package td.enemy;

import td.world.LoadedLevel;

/** The {@link RunTrail} a {@link TrailTrait} runs faster along. */
public record RunTrailRule() implements EnemyMechanic {

    @Override
    public MobMechanic begin(EnemyDefinition definition, LoadedLevel level, int pathIndex) {
        return new RunTrail();
    }
}
