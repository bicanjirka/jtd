package td.ui.enemy;

import td.ui.render.RankLook;

/**
 * What a being's design draws it from: its rank, how its look walks ({@code walk}), where it is in its stride
 * ({@code gait}, 0 to 1 for one full stride), how far a cast has wound up ({@code cast}, 0 to 1), how far gone it is
 * ({@code death}, 0 alive to 1 gone) and which of its bodies it wears ({@code body}, by the number its frame builder gave
 * it, 0 for one with a single body).
 */
record BeingPose(RankLook rank, Gait walk, double gait, double cast, double death, int body) {

    /**
     * Where a foot is, in body radii: {@code ahead} of the place it hangs from, along the way the body faces, and
     * {@code up} off the ground.
     */
    record Foot(double ahead, double up) {
    }

    static BeingPose standing(RankLook rank, Gait walk) {
        return new BeingPose(rank, walk, 0, 0, 0, 0);
    }

    BeingPose withGait(double stride) {
        return new BeingPose(this.rank, this.walk, stride, this.cast, this.death, this.body);
    }

    BeingPose withCast(double windUp) {
        return new BeingPose(this.rank, this.walk, this.gait, windUp, this.death, this.body);
    }

    BeingPose withDeath(double gone) {
        return new BeingPose(this.rank, this.walk, this.gait, this.cast, gone, this.body);
    }

    BeingPose withBody(int worn) {
        return new BeingPose(this.rank, this.walk, this.gait, this.cast, this.death, worn);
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

    boolean atLeast(RankLook least) {
        return this.rank.atLeast(least);
    }
}
