package td;

import td.util.RandomSource;

/** The game's luck, with a count of what was drawn since the wave began: two games in step have drawn as often. */
final class HuntLuck implements RandomSource {

    private final RandomSource drawn;
    private final HuntLuck counter;
    private long draws;

    private HuntLuck(RandomSource drawn, HuntLuck counter) {
        this.drawn = drawn;
        this.counter = counter == null ? this : counter;
    }

    static HuntLuck seeded(long seed) {
        return new HuntLuck(RandomSource.seeded(seed), null);
    }

    long draws() {
        return this.draws;
    }

    @Override
    public double nextDouble() {
        this.counter.draws++;
        return this.drawn.nextDouble();
    }

    @Override
    public long newGameSeed() {
        return this.drawn.newGameSeed();
    }

    @Override
    public RandomSource reseeded(long seed) {
        this.counter.draws = 0;
        return new HuntLuck(this.drawn.reseeded(seed), this.counter);
    }
}
