package td.util;

/** Turns a seed into one that is far from its neighbours, the same in every run of the program. */
public final class SeedScrambler {

    private SeedScrambler() {
    }

    /**
     * Spreads what lies close together over all values, no two seeds to the same: SplitMix64's step and finalizer
     * (Sebastiano Vigna, public domain).
     */
    public static long scrambled(long seed) {
        long z = seed + 0x9E3779B97F4A7C15L;
        z = (z ^ (z >>> 30)) * 0xBF58476D1CE4E5B9L;
        z = (z ^ (z >>> 27)) * 0x94D049BB133111EBL;
        return z ^ (z >>> 31);
    }
}
