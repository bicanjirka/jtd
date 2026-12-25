package td.sound.mix;

/** The parts of the mix, each with a gain of its own. */
enum SoundBus {
    /** Its stems fade as their set says, since how long that takes hangs on the state they go to. */
    MUSIC(0.3, 0.15),
    AMBIENCE(3, 3),
    /** What the fight does. */
    EFFECTS(0.3, 0.15),
    /** What the player is to notice, whatever else sounds. */
    SIGNALS(0.3, 0.15),
    /** What the player does. */
    OWN(0.3, 0.15);

    private final int fadeIn;
    private final int fadeOut;

    SoundBus(double fadeInSeconds, double fadeOutSeconds) {
        this.fadeIn = Sample.framesIn(fadeInSeconds);
        this.fadeOut = Sample.framesIn(fadeOutSeconds);
    }

    /** How long a loop that a cue's row puts on it takes to come, in frames. */
    int fadeIn() {
        return this.fadeIn;
    }

    /** How long a loop that a cue's row puts on it takes to go, in frames. */
    int fadeOut() {
        return this.fadeOut;
    }
}
