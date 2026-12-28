package td.ui.board;

import td.board.GroundSign;
import td.enemy.EnemyDefinition;
import td.enemy.StandRule;
import td.path.ArcLengthPath;
import td.path.PathPose;
import td.path.Point;
import td.path.Vec2;
import td.ui.render.GroundSignDraw;
import td.wave.Wave;
import td.world.LoadedLevel;
import td.world.PathRuntime;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Optional;
import java.util.OptionalInt;

/**
 * Describes what a level's {@link GroundSign} lays in its ground after each count of rounds sent. It is a function of
 * the level's lanes and its script alone, so it is worked out once per level and only looked up by the frame. The lanes
 * are those of the round its boss comes in, and of the first round where none does.
 */
final class SignFrameBuilder {

    /** In cells: how long a star's longest ray is, how far soot fans out, how wide a husk is and a full heap of sand. */
    private static final float STAR_CELLS = 0.5f;
    private static final float SOOT_CELLS = 1.25f;
    private static final float HUSK_CELLS = 0.42f;
    private static final float HEAP_CELLS = 1.1f;
    private static final float STAND_MARK_CELLS = 0.62f;
    /** Where along the lane, as shares of its length, husks lie beside it, and how far to its side. */
    private static final double[] HUSKS_ALONG = {0.36, 0.71};
    private static final double HUSKS_ASIDE_CELLS = 1.05;
    /** In cells: how near a lane a husk may lie, and two crossings be and count as one. */
    private static final double CLEAR_OF_LANE_CELLS = 0.85;
    private static final double SAME_PLACE_CELLS = 0.5;

    private final LoadedLevel level;
    private final List<PathRuntime> lanes;
    private final List<ArcLengthPath> courses;
    private final float cell;

    private SignFrameBuilder(LoadedLevel level) {
        this.level = level;
        this.lanes = level.lanesAt(this.bossRound().orElse(0));
        List<ArcLengthPath> found = new ArrayList<>();
        for (PathRuntime path : this.lanes) {
            Optional<ArcLengthPath> course = path.lane().course();
            if (course.isPresent()) {
                found.add(course.get());
            }
        }
        this.courses = List.copyOf(found);
        this.cell = level.board().scale();
    }

    /**
     * What {@code level}'s sign lays in its ground with {@code k} rounds sent, at {@code k}, for every count from none to
     * all. What does not change with the rounds sent is worked out once.
     */
    static List<List<GroundSignDraw>> byRoundsSent(LoadedLevel level) {
        SignFrameBuilder signs = new SignFrameBuilder(level);
        if (signs.courses.size() != signs.lanes.size()) {
            return List.of(List.of());
        }
        return switch (level.ground().sign()) {
            case NONE -> signs.always(List.of());
            case SEAM -> signs.seam();
            case STARS -> signs.always(signs.stars());
            case HUSKS -> signs.always(signs.husks());
            case SOOT -> signs.fromBossRound(signs.soot());
            case SAND -> signs.sand();
        };
    }

    /** {@code signs} with every count of rounds sent. */
    private List<List<GroundSignDraw>> always(List<GroundSignDraw> signs) {
        List<List<GroundSignDraw>> plans = new ArrayList<>();
        for (int sent = 0; sent <= this.level.waveCount(); sent++) {
            plans.add(signs);
        }
        return List.copyOf(plans);
    }

    /** {@code signs} from the count of rounds sent that sends the boss's round on, none before it or with no boss. */
    private List<List<GroundSignDraw>> fromBossRound(List<GroundSignDraw> signs) {
        OptionalInt round = this.bossRound();
        List<List<GroundSignDraw>> plans = new ArrayList<>();
        for (int sent = 0; sent <= this.level.waveCount(); sent++) {
            plans.add(round.isPresent() && sent > round.getAsInt() ? signs : List.of());
        }
        return List.copyOf(plans);
    }

    /** The seam along the boss's lane until its round has been sent. */
    private List<List<GroundSignDraw>> seam() {
        OptionalInt round = this.bossRound();
        List<GroundSignDraw> seam = round.isPresent() ? List.of(new GroundSignDraw.Seam(this.bossCourse(), this.cell)) : List.of();
        List<List<GroundSignDraw>> plans = new ArrayList<>();
        for (int sent = 0; sent <= this.level.waveCount(); sent++) {
            plans.add(round.isPresent() && sent <= round.getAsInt() ? seam : List.of());
        }
        return List.copyOf(plans);
    }

    /** The first round of {@code level} that sends the boss its sign is for. */
    static OptionalInt bossRound(LoadedLevel level) {
        return new SignFrameBuilder(level).bossRound();
    }

    private OptionalInt bossRound() {
        for (int round = 0; round < this.level.waveCount(); round++) {
            for (Wave wave : this.level.wavesAt(round)) {
                if (this.sendsTheBoss(wave)) {
                    return OptionalInt.of(round);
                }
            }
        }
        return OptionalInt.empty();
    }

    /** The course of the lane its boss walks in the boss's round, else the first lane. */
    private ArcLengthPath bossCourse() {
        OptionalInt round = this.bossRound();
        if (round.isPresent()) {
            for (Wave wave : this.level.wavesAt(round.getAsInt())) {
                if (this.sendsTheBoss(wave)) {
                    return this.courses.get(wave.getPathIndex());
                }
            }
        }
        return this.courses.getFirst();
    }

    private boolean sendsTheBoss(Wave wave) {
        for (EnemyDefinition definition : wave.enemySet()) {
            if (this.isTheBoss(definition)) {
                return true;
            }
        }
        return false;
    }

    private boolean isTheBoss(EnemyDefinition definition) {
        Optional<String> boss = this.level.ground().boss();
        return boss.isPresent() && boss.get().equals(definition.id());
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
                    if (!this.isNearAny(crossings, at)) {
                        crossings.add(at);
                    }
                }
            }
        }
        return crossings;
    }

    private boolean isNearAny(List<Vec2> seen, Vec2 at) {
        for (Vec2 one : seen) {
            if (distance(one, at) < SAME_PLACE_CELLS * this.cell) {
                return true;
            }
        }
        return false;
    }

    /** A scorched iron plate where every other lane cuts the boss's, soot fanned both ways along that lane. */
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
        for (int i = 0; i < order.size(); i++) {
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

    /**
     * The thread of sand at the crossing nearest the middle of the board, over a heap that grows round by round to its
     * full size, none where no lanes cross; and once its boss's round is sent an inlay at every place it may stand.
     */
    private List<List<GroundSignDraw>> sand() {
        Vec2 middle = new Vec2(this.level.board().maxX() / 2.0, this.level.board().maxY() / 2.0);
        Optional<Vec2> waist = Optional.empty();
        for (Vec2 at : this.crossings()) {
            if (waist.isEmpty() || distance(at, middle) < distance(waist.get(), middle)) {
                waist = Optional.of(at);
            }
        }
        if (waist.isEmpty()) {
            return this.always(List.of());
        }
        List<List<GroundSignDraw>> marks = this.fromBossRound(this.standMarks());
        int rounds = this.level.waveCount();
        List<List<GroundSignDraw>> plans = new ArrayList<>();
        for (int sent = 0; sent <= rounds; sent++) {
            float heap = rounds == 0 ? 0f : sent / (float) rounds;
            List<GroundSignDraw> signs = new ArrayList<>(marks.get(sent));
            signs.add(new GroundSignDraw.Sand((float) waist.get().x(), (float) waist.get().y(), HEAP_CELLS * this.cell, heap));
            plans.add(List.copyOf(signs));
        }
        return List.copyOf(plans);
    }

    /** An inlay at each place its boss may come to stand, by the rule of its fight. */
    private List<GroundSignDraw> standMarks() {
        List<GroundSignDraw> marks = new ArrayList<>();
        OptionalInt round = this.bossRound();
        if (round.isEmpty()) {
            return marks;
        }
        for (Wave wave : this.level.wavesAt(round.getAsInt())) {
            for (EnemyDefinition definition : wave.enemySet()) {
                if (this.isTheBoss(definition)) {
                    this.markStands(definition, marks);
                }
            }
        }
        return marks;
    }

    private void markStands(EnemyDefinition boss, List<GroundSignDraw> marks) {
        Optional<StandRule> stand = boss.fight().mechanic(StandRule.class);
        if (stand.isPresent()) {
            for (Point place : stand.get().places()) {
                Vec2 at = place.centre((int) this.cell);
                marks.add(new GroundSignDraw.StandMark((float) at.x(), (float) at.y(), STAND_MARK_CELLS * this.cell));
            }
        }
    }

    private static double distance(Vec2 a, Vec2 b) {
        return Math.hypot(a.x() - b.x(), a.y() - b.y());
    }
}
