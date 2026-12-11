package td.ui.enemy;

import td.ui.render.RankLook;

/**
 * What a being's design draws it from: its rank, where it is in its stride ({@code gait}, 0 to 1 for one full stride),
 * how far a cast has wound up ({@code cast}, 0 to 1), how far gone it is ({@code death}, 0 alive to 1 gone) and which
 * of its bodies it wears ({@code body}, by the number its frame builder gave it, 0 for one with a single body).
 */
record BeingPose(RankLook rank, double gait, double cast, double death, int body) {

    static BeingPose standing(RankLook rank) {
        return new BeingPose(rank, 0, 0, 0, 0);
    }

    BeingPose withGait(double stride) {
        return new BeingPose(this.rank, stride, this.cast, this.death, this.body);
    }

    BeingPose withCast(double windUp) {
        return new BeingPose(this.rank, this.gait, windUp, this.death, this.body);
    }

    BeingPose withDeath(double gone) {
        return new BeingPose(this.rank, this.gait, this.cast, gone, this.body);
    }

    BeingPose withBody(int worn) {
        return new BeingPose(this.rank, this.gait, this.cast, this.death, worn);
    }

    /** Where the stride's swing is, from -1 to 1: a foot forward on one side, then on the other. */
    double step() {
        return Math.sin(2 * Math.PI * this.gait);
    }

    boolean atLeast(RankLook least) {
        return this.rank.atLeast(least);
    }
}
