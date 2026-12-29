package td.sound.mix;

import td.sound.scene.SoundSource;
import td.sound.scene.Sounding;
import td.util.SeedScrambler;

import java.util.OptionalInt;

/**
 * How one cue may be heard. Which take of it plays, and how a voice of the crowd is varied, follow from what sounds and
 * from the take before it, and from no chance, so the same scenes sound the same each time.
 *
 * @param gain          how loud it plays beside its files, 1 being as they are
 * @param voices        how many of it may sound at once
 * @param hush          for how many frames everything is silent as it starts; 0 for no hush
 * @param ownGap        a least gap of its own, in frames, for as long as its tier is not thinned
 * @param newestWaits   whether a start inside the gap waits, and a newer one takes its place
 * @param takeByNumber  whether its number picks the take, the first being 1; past the last take, the last one
 * @param steadyPitch   whether it is a note: its rate is never varied
 * @param neverRestored whether no game that is put back can hold it, so that it is heard even in a game's first scene
 * @param amidMusic     whether music and ambience stay as they are though its tier calls: a moment that the music tells too
 */
record CueRule(CueTier tier, SoundBus bus, float gain, int voices, int hush, OptionalInt ownGap,
               boolean newestWaits, boolean takeByNumber, boolean steadyPitch, boolean neverRestored, boolean amidMusic) {

    private static final double DECIBELS_A_TENFOLD = 20;
    /** How far a voice of the crowd is varied at most, in gain and in rate, so that no two of a cue are quite the same. */
    private static final double DECIBEL = StrictMath.pow(10, 1 / DECIBELS_A_TENFOLD);
    private static final double SEMITONE = StrictMath.pow(2, 1.0 / 12);

    /** A cue of {@code tier}, as loud as its files and on its tier's bus. */
    static CueRule of(CueTier tier) {
        return new CueRule(tier, tier.bus(), 1, tier.voices(), 0, OptionalInt.empty(), false, false, false, false, false);
    }

    CueRule on(SoundBus other) {
        return new CueRule(this.tier, other, this.gain, this.voices, this.hush, this.ownGap, this.newestWaits, this.takeByNumber,
                this.steadyPitch, this.neverRestored, this.amidMusic);
    }

    CueRule withDecibels(double louder) {
        return new CueRule(this.tier, this.bus, gain(louder), this.voices, this.hush, this.ownGap, this.newestWaits, this.takeByNumber,
                this.steadyPitch, this.neverRestored, this.amidMusic);
    }

    CueRule withVoices(int most) {
        return new CueRule(this.tier, this.bus, this.gain, most, this.hush, this.ownGap, this.newestWaits, this.takeByNumber,
                this.steadyPitch, this.neverRestored, this.amidMusic);
    }

    CueRule withHush(int frames) {
        return new CueRule(this.tier, this.bus, this.gain, this.voices, frames, this.ownGap, this.newestWaits, this.takeByNumber,
                this.steadyPitch, this.neverRestored, this.amidMusic);
    }

    CueRule withOwnGap(int frames) {
        return new CueRule(this.tier, this.bus, this.gain, this.voices, this.hush, OptionalInt.of(frames), this.newestWaits, this.takeByNumber,
                this.steadyPitch, this.neverRestored, this.amidMusic);
    }

    CueRule withNewestWaiting() {
        return new CueRule(this.tier, this.bus, this.gain, this.voices, this.hush, this.ownGap, true, this.takeByNumber, this.steadyPitch, this.neverRestored, this.amidMusic);
    }

    CueRule withTakeByNumber() {
        return new CueRule(this.tier, this.bus, this.gain, this.voices, this.hush, this.ownGap, this.newestWaits, true, this.steadyPitch, this.neverRestored, this.amidMusic);
    }

    /** This rule for a note: its rate is never varied. */
    CueRule withSteadyPitch() {
        return new CueRule(this.tier, this.bus, this.gain, this.voices, this.hush, this.ownGap, this.newestWaits, this.takeByNumber, true, this.neverRestored, this.amidMusic);
    }

    CueRule withNeverRestored() {
        return new CueRule(this.tier, this.bus, this.gain, this.voices, this.hush, this.ownGap, this.newestWaits, this.takeByNumber, this.steadyPitch, true, this.amidMusic);
    }

    CueRule withMusicGoingOn() {
        return new CueRule(this.tier, this.bus, this.gain, this.voices, this.hush, this.ownGap, this.newestWaits, this.takeByNumber,
                this.steadyPitch, this.neverRestored, true);
    }

    /** Whether music and ambience give way to it. */
    boolean isCalling() {
        return this.tier.isCalling() && !this.amidMusic;
    }

    /** The least gap between two of its starts at {@code speed} times the normal one, in frames. */
    int gapAt(double speed) {
        int ofTier = this.tier.gapAt(speed);
        return this.tier.isThinnedAt(speed) ? ofTier : this.ownGap.orElse(ofTier);
    }

    /** {@code decibels} as a factor. */
    static float gain(double decibels) {
        return (float) StrictMath.pow(10, decibels / DECIBELS_A_TENFOLD);
    }

    /** The gain {@code sounding} plays at. */
    float gainOf(Sounding sounding) {
        return this.tier.isCrowd() ? (float) (this.gain * varied(DECIBEL, SeedScrambler.scrambled(seedOf(sounding) + 1))) : this.gain;
    }

    /** How many times faster than it was made {@code sounding} plays, and so how much higher. */
    double rateOf(Sounding sounding) {
        return this.tier.isCrowd() && !this.steadyPitch ? varied(SEMITONE, SeedScrambler.scrambled(seedOf(sounding) + 2)) : 1;
    }

    /** From one {@code most}th to {@code most}, by {@code hash}. */
    private static double varied(double most, long hash) {
        double share = (hash >>> 1) / (double) Long.MAX_VALUE;
        return 1 / most + (most - 1 / most) * share;
    }

    /**
     * Which of {@code takes} takes {@code sounding} plays where its cue has played none yet, the first being 0: any of them.
     */
    int firstTakeOf(Sounding sounding, int takes) {
        if (this.takeByNumber) {
            return (int) Math.clamp(sounding.number().orElse(1) - 1, 0, takes - 1);
        }
        return (int) Long.remainderUnsigned(seedOf(sounding), takes);
    }

    /** The same after the take {@code last}: any but that one, where there is another. */
    int nextTakeOf(Sounding sounding, int takes, int last) {
        if (this.takeByNumber || takes == 1) {
            return this.firstTakeOf(sounding, takes);
        }
        int further = 1 + (int) Long.remainderUnsigned(seedOf(sounding), takes - 1);
        return (last + further) % takes;
    }

    /** The same for the same cue, source and number in every run of the program, which the hash of an enum is not. */
    private static long seedOf(Sounding sounding) {
        long seed = SeedScrambler.scrambled(sounding.cue().id().hashCode());
        seed = SeedScrambler.scrambled(seed ^ switch (sounding.source()) {
            case SoundSource.Enemy enemy -> enemy.id();
            case SoundSource.TowerCell(int x, int y) -> (long) x << Integer.SIZE | y;
            case SoundSource.Slot slot -> slot.key().hashCode();
            case SoundSource.Game _ -> 0;
        });
        return SeedScrambler.scrambled(seed ^ sounding.number().orElse(0));
    }
}
