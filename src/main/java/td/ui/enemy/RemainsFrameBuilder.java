package td.ui.enemy;

import td.enemy.DefinedEnemyMob;
import td.enemy.EnemyMob;
import td.enemy.EnemyMobVisitor;
import td.path.Breach;
import td.path.Lane;
import td.path.Vec2;
import td.ui.render.BossDraw;
import td.ui.render.EnemyLook;
import td.ui.render.PlacedDraw;
import td.world.LoadedLevel;
import td.world.PathRuntime;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Optional;

/**
 * Describes what bosses left on the board past the rounds they fell in, drawn by each one's {@link BossRemains} from what
 * the level keeps of one, a wall it brought down, once its body is gone.
 */
public final class RemainsFrameBuilder {

    /** Those that lie where they fell, which the level keeps as the wall they brought down. */
    private static final Map<EnemyLook, BossRemains> REMAINS = Map.of(EnemyLook.TALOS, TalosFrameBuilder.FALL);

    private RemainsFrameBuilder() {
    }

    /** What the boss of id {@code by} left where it fell, laid once its body is gone from the board. */
    public record LeftWhereItFell(String by, List<PlacedDraw> placed) {
    }

    /** What {@code level} keeps of its bosses: it doesn't change while it is the same level. */
    public static List<LeftWhereItFell> of(LoadedLevel level) {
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

    /**
     * What lies on the board of {@code remains} with {@code enemies} listed: none of a boss whose body is still listed among
     * them.
     */
    public static List<PlacedDraw> build(List<LeftWhereItFell> remains, EnemyMob[] enemies) {
        List<PlacedDraw> placed = new ArrayList<>();
        for (LeftWhereItFell left : remains) {
            if (!isListed(left.by(), enemies)) {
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
