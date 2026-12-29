package td.sound.mix;

/** What the music does. A state only says how loud each stem is: under all of them the music runs on. */
enum MusicState {
    /** Between the waves. */
    CALM("mus.calm"),
    /** In a wave: far back, under what the player listens for. */
    BACK("mus.back"),
    /** Its place is left, and what is heard leads over to the music of the next. */
    LEAVES("mus.leaves"),
    /** A boss's fight begins. */
    INTRO("mus.intro"),
    /** The fight is fought. */
    STANDS("mus.stands"),
    /** One has fallen and the game stands still. */
    HELD("mus.held"),
    /** The time runs in which the fallen one can still be kept down. */
    COUNTS("mus.counts"),
    /** The boss has shut itself in. */
    WITHDRAWN("mus.withdrawn"),
    /** The fight grows harder, and what is heard leads over to that. */
    TURNS_HARDER("mus.turns.harder"),
    /** The fight is harder than it began. */
    HARDER("mus.harder"),
    /** It grows harder once more. */
    TURNS_HARDEST("mus.turns.hardest"),
    /** It is harder once more. */
    HARDEST("mus.hardest"),
    FIGHT_OVER("mus.fight.over"),
    SILENT("mus.silent");

    private final String id;

    MusicState(String id) {
        this.id = id;
    }

    /** What the log calls the change to it. */
    String id() {
        return this.id;
    }
}
