package td.sound.mix;

/**
 * How loud the player has it.
 *
 * @param silent  nothing is heard, whatever the volumes
 * @param music   the volume of the music, 0 to 100
 * @param effects the volume of everything else, 0 to 100
 */
public record SoundLevels(boolean silent, int music, int effects) {

    private static final int LOUDEST = 100;

    public SoundLevels {
        if (Math.clamp(music, 0, LOUDEST) != music || Math.clamp(effects, 0, LOUDEST) != effects) {
            throw new IllegalArgumentException("A volume is 0 to " + LOUDEST + ": music " + music + ", effects " + effects);
        }
    }

    /** Everything at the level it was made at. */
    public static SoundLevels loudest() {
        return new SoundLevels(false, LOUDEST, LOUDEST);
    }

    /** The gain of {@code bus}: the square of its volume, which is nearer to how loudness is felt. */
    float gainOf(SoundBus bus) {
        int volume = switch (bus) {
            case MUSIC -> this.music;
            case AMBIENCE, EFFECTS, SIGNALS, OWN -> this.effects;
        };
        return (float) (volume * volume) / (LOUDEST * LOUDEST);
    }
}
