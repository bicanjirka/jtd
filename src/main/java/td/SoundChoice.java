package td;

/**
 * What silences the game and how loud it is else, for whoever plays it. Being muted and being away are two causes of
 * silence: ending one leaves the other.
 *
 * @param muted   the player turned the sound off
 * @param away    the game's window is not the one in front; it lasts no longer than that, so it is never kept
 * @param music   the volume of the music, 0 to 100
 * @param effects the volume of everything else, 0 to 100
 */
record SoundChoice(boolean muted, boolean away, int music, int effects) {

    private static final String ON = "on";
    private static final String OFF = "off";
    private static final String VOLUME = "[0-9]{1,2}|100";
    private static final int FIRST_VOLUME = 70;
    private static final int LOUDEST = 100;

    /** A volume beyond its range is the nearest one in it. */
    SoundChoice {
        music = Math.clamp(music, 0, LOUDEST);
        effects = Math.clamp(effects, 0, LOUDEST);
    }

    /** What the player chose in an earlier run; what was never chosen, or cannot be read, is as at the first start. */
    static SoundChoice keptIn(PlayerSettings settings) {
        return new SoundChoice(settings.kept(PlayerSettings.SOUND).filter(OFF::equals).isPresent(), false,
                volume(settings, PlayerSettings.MUSIC_VOLUME), volume(settings, PlayerSettings.EFFECTS_VOLUME));
    }

    private static int volume(PlayerSettings settings, String name) {
        return settings.kept(name).filter(word -> word.matches(VOLUME)).map(Integer::valueOf).orElse(FIRST_VOLUME);
    }

    /** Keeps what differs from what is kept: a volume the player never moved stays free to begin elsewhere one day. */
    void keepIn(PlayerSettings settings) {
        SoundChoice kept = keptIn(settings);
        if (this.muted != kept.muted) {
            settings.keep(PlayerSettings.SOUND, this.muted ? OFF : ON);
        }
        if (this.music != kept.music) {
            settings.keep(PlayerSettings.MUSIC_VOLUME, Integer.toString(this.music));
        }
        if (this.effects != kept.effects) {
            settings.keep(PlayerSettings.EFFECTS_VOLUME, Integer.toString(this.effects));
        }
    }

    boolean isSilent() {
        return this.muted || this.away;
    }

    SoundChoice withMuted(boolean off) {
        return new SoundChoice(off, this.away, this.music, this.effects);
    }

    SoundChoice withAway(boolean gone) {
        return new SoundChoice(this.muted, gone, this.music, this.effects);
    }

    SoundChoice withMusic(int volume) {
        return new SoundChoice(this.muted, this.away, volume, this.effects);
    }

    SoundChoice withEffects(int volume) {
        return new SoundChoice(this.muted, this.away, this.music, volume);
    }
}
