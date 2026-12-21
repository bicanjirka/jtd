package td.ui.board;

import td.enemy.DefinedEnemyMob;
import td.enemy.EnemyMob;
import td.enemy.EnemyMobVisitor;
import td.path.Path;
import td.path.Vec2;
import td.spell.TetherMark;
import td.tower.Tower;
import td.ui.render.PlacedDraw;
import td.ui.render.TetherDraw;

import java.util.ArrayList;
import java.util.List;

/**
 * Describes what a level's own spells hold: each Tether as a ring round what it holds and a thread to the start of the
 * lane nearest it, where the lanes pour out of the tear. Keeps nothing between frames.
 */
final class LevelSpellFrameBuilder {

    /** How far out of an enemy's body the ring round it stands, and the least it stands out at all. */
    private static final float ENEMY_RING_FACTOR = 1.4f;
    private static final float ENEMY_RING_MIN = 10f;
    /** A share of a cell: how far out of a tower's middle the ring round it stands. */
    private static final float TOWER_RING_SHARE = 0.5f;

    private LevelSpellFrameBuilder() {
    }

    /** The draws of {@code tethers} on a board of {@code paths}; none while nothing is held. */
    static List<PlacedDraw> build(List<TetherMark> tethers, List<Path> paths, int scale, double interpolationAlpha) {
        if (tethers.isEmpty()) {
            return List.of();
        }
        List<PlacedDraw> placed = new ArrayList<>(tethers.size());
        for (TetherMark tether : tethers) {
            float x;
            float y;
            float radius;
            if (tether.enemy().isPresent()) {
                EnemyMob enemy = tether.enemy().get();
                DefinedEnemyMob mob = enemy.accept(EnemyMobVisitor.AS_DEFINED);
                x = (float) (mob.appearance().prevX() + (enemy.getX() - mob.appearance().prevX()) * interpolationAlpha);
                y = (float) (mob.appearance().prevY() + (enemy.getY() - mob.appearance().prevY()) * interpolationAlpha);
                radius = Math.max(ENEMY_RING_FACTOR * enemy.getBodyScale(), ENEMY_RING_MIN);
            } else if (tether.tower().isPresent()) {
                Tower tower = tether.tower().get();
                x = tower.getX();
                y = tower.getY();
                radius = TOWER_RING_SHARE * scale;
            } else {
                continue;
            }
            Vec2 anchor = nearestStart(paths, x, y);
            placed.add(PlacedDraw.of(new TetherDraw(x, y, (float) anchor.x(), (float) anchor.y(), radius), y));
        }
        return placed;
    }

    /** Where the lane whose start lies nearest {@code x}, {@code y} starts. */
    private static Vec2 nearestStart(List<Path> paths, float x, float y) {
        Vec2 nearest = new Vec2(x, y);
        double best = Double.POSITIVE_INFINITY;
        for (Path path : paths) {
            if (path.points().isEmpty()) {
                continue;
            }
            Vec2 start = path.points().getFirst();
            double distance = Math.hypot(start.x() - x, start.y() - y);
            if (distance < best) {
                best = distance;
                nearest = start;
            }
        }
        return nearest;
    }
}
