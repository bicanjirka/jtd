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

/** Describes what bosses left on the board past the rounds they fell in: what the level keeps of them, drawn by each one's {@link BossRemains}. */
public final class RemainsFrameBuilder {

    private static final Map<EnemyLook, BossRemains> REMAINS = Map.of(EnemyLook.TALOS, TalosFrameBuilder.FALL);

    private RemainsFrameBuilder() {
    }

    /** What lies on {@code level} with {@code enemies} listed: none of a boss whose body is still listed among them. */
    public static List<PlacedDraw> build(LoadedLevel level, EnemyMob[] enemies) {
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
        return placed;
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
