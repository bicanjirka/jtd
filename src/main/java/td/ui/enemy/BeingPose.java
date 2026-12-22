package td.ui.enemy;

import td.ui.render.AffixLook;
import td.ui.render.RankLook;

/**
 * What a being's design draws it from: its rank, the one affix it shows, how its look walks ({@code walk}), where it is in its stride
 * ({@code gait}, 0 to 1 for one full stride), how far a cast has wound up ({@code cast}, 0 to 1), how far gone it is
 * ({@code death}, 0 alive to 1 gone) and which of its bodies it wears ({@code body}, by the number its frame builder gave
 * it, 0 for one with a single body).
 */
record BeingPose(RankLook rank, AffixLook affix, Gait walk, double gait, double cast, double death, int body) {

    private static final double HOVER = 0.9;
    private static final double HOVER_BOB = 0.05;

    /**
     * Where a foot is, in body radii: {@code ahead} of the place it hangs from, along the way the body faces, and
     * {@code up} off the ground.
     */
    record Foot(double ahead, double up) {
    }

    static BeingPose standing(RankLook rank, Gait walk) {
        return new BeingPose(rank, AffixLook.NONE, walk, 0, 0, 0, 0);
    }

    BeingPose withAffix(AffixLook shown) {
        return new BeingPose(this.rank, shown, this.walk, this.gait, this.cast, this.death, this.body);
    }

    BeingPose withGait(double stride) {
        return new BeingPose(this.rank, this.affix, this.walk, stride, this.cast, this.death, this.body);
    }

    BeingPose withCast(double windUp) {
        return new BeingPose(this.rank, this.affix, this.walk, this.gait, windUp, this.death, this.body);
    }

    BeingPose withDeath(double gone) {
        return new BeingPose(this.rank, this.affix, this.walk, this.gait, this.cast, gone, this.body);
    }

    BeingPose withBody(int worn) {
        return new BeingPose(this.rank, this.affix, this.walk, this.gait, this.cast, this.death, worn);
    }

    /**
     * Where what swings {@code times} a stride is in its swing, in radians. It is told in whole steps, so the poses of a stride
     * that repeat it are equal to the last bit and share their pictures: anything that repeats within a stride reads this, never
     * a sine of the stride times a number.
     */
    double phase(int times) {
        return 2 * Math.PI * Math.floorMod(Math.round(this.gait * Gait.STEPS) * times, Gait.STEPS) / Gait.STEPS;
    }

    /** Where the stride's swing is, from -1 to 1: a foot forward on one side, then on the other. */
    double step() {
        return Math.sin(2 * Math.PI * this.gait);
    }

    /**
     * Where the foot is that lands {@code phase} of a stride before the stride starts: a biped's two are half a stride
     * apart. For half of its stride it bears the body and stays on the ground it stands on, moving back under the body as
     * fast as the body walks; for the other half it swings forward lifted, leaving and landing at the ground's own speed,
     * so it neither slides nor kicks.
     */
    Foot foot(double phase) {
        double along = this.gait + phase - Math.floor(this.gait + phase);
        double stride = this.walk.strideRadii();
        if (along < 0.5) {
            return new Foot(stride * (0.25 - along), 0);
        }
        double swung = 2 * along - 1;
        double overGround = stride * swung * swung * (3 - 2 * swung);
        return new Foot(overGround - stride * (0.25 + swung / 2), this.walk.lift() * Math.sin(Math.PI * swung));
    }

    /** This pose's of a number a rank: a look's ladder, one row for each thing that grows along it. */
    double ranked(double grunt, double soldier, double veteran, double elite, double champion) {
        return switch (this.rank) {
            case GRUNT -> grunt;
            case SOLDIER -> soldier;
            case VETERAN -> veteran;
            case ELITE -> elite;
            case CHAMPION -> champion;
        };
    }

    /**
     * How high a flier floats: every one in the same low band, bobbing in it, and settling as it dies. Its veil on the ground
     * lies far enough off to leave floor between.
     */
    double hover() {
        return (HOVER + HOVER_BOB * Math.sin(this.phase(2))) * (1 - this.death);
    }

    boolean atLeast(RankLook least) {
        return this.rank.atLeast(least);
    }
}
