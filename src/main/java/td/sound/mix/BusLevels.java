package td.sound.mix;

import td.sound.scene.Ending;
import td.sound.scene.Situation;
import td.util.ThreadConfined;

import java.util.Arrays;
import java.util.List;

/**
 * How loud each part of the mix is, and how dull, by where the game stands, by what calls for attention and by what the
 * player set. Each of these moves at its own pace, whatever the others do meanwhile, and a bus is at the product of its
 * own.
 */
@ThreadConfined(value = ThreadConfined.Owner.SOUND)
final class BusLevels {

    /** What all takes to be silent before a sound that brings a hush. */
    static final int HUSH_FRAMES = Sample.framesIn(0.03);

    /** What the whole mix is lowered by, to leave a crowd some room. */
    private static final float MASTER = CueRule.gain(-6);
    /** What music and ambience are lowered to under what the player should not miss. */
    private static final float DUCKED = CueRule.gain(-8);
    /** What music is lowered to instead while it runs backward: what calls then is the turn of time, which the music tells too. */
    private static final float DUCKED_IN_REWIND = CueRule.gain(-3);
    private static final float LOWERED_IN_PAUSE = CueRule.gain(-6);
    /** What music that does not belong to the fight is lowered to while the fight holds the game still. */
    private static final float OTHER_MUSIC_HELD = CueRule.gain(-24);

    /** What all but the music is lowered to in the menu, where it is only the picture behind the words. */
    private static final float LOWERED_IN_MENU = CueRule.gain(-10);

    private static final int LEVEL_FRAMES = Sample.framesIn(0.1);
    private static final int DUCK_FRAMES = Sample.framesIn(0.02);
    private static final int RETURN_FROM_DUCK_FRAMES = Sample.framesIn(0.5);
    private static final int PAUSE_FRAMES = Sample.framesIn(0.4);
    /** Slow, so that what a level's place has in common with the menu's comes near as the level opens. */
    private static final int MENU_FRAMES = Sample.framesIn(2);
    /** What a fight's music takes to go far off as its boss is seen no more, and to be near again, which is meant to be heard coming. */
    private static final int GOES_FAR_FRAMES = Sample.framesIn(0.7);
    private static final int COMES_NEAR_FRAMES = Sample.framesIn(1.3);
    private static final int IS_LEFT_FRAMES = Sample.framesIn(0.2);
    private static final int STANDSTILL_FRAMES = Sample.framesIn(0.15);
    private static final SoundBus[] BUSES = SoundBus.values();

    /** What of the game's standing decides how loud it is: where more than one holds, the first that wins. */
    enum Course {
        /** It goes on; or it has ended, which lifts a standstill and a pause. */
        RUNS,
        /** A fight holds it still. */
        HELD,
        PAUSED;

        static Course of(Situation situation) {
            if (situation.ending() != Ending.NONE) {
                return RUNS;
            }
            if (situation.standstill()) {
                return HELD;
            }
            return situation.isPaused() ? PAUSED : RUNS;
        }

        /** How long a loop on {@code bus} that is listed no more takes to go, in frames. */
        int fadeOut(SoundBus bus) {
            return this == HELD ? STANDSTILL_FRAMES : bus.fadeOut();
        }
    }

    /**
     * What a block finds as it begins its loops: how the game stands, and whether all is silent before another sound. Each
     * there can be is made beforehand, so that no block makes one.
     */
    record Stand(Course course, boolean hushed) {

        private static final List<Stand> HEARD = inEachCourse(false);
        private static final List<Stand> HUSHED = inEachCourse(true);

        static Stand of(Situation situation, boolean hushed) {
            return (hushed ? HUSHED : HEARD).get(Course.of(situation).ordinal());
        }

        private static List<Stand> inEachCourse(boolean hushed) {
            return Arrays.stream(Course.values()).map(course -> new Stand(course, hushed)).toList();
        }

        /**
         * What the loops on {@code bus} are at beside their own gain. It is not the bus's, on which what sounds once
         * rings on.
         */
        float loopGain(SoundBus bus) {
            return bus == SoundBus.EFFECTS && this.course != Course.RUNS ? 0 : 1;
        }

        /** How long a loop on {@code bus} takes to be at {@link #loopGain}, in frames. */
        int loopFrames(SoundBus bus) {
            return this.loopGain(bus) == 0 ? this.course.fadeOut(bus) : bus.fadeIn();
        }
    }

    private final SoundMixer mixer;
    private final MusicPlayer music;
    /** The player's volume of each bus, by its ordinal. */
    private final float[] volumes = new float[BUSES.length];
    private float duck;
    private float musicDuck;
    private float otherMusic;
    /** How far the pause is there: 0 not at all, 1 wholly. */
    private float pause;
    /** How far the menu is there: 0 not at all, 1 wholly. */
    private float menu;
    /** How far off the music is: 0 near, 1 as far as can be. */
    private float far;
    private boolean hushed;
    private boolean begun;

    BusLevels(SoundMixer mixer, MusicPlayer music) {
        this.mixer = mixer;
        this.music = music;
    }

    /**
     * Sets the mixer's gains for the next block: at once for the first of all, else gently.
     *
     * @param called whether something sounds that music and ambience give way to
     * @param hush   whether all is silent for this block
     * @param valley how much is left around a hush
     */
    void follow(Situation situation, SoundLevels levels, boolean called, boolean hush, HushValley valley) {
        Course course = Course.of(situation);
        boolean lowersMusic = course == Course.HELD && situation.fight().isEmpty();
        // In the menu nothing calls for the player: its loud moments are only seen again and again.
        float calledTo = called && !situation.isMenu() ? DUCKED : 1;
        this.duck = this.ducked(this.duck, calledTo);
        if (!this.music.isLeaving()) {
            this.musicDuck = this.ducked(this.musicDuck, situation.rewind().isPresent() ? DUCKED_IN_REWIND : calledTo);
        }
        this.otherMusic = this.moved(this.otherMusic, lowersMusic ? OTHER_MUSIC_HELD : 1, 1 - OTHER_MUSIC_HELD, STANDSTILL_FRAMES);
        this.pause = this.moved(this.pause, course == Course.PAUSED ? 1 : 0, 1, PAUSE_FRAMES);
        this.menu = this.moved(this.menu, situation.isMenu() ? 1 : 0, 1, MENU_FRAMES);
        int frames = this.begun ? SoundDesk.BLOCK_FRAMES : 0;
        for (SoundBus bus : BUSES) {
            int at = bus.ordinal();
            this.volumes[at] = this.moved(this.volumes[at], levels.gainOf(bus), 1, LEVEL_FRAMES);
            this.mixer.setBus(bus, this.volumes[at] * this.shareOf(bus) * valley.gainOf(bus), frames);
        }
        this.mixer.setDullness(this.pause, frames);
        this.mixer.setMusicFar(this.farOff(situation, course), frames);
        this.setMaster(levels.silent(), hush);
        this.begun = true;
    }

    /** A fight that holds the game still shows its boss, and an ending has none that is fought. */
    private float farOff(Situation situation, Course course) {
        boolean unseen = situation.ending() == Ending.NONE && course != Course.HELD
                && situation.fight().isPresent() && situation.fight().get().unseen();
        // Without a fight the game went elsewhere, where the music begins near.
        int back = situation.fight().isPresent() ? COMES_NEAR_FRAMES : IS_LEFT_FRAMES;
        this.far = this.moved(this.far, unseen ? 1 : 0, 1, unseen ? GOES_FAR_FRAMES : back);
        return this.far;
    }

    /** What {@code bus} is at beside the player's volume. */
    private float shareOf(SoundBus bus) {
        float inPause = 1 - (1 - LOWERED_IN_PAUSE) * this.pause;
        float inMenu = 1 - (1 - LOWERED_IN_MENU) * this.menu;
        return switch (bus) {
            case MUSIC -> this.musicDuck * this.otherMusic * inPause;
            case AMBIENCE -> this.duck * inPause * inMenu;
            case EFFECTS, SIGNALS -> inPause * inMenu;
            case OWN -> 1;
        };
    }

    /** The hush is the master's, so that it is whole on every bus, and behind the filter, which rings on. */
    private void setMaster(boolean silent, boolean hush) {
        if (hush) {
            this.mixer.setMaster(0, HUSH_FRAMES);
        } else {
            this.mixer.setMaster(silent ? 0 : MASTER, this.hushed || !this.begun ? 0 : LEVEL_FRAMES);
        }
        this.hushed = hush;
    }

    private float ducked(float now, float target) {
        return this.moved(now, target, 1 - DUCKED, target < now ? DUCK_FRAMES : RETURN_FROM_DUCK_FRAMES);
    }

    /** Where {@code now} is a block later on its way to {@code target}, at the pace that takes it over {@code way} in {@code frames}. */
    private float moved(float now, float target, float way, int frames) {
        float step = way * SoundDesk.BLOCK_FRAMES / frames;
        return this.begun ? Math.clamp(target, now - step, now + step) : target;
    }
}
