package td.ui.tower;

import td.path.Vec2;
import td.ui.paint.BoardProjection;
import td.ui.render.TowerLook;
import td.ui.render.TowerPose;

/**
 * Where a look, at a tier and in a pose, has the points its transients start from, in cells: how high its top stands,
 * how high a ring round it circles, and how far out along its aim and how high a shot leaves it. A work's design or a
 * foundation measures it as it builds a look; a frame builder places shots, spells and nests by it, in board pixels,
 * without a painter.
 */
record TowerAnchors(double top, double nest, double muzzle, double muzzleHeight) {

    /** How far up the screen a part's top is lifted, as a share of its height: the board is seen from the south. */
    static final double LIFT = BoardProjection.LIFT;
    /** How far below a look's very top its crowning ball's middle is, in cells. */
    private static final double CROWN_DROP = 0.05;

    /** {@code look} at {@code tier} in {@code pose}: its work's anchors, or its foundation's while no family draws it. */
    static TowerAnchors of(TowerLook look, int tier, TowerPose pose) {
        return TowerWorks.designOf(look).map(design -> of(TowerWorks.anchorsOf(design, look, tier, pose)))
                .orElseGet(() -> TowerFoundations.of(look, tier, pose).anchors());
    }

    /** A work's anchors, a ring round it circling its top. */
    private static TowerAnchors of(WorkAnchors work) {
        return new TowerAnchors(work.top(), work.top(), work.muzzle(), work.muzzleHeight());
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

    /** The centre of the ring a nest circles on, in board pixels: its top. */
    Vec2 nestAt(float centerX, float centerY, int scale) {
        return new Vec2(centerX, (float) (centerY - LIFT * this.nest * scale));
    }
}
