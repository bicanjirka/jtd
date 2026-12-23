package td.sound.listen;

import td.board.BoardMood;
import td.sound.scene.SoundScene;
import td.world.GameWorld;

/**
 * Describes what can be heard of the world at a render pulse, on the thread that builds the frame. It only reads: what
 * sounds is found in the state and in the marks the game keeps anyway, so nothing here is kept from pulse to pulse.
 */
public final class SoundSceneBuilder {

    private final GameWorld world;

    public SoundSceneBuilder(GameWorld world) {
        this.world = world;
    }

    /** The scene as {@code sight} finds it, {@code mood} being what the frame of the same pulse shows of the board. */
    public SoundScene build(PulseSight sight, BoardMood mood) {
        SoundingList heard = new SoundingList(sight.time(), this.world.getBoard());
        new RoundSoundings(this.world, sight.round(), heard).list();
        return new SoundScene(sight.game(), new SituationReader(this.world).read(sight), heard.all());
    }
}
