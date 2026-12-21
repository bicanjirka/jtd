package td.ui.tower;

import td.path.Vec2;
import td.ui.being.BeingPoint;
import td.ui.paint.BoardProjection;
import td.ui.render.FlockDraw;
import td.ui.render.TowerLook;
import td.ui.render.TowerPose;

import java.util.ArrayList;
import java.util.List;

/**
 * Where a look, at a tier and in a pose, has the points its transients start from, in cells: how high its top stands,
 * how high a ring round it circles, how far out along its aim and how high a shot leaves it, and how far a shot throws it back. A work's design
 * measures it as it builds a look; a frame builder places shots, spells and birds by it, in board pixels,
 * without a painter.
 */
record TowerAnchors(double top, double muzzle, double muzzleHeight, double recoil) {

    /** How far up the screen a part's top is lifted, as a share of its height: the board is seen from the south. */
    static final double LIFT = BoardProjection.LIFT;
    /** How far below a look's very top its crowning ball's middle is, in cells. */
    private static final double CROWN_DROP = 0.05;

    /** {@code look} at {@code tier} in {@code pose}: its work's anchors. */
    static TowerAnchors of(TowerLook look, int tier, TowerPose pose) {
        return of(TowerWorks.anchorsOf(TowerWorks.designOf(look), look, tier, pose));
    }

    /**
     * Where birds sit on {@code look} at {@code tier}, centred at {@code centerX, centerY}, in board pixels and in
     * order, each facing away from the middle; none on a look they never sit on.
     */
    static List<FlockDraw.Perch> perchesAt(TowerLook look, int tier, float centerX, float centerY, int scale) {
        List<BeingPoint> perches = TowerWorks.anchorsOf(TowerWorks.designOf(look), look, tier, TowerPose.idle()).perches();
        List<FlockDraw.Perch> placed = new ArrayList<>(perches.size());
        for (BeingPoint at : perches) {
            float floor = (float) (centerY + at.y() * scale);
            placed.add(new FlockDraw.Perch((float) (centerX + at.x() * scale), (float) (floor - LIFT * at.z() * scale),
                    floor, at.x() >= 0));
        }
        return placed;
    }

    /** A work's anchors. */
    private static TowerAnchors of(WorkAnchors work) {
        return new TowerAnchors(work.top(), work.muzzle(), work.muzzleHeight(), work.recoilSlide());
    }

    /**
     * Where a shot leaves a tower centred at {@code centerX, centerY}, its head turned to {@code heading}, in board
     * pixels: the head's far end at its middle height, lifted as the head is drawn. A look with no head shoots from its
     * top.
     */
    Vec2 muzzleAt(float centerX, float centerY, int scale, double heading) {
        return new Vec2((float) (centerX + Math.cos(heading) * this.muzzle * scale),
                (float) (centerY + Math.sin(heading) * this.muzzle * scale - LIFT * this.muzzleHeight * scale));
    }

    /** Its top, in board pixels: where a spell leaves a coil's or an orb's ball. */
    Vec2 crownAt(float centerX, float centerY, int scale) {
        return new Vec2(centerX, (float) (centerY - LIFT * (this.top - CROWN_DROP) * scale));
    }

    /** Its very top, in board pixels: where an Aerie's missiles leave its spire and its birds circle. */
    Vec2 topAt(float centerX, float centerY, int scale) {
        return new Vec2(centerX, (float) (centerY - LIFT * this.top * scale));
    }
}
