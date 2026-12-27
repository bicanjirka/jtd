package td.ui.enemy;

import td.enemy.DefinedEnemyMob;
import td.enemy.EnemyDefinition;
import td.enemy.EnemyMob;
import td.enemy.EnemyMobVisitor;
import td.enemy.Rank;
import td.path.ArcLengthPath;
import td.path.Breach;
import td.path.Lane;
import td.path.PathPose;
import td.path.Vec2;
import td.ui.render.BossDraw;
import td.ui.render.EnemyLook;
import td.ui.render.PlacedDraw;
import td.wave.Wave;
import td.world.LoadedLevel;
import td.world.PathRuntime;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Optional;

/**
 * Describes what bosses left on the board past the rounds they fell in, drawn by each one's {@link BossRemains}: from what
 * the level keeps of one (a wall it brought down), or, for one whose remains lie where its lane ends, from the rounds
 * past, once its body is gone.
 */
public final class RemainsFrameBuilder {

    /** Those that lie where they fell, which the level keeps as the wall they brought down. */
    private static final Map<EnemyLook, BossRemains> REMAINS = Map.of(EnemyLook.TALOS, TalosFrameBuilder.FALL);
    /** Those that leave what they leave where their lane ends, once their round is past. */
    private static final Map<EnemyLook, BossRemains> AT_LANE_END = Map.of(EnemyLook.MONOLITH, MonolithFrameBuilder.STONES);

    private RemainsFrameBuilder() {
    }

    /** What a level's bosses left or will leave on it. */
    public record OnLevel(List<LeftWhereItFell> whereTheyFell, List<LeftAtLaneEnd> atLaneEnds) {
    }

    /** What the boss of id {@code by} left where it fell, laid once its body is gone from the board. */
    public record LeftWhereItFell(String by, List<PlacedDraw> placed) {
    }

    /**
     * What the boss of id {@code by} leaves where its lane ends, laid once {@code round}, its own, is past and its body is
     * gone from the board.
     */
    public record LeftAtLaneEnd(String by, int round, List<PlacedDraw> placed) {
    }

    /** What {@code level} keeps of its bosses and what its script has them leave: neither changes while it is the same level. */
    public static OnLevel of(LoadedLevel level) {
        return new OnLevel(whereTheyFell(level), atLaneEnds(level));
    }

    private static List<LeftWhereItFell> whereTheyFell(LoadedLevel level) {
        List<LeftWhereItFell> left = new ArrayList<>();
        float cell = level.board().scale();
        for (PathRuntime path : level.paths()) {
            Lane lane = path.lane();
            for (Breach breach : lane.breaches()) {
                Optional<BossRemains> remains = remainsOf(level, breach.by());
                if (remains.isPresent()) {
                    Vec2 at = new Vec2(breach.at().x() * cell, breach.at().y() * cell);
                    left.add(new LeftWhereItFell(breach.by(), placed(remains.get(),
                            new BossRemains.Left(at, breach.facingRadians(), Optional.of(lane.shortcuts().get(breach.wall()))), cell)));
                }
            }
        }
        return List.copyOf(left);
    }

    private static List<LeftAtLaneEnd> atLaneEnds(LoadedLevel level) {
        List<LeftAtLaneEnd> left = new ArrayList<>();
        float cell = level.board().scale();
        for (int round = 0; round < level.waveCount(); round++) {
            for (PathRuntime path : level.paths()) {
                left.addAll(atLaneEnd(path, round, cell));
            }
        }
        return List.copyOf(left);
    }

    /**
     * What lies on the board of {@code remains} with {@code enemies} listed and {@code past} rounds past: none of a boss
     * whose body is still listed among them.
     */
    public static List<PlacedDraw> build(OnLevel remains, EnemyMob[] enemies, int past) {
        List<PlacedDraw> placed = new ArrayList<>();
        for (LeftWhereItFell left : remains.whereTheyFell()) {
            if (!isListed(left.by(), enemies)) {
                placed.addAll(left.placed());
            }
        }
        for (LeftAtLaneEnd left : remains.atLaneEnds()) {
            if (left.round() < past && !isListed(left.by(), enemies)) {
                placed.addAll(left.placed());
            }
        }
        return placed;
    }

    private static List<PlacedDraw> placed(BossRemains remains, BossRemains.Left left, float cell) {
        List<PlacedDraw> placed = new ArrayList<>();
        // It lies on a lane, and as large as a body a cell in radius it still covers who walks by on its row.
        float row = PlacedDraw.rowOf((float) left.at().y(), cell);
        for (BossDraw draw : remains.remains(left, cell)) {
            placed.add(PlacedDraw.of(draw, row));
        }
        return List.copyOf(placed);
    }

    /** What the bosses of {@code round} sent down {@code path} leave where it ends. */
    private static List<LeftAtLaneEnd> atLaneEnd(PathRuntime path, int round, float cell) {
        Wave wave = path.waves().get(round);
        Optional<ArcLengthPath> course = path.lane().course();
        if (wave.highestRank() != Rank.BOSS || course.isEmpty()) {
            return List.of();
        }
        List<LeftAtLaneEnd> left = new ArrayList<>();
        for (EnemyDefinition definition : wave.enemySet()) {
            BossRemains remains = AT_LANE_END.get(EnemyFrameBuilder.lookFor(definition.archetype()));
            if (remains != null && wave.rankFor(definition) == Rank.BOSS) {
                PathPose end = course.get().poseAt(course.get().totalLength());
                left.add(new LeftAtLaneEnd(definition.id(), round,
                        placed(remains, new BossRemains.Left(end.position(), end.facingRadians(), Optional.empty()), cell)));
            }
        }
        return left;
    }

    private static Optional<BossRemains> remainsOf(LoadedLevel level, String id) {
        return level.catalog().contains(id)
                ? Optional.ofNullable(REMAINS.get(EnemyFrameBuilder.lookFor(level.catalog().get(id).archetype())))
                : Optional.empty();
    }

    private static boolean isListed(String id, EnemyMob[] enemies) {
        for (EnemyMob enemy : enemies) {
            DefinedEnemyMob mob = enemy.accept(EnemyMobVisitor.AS_DEFINED);
            if (mob.isDead() && mob.definition().id().equals(id)) {
                return true;
            }
        }
        return false;
    }
}
