package td.ui.place;

import td.board.Landmark;
import td.board.LandmarkKind;
import td.path.Vec2;

import java.awt.geom.AffineTransform;
import java.util.List;

/**
 * What lies on the forest's floor: a fallen tree, ferns, stones, the stumps of the trees the Order felled for its barricade, and
 * the barricade's own beams once it is broken.
 */
final class WoodTraces {

    /** The number of the tree mushrooms grow by. */
    private static final int MUSHROOMS_AT = 1;

    private final HiveMap map;

    WoodTraces(HiveMap map) {
        this.map = map;
    }

    void lay(LaidPieces relief) {
        List<Landmark> trees = this.map.all(LandmarkKind.TREE).stream().filter(tree -> tree.y() >= 0).toList();
        for (int i = 0; i < trees.size(); i++) {
            Vec2 foot = HiveMap.foot(trees.get(i));
            relief.lay(WoodThings.roots(i), foot.x(), foot.y() - 0.08);
            if (i == MUSHROOMS_AT) {
                relief.lay(WoodThings.mushrooms(2), foot.x() - 0.62, foot.y() - 0.1);
            }
        }
        this.map.all(LandmarkKind.BARRICADE).forEach(track -> this.besideTheTrack(relief, track));
        this.deepWood(relief);
    }

    /** What the building of the barricade left beside {@code track}, and its breaking: all on its dry side. */
    private void besideTheTrack(LaidPieces relief, Landmark track) {
        double x = track.x();
        double y = track.y();
        boolean stands = this.map.roads().isClosedAt(track);
        relief.lay(WoodThings.fern(0.24, 6), x + 1.45, y + 1.02);
        relief.lay(WoodThings.stump(0.13, stands, 8), x + 1.5, y + 0.42);
        if (!stands) {
            relief.lay(WoodThings.brokenBeams(4), x + 1.38, y + 1.5);
        }
    }

    /**
     * What lies away from the track, each in the next roomiest spot on the side of the open land: on the other side runs the river.
     * Nothing where there is no forest, or one too narrow for it.
     */
    private void deepWood(LaidPieces relief) {
        double middle = (this.map.woodWest() + this.map.woodEast()) / 2;
        List<Vec2> east = this.roomiest(middle + 0.4, this.map.woodEast() - 0.3, 3);
        if (east.isEmpty()) {
            return;
        }
        // The two roomiest lie in one glade: a tree has fallen across it from the near one toward the other.
        fallenTree(relief, east.get(0).y() > east.get(1).y() ? east.get(0) : east.get(1));
        relief.lay(WoodThings.boulder(0.17, true, 4), east.get(2).x(), east.get(2).y());
    }

    private List<Vec2> roomiest(double from, double to, int many) {
        return Clearings.of(this.map, from, 0.3, to - from, this.map.tall() - 0.6, many);
    }

    /** A tree that fell away from {@code foot}, and what has come up under it. */
    private static void fallenTree(LaidPieces relief, Vec2 foot) {
        AffineTransform fallen = AffineTransform.getTranslateInstance(foot.x() - 0.34, foot.y() - 0.36);
        fallen.rotate(-1.12);
        relief.lay(WoodThings.trunk(1.45, 21), fallen);
        relief.lay(WoodThings.mushrooms(3), foot.x() - 0.28, foot.y() - 0.02);
        relief.lay(WoodThings.fern(0.27, 11), foot.x() + 0.2, foot.y() - 0.46);
        relief.lay(WoodThings.fern(0.2, 12), foot.x() + 0.36, foot.y() - 0.8);
    }
}
