package td.ui.board;

import td.enemy.CastEnd;
import td.enemy.EnemyMob;
import td.enemy.EnemyMobVisitor;
import td.enemy.MobCasting;
import td.path.ArcLengthPath;
import td.path.PathPose;
import td.path.Vec2;
import td.ui.paint.Easing;
import td.ui.paint.MomentLength;
import td.ui.place.TurnTimes;
import td.ui.render.PathMarkerBrightness;
import td.ui.render.PathMarkerDraw;
import td.ui.render.PathMarkerShape;
import td.ui.render.PlaceDraw;
import td.ui.render.PlaceScene;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

/**
 * Describes each path as a dim dash trail tracing its whole course and chevrons travelling along it, placed by arc length
 * along its real geometry - the same {@link ArcLengthPath} enemies walk. Each layer's look is one {@link MarkerStyle}
 * constant, and every marker has a facing. While a boss winds time up the chevrons run back, by one gap between two of
 * them in all: they are alike, so the marks stand where they would have stood without it once it is wound up.
 */
final class PathMarkerFrameBuilder {

    // Half a baseline enemy's pace at normal speed; deliberately not derived from simulation
    // constants.
    private static final float MOVING_CELLS_PER_SECOND = 0.4f;

    /** How long they take to run on to where they would be when a turn of time is broken half wound up. */
    private static final int FREED_TICKS = MomentLength.LONG.ticks();

    private static final MarkerStyle STATIC =
            MarkerStyle.of(PathMarkerShape.DASH, PathMarkerBrightness.STATIC, 0.5f, 0.053f);
    private static final MarkerStyle MOVING =
            MarkerStyle.of(PathMarkerShape.CHEVRON, PathMarkerBrightness.MOVING, 3f, 0.112f);
    /** The most of a chevron's wing that may reach out of the strip others leave to the marks. */
    private static final double TIPS = 0.2;

    static {
        if (MOVING.sizeCells() * PathMarkerDraw.CHEVRON_WINGS * (1 - TIPS) > PathMarkerDraw.STRIP_CELLS) {
            throw new IllegalStateException("The chevrons have outgrown the strip that what lies on a lane leaves them");
        }
    }

    private PathMarkerFrameBuilder() {
    }

    /**
     * The markers of every lane {@code lanes} has, in their order, the chevrons run back by {@code ranBack} of the gap
     * between two. All but the first {@code laid} of the lanes come with the ground that is spreading.
     */
    static List<PathMarkerDraw> build(LaneSketch lanes, int scale, double animationSeconds, double ranBack, int laid) {
        List<PathMarkerDraw> draws = new ArrayList<>();
        for (LaneSketch.Course course : lanes.courses()) {
            boolean comes = course.lane() >= laid;
            for (ArcLengthPath.Span stretch : course.marked()) {
                addDashes(draws, course, stretch, scale, comes);
                addChevrons(draws, course, stretch, scale, animationSeconds, ranBack, comes);
            }
        }
        return draws;
    }

    /**
     * The markers of every lane {@code lanes} has while {@code place} turns its roads: those of the act before go out as they
     * were, and the new ones run out from where the first of their lanes begins. The first lane of either act walks the main
     * road, one way or the other, so its dashes stay.
     */
    static List<PathMarkerDraw> turning(LaneSketch lanes, int scale, double animationSeconds, PlaceDraw place) {
        PlaceScene scene = place.scene().orElseThrow();
        List<PathMarkerDraw> draws = new ArrayList<>();
        for (ArcLengthPath.Span stretch : lanes.courses().getFirst().marked()) {
            addDashes(draws, lanes.courses().getFirst(), stretch, scale, false);
        }
        float left = (float) TurnTimes.marksLeft(scene);
        if (left > 0) {
            for (PathMarkerDraw marker : turned(lanes.left(), scale, animationSeconds)) {
                draws.add(marker.withStrength(left));
            }
        }
        Vec2 from = lanes.lines().getFirst().poseAt(0).position();
        for (PathMarkerDraw marker : turned(lanes.courses(), scale, animationSeconds)) {
            float come = (float) TurnTimes.marksCome(scene, Math.hypot(marker.x() - from.x(), marker.y() - from.y()) / scale);
            if (come > 0) {
                draws.add(marker.withStrength(come));
            }
        }
        return draws;
    }

    /** The markers of every lane {@code lanes} has once nobody walks them any more: the dashes, and the chevrons as strongly as is {@code left}. */
    static List<PathMarkerDraw> ending(LaneSketch lanes, int scale, double animationSeconds, double left) {
        List<PathMarkerDraw> draws = new ArrayList<>();
        for (LaneSketch.Course course : lanes.courses()) {
            for (ArcLengthPath.Span stretch : course.marked()) {
                addDashes(draws, course, stretch, scale, false);
                if (left > 0) {
                    List<PathMarkerDraw> chevrons = new ArrayList<>();
                    addChevrons(chevrons, course, stretch, scale, animationSeconds, 0, false);
                    for (PathMarkerDraw chevron : chevrons) {
                        draws.add(chevron.withStrength((float) left));
                    }
                }
            }
        }
        return draws;
    }

    /** The markers of {@code courses} that a turn of the roads changes: all but the dashes of the first. */
    private static List<PathMarkerDraw> turned(List<LaneSketch.Course> courses, int scale, double animationSeconds) {
        List<PathMarkerDraw> draws = new ArrayList<>();
        for (int i = 0; i < courses.size(); i++) {
            for (ArcLengthPath.Span stretch : courses.get(i).marked()) {
                if (i > 0) {
                    addDashes(draws, courses.get(i), stretch, scale, false);
                }
                addChevrons(draws, courses.get(i), stretch, scale, animationSeconds, 0, false);
            }
        }
        return draws;
    }

    private static void addDashes(List<PathMarkerDraw> draws, LaneSketch.Course course, ArcLengthPath.Span stretch, int scale, boolean comes) {
        addLayer(draws, course, stretch, scale, STATIC, 0.0, 0.0, comes);
    }

    private static void addChevrons(List<PathMarkerDraw> draws, LaneSketch.Course course, ArcLengthPath.Span stretch, int scale,
            double animationSeconds, double ranBack, boolean comes) {
        addLayer(draws, course, stretch, scale, MOVING, animationSeconds * MOVING_CELLS_PER_SECOND * scale, ranBack, comes);
    }

    /**
     * How far the chevrons have run back, in gaps between two of them, as {@code enemies} wind time up: from 0 as a
     * wind-up begins to 1, which looks the same, as it is whole, and from wherever it was broken on to 0 again.
     */
    static double ranBack(EnemyMob[] enemies, int gameTime, double interpolationAlpha) {
        double back = 0;
        for (EnemyMob enemy : enemies) {
            MobCasting casting = enemy.accept(EnemyMobVisitor.AS_DEFINED).moments().casting();
            if (casting.turnsTime()) {
                back += Easing.inOut(casting.woundUpAt(gameTime, interpolationAlpha));
                continue;
            }
            Optional<CastEnd> cut = casting.turnCutWithin(gameTime, FREED_TICKS);
            if (cut.isPresent()) {
                double freed = (gameTime - cut.get().tick() + interpolationAlpha) / FREED_TICKS;
                back += Easing.inOut(cut.get().windUp().fill()) * (1 - Easing.inOut(freed));
            }
        }
        return back;
    }

    /** The marks of {@code style} along {@code stretch}: at least one, so that a road with little ground of its own still shows its way. */
    private static void addLayer(List<PathMarkerDraw> draws, LaneSketch.Course course, ArcLengthPath.Span stretch, int scale, MarkerStyle style,
            double offset, double ranBack, boolean comes) {
        double length = stretch.to() - stretch.from();
        float targetSpacing = style.spacingCells() * scale;
        int count = Math.max(1, (int) Math.round(length / targetSpacing));
        // Its length over count keeps spacing uniform with no seam at the wrap.
        double spacing = length / count;
        float size = style.sizeCells() * scale;
        for (int i = 0; i < count; i++) {
            PathPose pose = course.line().poseAt(stretch.from() + mod((i - ranBack) * spacing + offset, length));
            draws.add(new PathMarkerDraw(style.shape(), style.brightness(), course.color(), (float) pose.position().x(),
                    (float) pose.position().y(), pose.facingRadians(), size, 1f, comes));
        }
    }

    private static double mod(double value, double modulus) {
        double remainder = value % modulus;
        return remainder < 0 ? remainder + modulus : remainder;
    }

    /** One layer's symbol, spacing, size and brightness; the colour comes from the path. */
    private record MarkerStyle(PathMarkerShape shape, PathMarkerBrightness brightness, float spacingCells, float sizeCells) {
        static MarkerStyle of(PathMarkerShape shape, PathMarkerBrightness brightness, float spacingCells, float sizeCells) {
            return new MarkerStyle(shape, brightness, spacingCells, sizeCells);
        }
    }
}
