package td.ui.enemy;

import td.ui.being.Being;
import td.ui.render.RankLook;

/** One look's being: how it is drawn, and the gait its feet and its pictures go by. */
record WalkingDesign(BeingDesign design, Gait gait) {

    /** The pose of one of {@code rank} standing still, from which every other pose is made. */
    BeingPose pose(RankLook rank) {
        return BeingPose.standing(rank, this.gait);
    }

    Being drawn(BeingPose pose) {
        return this.design.drawn(pose);
    }

    Being standing(RankLook rank) {
        return this.drawn(this.pose(rank));
    }
}
