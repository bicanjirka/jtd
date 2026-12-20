package td.ui.tower;

import td.ui.being.BeingPoint;

/**
 * The Strider's measures at a tier, in cells: the footing's top, how thick Tier IV makes its masses, how much the tier
 * grows it, where its hip stands, and its barrel at rest: how wide, how far out and up it reaches, where it starts. Its
 * work is built on them, and what its frame builder places round it (the steam off its pump) stands by them.
 */
record MortarStrider(double z, double k, double grown, double hip, double wide, double reach, double rise,
                     double baseZ) {

    /** How far a shot slides the barrel down its own length, in cells. */
    private static final double KICK = 0.1;
    /** A full squat spreads the feet this much further out, in cells. */
    private static final double SPREAD = 0.04;

    /** How wide the barrel of a Mortar without a tier is, in cells. */
    static final double PLAIN_BARREL = 0.15;

    static MortarStrider of(int tier, boolean longBarrel) {
        int tall = Math.min(tier, WorkPose.TIERS - 2);
        double z = WorkFooting.top(tier);
        double k = WorkFooting.thick(tier);
        double grown = 1 + 0.06 * tall;
        double hip = z + 0.22 * grown;
        double rise = (0.4 + (longBarrel ? 0.12 : 0)) * grown;
        return new MortarStrider(z, k, grown, hip, PLAIN_BARREL * grown * k, 0.1 * grown, rise, hip + 0.05);
    }

    /** This Strider with its barrel straight up over its middle, as it stands between waves, its mouth as high. */
    MortarStrider upright() {
        return new MortarStrider(this.z, this.k, this.grown, this.hip, this.wide, 0, this.rise, this.baseZ);
    }

    /** The top of the pump of a Mortar of {@code tier}, cocked: where its steam is let off. */
    static BeingPoint pumpTopAt(int tier) {
        MortarStrider s = of(tier, false);
        return new BeingPoint(0.26 * s.k(), 0.14 * s.k(), s.z() + 0.24);
    }

    double mouthX() {
        return this.reach;
    }

    double mouthZ() {
        return this.baseZ + this.rise;
    }

    /** How far out a foot stands, {@code squat} of the way down. */
    double feet(boolean great, double squat) {
        return 0.27 * this.grown * (great ? 1.12 : 1) + SPREAD * squat;
    }

    /** How far a shot that has thrown it back all the way slides the barrel in plan, and down. */
    double slideBack() {
        return KICK * this.reach / Math.hypot(this.reach, this.rise);
    }

    double slideDown() {
        return KICK * this.rise / Math.hypot(this.reach, this.rise);
    }
}
