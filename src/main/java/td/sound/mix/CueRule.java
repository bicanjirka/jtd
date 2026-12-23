package td.sound.mix;

import td.sound.scene.SoundSource;
import td.sound.scene.Sounding;

import java.util.OptionalInt;

/**
 * How one cue may be heard. Which take of it plays, and how a voice of the crowd is varied, follow from what sounds and
 * from the take before it, and from no chance, so the same scenes sound the same each time.
 *
 * @param gain          how loud it plays beside its files, 1 being as they are
 * @param voices        how many of it may sound at once
 * @param hush          for how many frames everything is silent as it starts; 0 for no hush
 * @param ownGap        a least gap of its own, in frames. A start inside it waits, and a newer one takes its place
 * @param takeByNumber  whether its number picks the take, the first being 1; past the last take, the last one
 * @param neverRestored whether no game that is put back can hold it, so that it is heard even in a game's first scene
 */
record CueRule(CueTier tier, SoundBus bus, float gain, int voices, int hush, OptionalInt ownGap,
               boolean takeByNumber, boolean neverRestored) {

    private static final double DECIBELS_A_TENFOLD = 20;
    /** How far a voice of the crowd is varied at most, in gain and in rate, so that no two of a cue are quite the same. */
    private static final double DECIBEL = StrictMath.pow(10, 1 / DECIBELS_A_TENFOLD);
    private static final double SEMITONE = StrictMath.pow(2, 1.0 / 12);

    /** A cue of {@code tier}, as loud as its files: the player's acts on their own bus, the rest among the effects. */
    static CueRule of(CueTier tier) {
        SoundBus bus = tier == CueTier.OWN_ACT ? SoundBus.OWN : SoundBus.EFFECTS;
        return new CueRule(tier, bus, 1, tier.voices(), 0, OptionalInt.empty(), false, false);
    }

    CueRule on(SoundBus other) {
        return new CueRule(this.tier, other, this.gain, this.voices, this.hush, this.ownGap, this.takeByNumber, this.neverRestored);
    }

    CueRule withDecibels(double louder) {
        return new CueRule(this.tier, this.bus, gain(louder), this.voices, this.hush, this.ownGap, this.takeByNumber, this.neverRestored);
    }

    CueRule withVoices(int most) {
        return new CueRule(this.tier, this.bus, this.gain, most, this.hush, this.ownGap, this.takeByNumber, this.neverRestored);
    }

    CueRule withHush(int frames) {
        return new CueRule(this.tier, this.bus, this.gain, this.voices, frames, this.ownGap, this.takeByNumber, this.neverRestored);
    }

    CueRule withOwnGap(int frames) {
        return new CueRule(this.tier, this.bus, this.gain, this.voices, this.hush, OptionalInt.of(frames), this.takeByNumber,
                this.neverRestored);
    }

    CueRule withTakeByNumber() {
        return new CueRule(this.tier, this.bus, this.gain, this.voices, this.hush, this.ownGap, true, this.neverRestored);
    }

    CueRule withNeverRestored() {
        return new CueRule(this.tier, this.bus, this.gain, this.voices, this.hush, this.ownGap, this.takeByNumber, true);
    }

    /** {@code decibels} as a factor. */
    static float gain(double decibels) {
        return (float) StrictMath.pow(10, decibels / DECIBELS_A_TENFOLD);
    }

    /** The gain {@code sounding} plays at. */
    float gainOf(Sounding sounding) {
        return this.tier.isCrowd() ? (float) (this.gain * varied(DECIBEL, scrambled(seedOf(sounding) + 1))) : this.gain;
    }

    /** How many times faster than it was made {@code sounding} plays, and so how much higher. */
    double rateOf(Sounding sounding) {
        return this.tier.isCrowd() ? varied(SEMITONE, scrambled(seedOf(sounding) + 2)) : 1;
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
        long seed = scrambled(sounding.cue().id().hashCode());
        seed = scrambled(seed ^ switch (sounding.source()) {
            case SoundSource.Enemy enemy -> enemy.id();
            case SoundSource.TowerCell(int x, int y) -> (long) x << Integer.SIZE | y;
            case SoundSource.Slot slot -> slot.key().hashCode();
            case SoundSource.Game _ -> 0;
        });
        return scrambled(seed ^ sounding.number().orElse(0));
    }

    /** Spreads what lies close together over all values: SplitMix64's step and finalizer (Sebastiano Vigna, public domain). */
    private static long scrambled(long seed) {
        long z = seed + 0x9E3779B97F4A7C15L;
        z = (z ^ (z >>> 30)) * 0xBF58476D1CE4E5B9L;
        z = (z ^ (z >>> 27)) * 0x94D049BB133111EBL;
        return z ^ (z >>> 31);
    }
}
