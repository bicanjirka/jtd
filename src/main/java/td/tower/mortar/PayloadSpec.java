package td.tower.mortar;

/**
 * How a payload shell's ground grows past its own, and what the Normals behind it carry of it.
 *
 * @param extraTicks    ticks its ground lasts longer
 * @param normalsCarry  the share of a pulse of its ground that the blast of a Normal right behind it puts on what it
 *                      reaches; 0 for none
 */
record PayloadSpec(int extraTicks, float normalsCarry) {

    public static PayloadSpec none() {
        return new PayloadSpec(0, 0f);
    }

    public PayloadSpec longer(int ticks) {
        return new PayloadSpec(this.extraTicks + ticks, this.normalsCarry);
    }

    /** Normal shells' blasts carrying {@code share} more of a pulse of the payload's ground. */
    public PayloadSpec carriedByNormals(float share) {
        return new PayloadSpec(this.extraTicks, this.normalsCarry + share);
    }
}
