package td.sound.mix;

import td.sound.scene.Cue;

/** What is asked for beside the scene: it leaves no state in the game that a scene could be read from. */
public sealed interface SoundRequest {

    /** A payment was refused. */
    record Refused() implements SoundRequest {
    }

    /** To hear {@code cue} once, whatever its kind. */
    record Play(Cue cue) implements SoundRequest {
    }

    /** To read every sound loaded so far from its files again. */
    record Reload() implements SoundRequest {
    }
}
