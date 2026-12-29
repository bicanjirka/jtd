package td.ui.place;

import td.board.Landmark;
import td.board.LandmarkKind;
import td.path.Vec2;
import td.ui.render.PlaceDraw;
import td.ui.render.PlaceStage;

import java.util.Arrays;
import java.util.List;

/**
 * Where on its board the parts of the hive's place lie, in cells, all of it told from the level's landmarks and roads: the
 * forest is where the trees stand, the comb all that lies west of it, and the open land what is left.
 */
final class HiveMap {

    private final Place.Site site;
    private final HiveRoads roads;
    private final RoadGaps gaps;
    private final double woodWest;
    private final double woodEast;

    HiveMap(Place.Site site) {
        this.site = site;
        this.roads = new HiveRoads(site.stage(), site.board().scale());
        this.gaps = new RoadGaps(this.roads.all(), site.wide(), site.tall());
        List<Landmark> wood = this.all(LandmarkKind.TREE, LandmarkKind.BARRICADE);
        this.woodWest = Landmark.woodWest(site.stage().landmarks()).orElse(0);
        this.woodEast = wood.stream().mapToInt(at -> at.x() + at.wide()).max().orElse(0);
    }

    PlaceStage stage() {
        return this.site.stage();
    }

    HiveRoads roads() {
        return this.roads;
    }

    /** In cells, how far {@code x, y} is from the nearest road, open or closed, up to more than a relief asks about. */
    double gap(double x, double y) {
        return this.gaps.at(x, y);
    }

    double wide() {
        return this.site.wide();
    }

    double tall() {
        return this.site.tall();
    }

    /** Where the forest begins, and the comb ends. */
    double woodWest() {
        return this.woodWest;
    }

    /** Where the forest ends, and the open land begins. */
    double woodEast() {
        return this.woodEast;
    }

    /** Whether the hive lives and the village lies dark: in every act after the first, until the level is won. */
    boolean swarms() {
        return swarms(this.stage());
    }

    static boolean swarms(PlaceStage stage) {
        return stage.act() > 0 && stage.past() < stage.rounds();
    }

    /** How far the boss that waits in this stage is out in {@code place}, also where the stage after it is already told and spreads over it. */
    double left(PlaceDraw place) {
        return place.stage().past() > this.stage().past() ? 1 : place.left();
    }

    /** How far that boss's shape has faded from where it waits, told as {@link #left} is. */
    double faded(PlaceDraw place) {
        return place.stage().past() > this.stage().past() ? 1 : place.faded();
    }

    /** The landmarks of {@code kinds}, as the level lists them. */
    List<Landmark> all(LandmarkKind... kinds) {
        List<LandmarkKind> asked = Arrays.asList(kinds);
        return this.stage().landmarks().stream().filter(landmark -> asked.contains(landmark.kind())).toList();
    }

    /** In cells, how far {@code x, y} is from the cells of the nearest of {@code landmarks}. */
    static double toNearest(List<Landmark> landmarks, double x, double y) {
        double nearest = Double.MAX_VALUE;
        for (Landmark at : landmarks) {
            nearest = Math.min(nearest, Math.hypot(Math.max(0, Math.max(at.x() - x, x - at.x() - at.wide())),
                    Math.max(0, Math.max(at.y() - y, y - at.y() - at.tall()))));
        }
        return nearest;
    }

    /** The middle of {@code landmark}'s cells. */
    static Vec2 middle(Landmark landmark) {
        return new Vec2(landmark.x() + landmark.wide() / 2.0, landmark.y() + landmark.tall() / 2.0);
    }

    /** The middle of the near edge of {@code landmark}'s cells: where what stands on them has its foot. */
    static Vec2 foot(Landmark landmark) {
        return new Vec2(landmark.x() + landmark.wide() / 2.0, landmark.y() + landmark.tall());
    }
}
