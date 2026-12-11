package td.ui.board;

import td.board.GroundSign;
import td.enemy.Rank;
import td.path.ArcLengthPath;
import td.path.PathPose;
import td.path.Vec2;
import td.ui.render.GroundSignDraw;
import td.world.LoadedLevel;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Optional;
import java.util.OptionalInt;

/**
 * Describes what a level's {@link GroundSign} lays in its ground after each count of rounds sent. It is a function of
 * the level's lanes and its script alone, so it is worked out once per level and only looked up by the frame.
 */
final class SignFrameBuilder {

    /** In cells: how long a star's longest ray is, how far soot fans out, how wide a husk is and a full heap of sand. */
    private static final float STAR_CELLS = 0.5f;
    private static final float SOOT_CELLS = 1.25f;
    private static final float HUSK_CELLS = 0.42f;
    private static final float HEAP_CELLS = 1.1f;
    /** Where along the lane, as shares of its length, husks lie beside it, and how far to its side. */
    private static final double[] HUSKS_ALONG = {0.36, 0.71};
    private static final double HUSKS_ASIDE_CELLS = 1.05;
    /** In cells: how near a lane a husk may lie, and two crossings be and count as one. */
    private static final double CLEAR_OF_LANE_CELLS = 0.85;
    private static final double SAME_PLACE_CELLS = 0.5;

    private final LoadedLevel level;
    private final List<ArcLengthPath> courses;
    private final float cell;

    private SignFrameBuilder(LoadedLevel level) {
        this.level = level;
        this.courses = level.paths().stream().map(path -> path.lane().course()).flatMap(Optional::stream).toList();
        this.cell = level.board().scale();
    }

    /** What {@code level}'s sign lays in its ground with {@code k} rounds sent, at {@code k}, for every count from none to all. */
    static List<List<GroundSignDraw>> byRoundsSent(LoadedLevel level) {
        SignFrameBuilder signs = new SignFrameBuilder(level);
        int rounds = level.waveCount();
        List<List<GroundSignDraw>> plans = new ArrayList<>(rounds + 1);
        if (signs.courses.size() != level.pathCount()) {
            plans.add(List.of());
            return plans;
        }
        for (int sent = 0; sent <= rounds; sent++) {
            plans.add(signs.after(sent, rounds));
        }
        return List.copyOf(plans);
    }

    private List<GroundSignDraw> after(int sent, int rounds) {
        return switch (this.level.ground().sign()) {
            case NONE -> List.of();
            case SEAM -> this.bossRound().stream().filter(round -> sent <= round).boxed()
                    .<GroundSignDraw>map(_ -> new GroundSignDraw.Seam(this.bossCourse(), this.cell)).toList();
            case STARS -> this.stars();
            case HUSKS -> this.husks();
            case SOOT -> this.soot();
            case SAND -> this.sand(rounds == 0 ? 0f : sent / (float) rounds);
        };
    }

    /** The first round that sends a boss, which is the level's own. */
    private OptionalInt bossRound() {
        for (int round = 0; round < this.level.waveCount(); round++) {
            if (this.level.highestRankAt(round) == Rank.BOSS) {
                return OptionalInt.of(round);
            }
        }
        return OptionalInt.empty();
    }

    /** The course of the lane its boss walks: the first that sends one in the boss's round, else the first lane. */
    private ArcLengthPath bossCourse() {
        int round = this.bossRound().orElse(0);
        for (int lane = 0; lane < this.courses.size() && round < this.level.waveCount(); lane++) {
            if (this.level.paths().get(lane).waves().get(round).highestRank() == Rank.BOSS) {
                return this.courses.get(lane);
            }
        }
        return this.courses.getFirst();
    }

    private List<GroundSignDraw> stars() {
        List<GroundSignDraw> stars = new ArrayList<>();
        List<Vec2> crossings = this.crossings();
        for (int i = 0; i < crossings.size(); i++) {
            stars.add(new GroundSignDraw.Star((float) crossings.get(i).x(), (float) crossings.get(i).y(), STAR_CELLS * this.cell, i));
        }
        return List.copyOf(stars);
    }

    /** Where any two lanes cross, each place once. */
    private List<Vec2> crossings() {
        List<Vec2> crossings = new ArrayList<>();
        for (int a = 0; a < this.courses.size(); a++) {
            for (int b = a + 1; b < this.courses.size(); b++) {
                ArcLengthPath course = this.courses.get(a);
                for (double along : course.crossings(this.courses.get(b))) {
                    Vec2 at = course.poseAt(along).position();
                    if (crossings.stream().noneMatch(seen -> distance(seen, at) < SAME_PLACE_CELLS * this.cell)) {
                        crossings.add(at);
                    }
                }
            }
        }
        return crossings;
    }

    /** Soot where every other lane cuts the boss's, past the first place one does, blown the way that lane runs. */
    private List<GroundSignDraw> soot() {
        ArcLengthPath boss = this.bossCourse();
        List<PathPose> cuts = new ArrayList<>();
        List<Double> alongs = new ArrayList<>();
        for (ArcLengthPath other : this.courses) {
            if (other != boss) {
                for (double along : boss.crossings(other)) {
                    alongs.add(along);
                    cuts.add(nearest(other, boss.poseAt(along).position()));
                }
            }
        }
        List<Integer> order = new ArrayList<>();
        for (int i = 0; i < cuts.size(); i++) {
            order.add(i);
        }
        order.sort(Comparator.comparingDouble(alongs::get));
        List<GroundSignDraw> soot = new ArrayList<>();
        for (int i = 1; i < order.size(); i++) {
            PathPose cut = cuts.get(order.get(i));
            soot.add(new GroundSignDraw.Soot((float) cut.position().x(), (float) cut.position().y(), SOOT_CELLS * this.cell,
                    (float) cut.facingRadians(), i));
        }
        return List.copyOf(soot);
    }

    /** Where {@code course} crosses nearest {@code at}, and which way it runs there. */
    private static PathPose nearest(ArcLengthPath course, Vec2 at) {
        PathPose nearest = course.poseAt(0);
        for (double along = 0; along <= course.totalLength(); along += 1) {
            PathPose pose = course.poseAt(along);
            if (distance(pose.position(), at) < distance(nearest.position(), at)) {
                nearest = pose;
            }
        }
        return nearest;
    }

    /** Husks beside the boss's lane, on whichever side of it no lane runs. */
    private List<GroundSignDraw> husks() {
        ArcLengthPath lane = this.bossCourse();
        List<GroundSignDraw> husks = new ArrayList<>();
        for (int i = 0; i < HUSKS_ALONG.length; i++) {
            PathPose pose = lane.poseAt(lane.totalLength() * HUSKS_ALONG[i]);
            for (int side : new int[] {1, -1}) {
                double aside = side * HUSKS_ASIDE_CELLS * this.cell;
                Vec2 at = new Vec2(pose.position().x() - Math.sin(pose.facingRadians()) * aside,
                        pose.position().y() + Math.cos(pose.facingRadians()) * aside);
                if (this.isClearOfLanes(at)) {
                    husks.add(new GroundSignDraw.Husks((float) at.x(), (float) at.y(), HUSK_CELLS * this.cell, i));
                    break;
                }
            }
        }
        return List.copyOf(husks);
    }

    private boolean isClearOfLanes(Vec2 at) {
        if (at.x() < 0 || at.y() < 0 || at.x() > this.level.board().maxX() || at.y() > this.level.board().maxY()) {
            return false;
        }
        double step = this.cell / 4.0;
        for (ArcLengthPath course : this.courses) {
            for (double along = 0; along <= course.totalLength(); along += step) {
                if (distance(course.poseAt(along).position(), at) < CLEAR_OF_LANE_CELLS * this.cell) {
                    return false;
                }
            }
        }
        return true;
    }

    /** The thread of sand at the crossing nearest the middle of the board, over a heap {@code heap} of its full size. */
    private List<GroundSignDraw> sand(float heap) {
        Vec2 middle = new Vec2(this.level.board().maxX() / 2.0, this.level.board().maxY() / 2.0);
        return this.crossings().stream().min(Comparator.comparingDouble(at -> distance(at, middle)))
                .<GroundSignDraw>map(waist -> new GroundSignDraw.Sand((float) waist.x(), (float) waist.y(), HEAP_CELLS * this.cell, heap))
                .stream().toList();
    }

    private static double distance(Vec2 a, Vec2 b) {
        return Math.hypot(a.x() - b.x(), a.y() - b.y());
    }
}
