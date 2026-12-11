package td.enemy;

import td.world.LoadedLevel;

/** The marks of every tenth of its health its enemy loses, for its body to wear. */
public record WoundRule() implements EnemyMechanic {

    @Override
    public MobMechanic begin(EnemyDefinition definition, LoadedLevel level, int pathIndex) {
        return new MobWounds();
    }
}
