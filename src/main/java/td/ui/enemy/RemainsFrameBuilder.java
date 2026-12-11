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
 * sent alone.
 */
public final class RemainsFrameBuilder {

    /** Those that lie where they fell, which the level keeps as the wall they brought down. */
    private static final Map<EnemyLook, BossRemains> REMAINS = Map.of(EnemyLook.TALOS, TalosFrameBuilder.FALL);
    /** Those that leave what they leave where their lane ends, once the round after theirs is sent. */
    private static final Map<EnemyLook, BossRemains> AT_LANE_END = Map.of(EnemyLook.MONOLITH, MonolithFrameBuilder.STONES);

    private RemainsFrameBuilder() {
    }

    /** What a boss leaves where its lane ends, laid once the round after {@code round}, its own, is sent. */
    public record LeftAtLaneEnd(int round, List<PlacedDraw> placed) {
    }

    /** What {@code level}'s bosses leave where their lanes end, round by round: it follows from its script alone, so it is worked out once a level. */
    public static List<LeftAtLaneEnd> atLaneEnds(LoadedLevel level) {
        List<LeftAtLaneEnd> left = new ArrayList<>();
        float cell = level.board().scale();
        for (int round = 0; round < level.waveCount(); round++) {
            for (PathRuntime path : level.paths()) {
                List<PlacedDraw> placed = atLaneEnd(path, path.waves().get(round), cell);
                if (!placed.isEmpty()) {
                    left.add(new LeftAtLaneEnd(round, placed));
                }
            }
        }
        return List.copyOf(left);
    }

    /**
     * What lies on {@code level} with {@code enemies} listed and {@code sent} rounds sent, of what its bosses left where
     * they fell and {@code atLaneEnds}: none of a boss whose body is still listed among them.
     */
    public static List<PlacedDraw> build(LoadedLevel level, EnemyMob[] enemies, int sent, List<LeftAtLaneEnd> atLaneEnds) {
        List<PlacedDraw> placed = List.of();
        float cell = level.board().scale();
        for (PathRuntime path : level.paths()) {
            Lane lane = path.lane();
            for (Breach breach : lane.breaches()) {
                Optional<BossRemains> remains = remainsOf(level, breach.by());
                if (remains.isPresent() && !isListed(breach.by(), enemies)) {
                    Vec2 at = new Vec2(breach.at().x() * cell, breach.at().y() * cell);
                    BossRemains.Left left = new BossRemains.Left(at, breach.facingRadians(), Optional.of(lane.shortcuts().get(breach.wall())));
                    placed = placed.isEmpty() ? new ArrayList<>() : placed;
                    for (BossDraw draw : remains.get().remains(left, cell)) {
                        placed.add(PlacedDraw.of(draw, (float) at.y()));
                    }
                }
            }
        }
        for (LeftAtLaneEnd left : atLaneEnds) {
            if (left.round() + 1 < sent) {
                placed = placed.isEmpty() ? new ArrayList<>() : placed;
                placed.addAll(left.placed());
            }
        }
        return placed;
    }

    /** What the boss {@code wave} sends down {@code path} leaves where it ends, if it leaves any there. */
    private static List<PlacedDraw> atLaneEnd(PathRuntime path, Wave wave, float cell) {
        Optional<ArcLengthPath> course = path.lane().course();
        if (wave.highestRank() != Rank.BOSS || course.isEmpty()) {
            return List.of();
        }
        List<PlacedDraw> placed = new ArrayList<>();
        for (EnemyDefinition definition : wave.enemySet()) {
            BossRemains remains = AT_LANE_END.get(EnemyFrameBuilder.lookFor(definition.archetype()));
            if (remains != null && wave.rankFor(definition) == Rank.BOSS) {
                PathPose end = course.get().poseAt(course.get().totalLength());
                for (BossDraw draw : remains.remains(new BossRemains.Left(end.position(), end.facingRadians(), Optional.empty()), cell)) {
                    placed.add(PlacedDraw.of(draw, (float) end.position().y()));
                }
            }
        }
        return List.copyOf(placed);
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
