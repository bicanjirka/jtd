package td.sound.listen;

import td.sound.scene.Situation;
import td.sound.scene.WaveStage;
import td.world.GameWorld;

/** Reads where the game stands. */
final class SituationReader {

    private final GameWorld world;
    private final TwinsFightReader twins;

    SituationReader(GameWorld world, TwinsFightReader twins) {
        this.world = world;
        this.twins = twins;
    }

    Situation read(PulseSight sight) {
        return Situation.at(this.world.level().ground().motif())
                .withWave(this.world.waves().clock().out() ? WaveStage.RUNNING : WaveStage.BUILDING)
                .withFight(this.twins.fight())
                .withStandstill(this.world.phaseTurn().isOn())
                .withSpeed(sight.speed())
                .withEnding(sight.round().ending());
    }
}
