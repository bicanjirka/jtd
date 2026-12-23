package td.sound.scene;

/** Whose sound it is, so that the same cue from two of a kind is two sounds. Equal for the same owner in every scene. */
public sealed interface SoundSource {

    /** What belongs to the game as a whole. */
    static SoundSource game() {
        return Game.THE_ONE;
    }

    /** The enemy of that id, which no other enemy is given. */
    record Enemy(long id) implements SoundSource {
    }

    /** The tower on that cell. */
    record TowerCell(int x, int y) implements SoundSource {
    }

    /** The slot of the spell bar of that key. */
    record Slot(String key) implements SoundSource {
    }

    /** The game itself; {@link #game()} hands it out. */
    record Game() implements SoundSource {

        private static final Game THE_ONE = new Game();
    }
}
