package td.tower.mortar;

/**
 * What a shell's landing does past its blast's hit: the Crack it leaves, the aftershock that follows it, and the shells
 * a landing Flare calls onto itself. Each {@code withX} is a copy.
 *
 * @param crackStacks     the stacks a shell's share of Crack is worth before it is multiplied; 0 for no Crack
 * @param crackTimes      how many times that many stacks it is worth
 * @param aftershockShare the share of a shell's damage its aftershock deals; 0 for none
 * @param aftershockTicks how long after the shell lands its aftershock comes
 * @param calledShells    how many front shells of the magazine a landing Flare calls onto itself; 0 for none
 * @param callGapTicks    ticks between one called shell and the next
 */
record LandingSpec(int crackStacks, int crackTimes, float aftershockShare, int aftershockTicks, int calledShells,
                   int callGapTicks) {

    /** No Crack, no aftershock, no call. */
    static LandingSpec none() {
        return new LandingSpec(0, 1, 0f, 0, 0, 0);
    }

    /** Each shell's share of Crack worth at least {@code stacks} before it is multiplied. */
    LandingSpec withCrackStacks(int stacks) {
        return new LandingSpec(Math.max(this.crackStacks, stacks), this.crackTimes, this.aftershockShare,
                this.aftershockTicks, this.calledShells, this.callGapTicks);
    }

    /** Each shell's share of Crack worth {@code times} as many stacks, whatever sets them. */
    LandingSpec withCrackTimes(int times) {
        return new LandingSpec(this.crackStacks, this.crackTimes * times, this.aftershockShare, this.aftershockTicks,
                this.calledShells, this.callGapTicks);
    }

    /** A Normal's or a Flare's landing followed {@code ticks} later by an aftershock of {@code share} of its damage. */
    LandingSpec withAftershock(float share, int ticks) {
        return new LandingSpec(this.crackStacks, this.crackTimes, share, ticks, this.calledShells, this.callGapTicks);
    }

    /** A landing Flare calling the {@code shells} front shells of the magazine onto itself, {@code gapTicks} apart. */
    LandingSpec withCalls(int shells, int gapTicks) {
        return new LandingSpec(this.crackStacks, this.crackTimes, this.aftershockShare, this.aftershockTicks, shells,
                gapTicks);
    }

    /** The stacks each shell's share of Crack is worth; none for a Mortar that doesn't crack. */
    int cracks() {
        return this.crackStacks * this.crackTimes;
    }

    boolean shakesAfter() {
        return this.aftershockShare > 0f;
    }
}
