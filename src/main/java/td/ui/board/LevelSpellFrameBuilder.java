package td.ui.board;

import td.enemy.DefinedEnemyMob;
import td.enemy.EnemyMob;
import td.enemy.EnemyMobVisitor;
import td.path.Path;
import td.path.Vec2;
import td.spell.BreachMark;
import td.spell.TetherMark;
import td.tower.Tower;
import td.ui.render.BreachDraw;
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
    /** How many ticks a breach takes to open wide, and to close once its enemies are back. */
    private static final float OPENING_TICKS = 6f;
    private static final float CLOSING_TICKS = 10f;
    /** The share of the time away the taken take to fall to the breach's middle. */
    private static final float FALL_SHARE = 0.4f;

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

    /** The draws of {@code breaches} on tick {@code gameTime}; none while none is open. */
    static List<PlacedDraw> breaches(List<BreachMark> breaches, int gameTime, double interpolationAlpha) {
        if (breaches.isEmpty()) {
            return List.of();
        }
        List<PlacedDraw> placed = new ArrayList<>(breaches.size());
        for (BreachMark breach : breaches) {
            float since = (float) (gameTime - breach.from() + interpolationAlpha);
            float away = breach.until() - breach.from();
            float open = Math.clamp(Math.min(since / OPENING_TICKS, (breach.until() + CLOSING_TICKS - since
                    - breach.from()) / CLOSING_TICKS), 0f, 1f);
            float fall = Math.clamp(since / (FALL_SHARE * away), 0f, 1f);
            List<Float> from = new ArrayList<>(2 * breach.taken().size());
            for (Vec2 stood : breach.taken()) {
                from.add((float) stood.x());
                from.add((float) stood.y());
            }
            placed.add(PlacedDraw.of(new BreachDraw((float) breach.at().x(), (float) breach.at().y(), breach.radius(),
                    open, fall, from), (float) breach.at().y()));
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
