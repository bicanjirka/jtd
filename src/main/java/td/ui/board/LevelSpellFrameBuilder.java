package td.ui.board;

import td.board.BoardGeometry;
import td.enemy.DefinedEnemyMob;
import td.enemy.EnemyMob;
import td.enemy.EnemyMobVisitor;
import td.path.Path;
import td.path.Vec2;
import td.spell.BreachMark;
import td.spell.TetherMark;
import td.tower.Tower;
import td.ui.enemy.EnemyFrameBuilder;
import td.ui.paint.Easing;
import td.ui.paint.MomentLength;
import td.ui.render.BreachDraw;
import td.ui.render.EnemyBodyDraw;
import td.ui.render.PlacedDraw;
import td.ui.render.TetherCordDraw;
import td.util.TickRate;

import java.util.ArrayList;
import java.util.List;

/**
 * Describes what a level's own spells hold: each Tether as a cord from the tear the lanes pour out of to a loop round
 * what it holds, and each breach as the floor shattering, the taken dragged down its middle, the crust growing back, and
 * each coming up again where it walks in. Keeps nothing between frames.
 */
final class LevelSpellFrameBuilder {

    /** How far out of an enemy's body the loop round its feet lies, and the least it lies out at all. */
    private static final float ENEMY_LOOP_FACTOR = 1.25f;
    private static final float ENEMY_LOOP_MIN = 9f;
    /** A share of a cell: how far out of a tower's middle the loop round its footing lies. */
    private static final float TOWER_LOOP_SHARE = 0.56f;
    /** How long the cord takes to run out as it is cast, and to let go at the end of its time. */
    private static final int RUN_TICKS = MomentLength.QUICK.ticks();
    private static final int RELEASE_TICKS = MomentLength.SHORT.ticks();
    /** How long a breach takes to shatter the floor, and to drag what it took down its middle. */
    private static final float CRACK_TICKS = MomentLength.FLICKER.ticks();
    private static final float FALL_TICKS = MomentLength.LONG.ticks();
    /** When the crust starts to grow back, ahead of whoever walks up to the hole next, how long it takes, and to fade. */
    private static final float GROW_FROM_TICKS = MomentLength.QUICK.ticks();
    private static final float GROW_TICKS = MomentLength.SLOW.ticks();
    private static final float FADE_TICKS = MomentLength.BEAT.ticks();
    /** How long the taken take to climb out where they come back. */
    private static final float RISE_TICKS = MomentLength.SHORT.ticks();
    /** How long before they climb out the floor there opens, and how long after it takes to close. */
    private static final float MOUTH_LEAD_TICKS = MomentLength.FLICKER.ticks();
    private static final float MOUTH_CLOSE_TICKS = MomentLength.BEAT.ticks();
    /** As far as they rise while still away. */
    private static final float ALL_BUT_RISEN = 0.999f;

    private LevelSpellFrameBuilder() {
    }

    /** The draws of {@code tethers} on {@code board} with {@code paths}, on tick {@code gameTime}; none while nothing is held. */
    static List<PlacedDraw> build(List<TetherMark> tethers, List<Path> paths, BoardGeometry board, int gameTime,
                                  double interpolationAlpha) {
        if (tethers.isEmpty()) {
            return List.of();
        }
        List<PlacedDraw> placed = new ArrayList<>(tethers.size());
        for (TetherMark tether : tethers) {
            float x;
            float y;
            float loop;
            if (tether.enemy().isPresent()) {
                EnemyMob enemy = tether.enemy().get();
                DefinedEnemyMob mob = enemy.accept(EnemyMobVisitor.AS_DEFINED);
                x = (float) (mob.appearance().prevX() + (enemy.getX() - mob.appearance().prevX()) * interpolationAlpha);
                y = (float) (mob.appearance().prevY() + (enemy.getY() - mob.appearance().prevY()) * interpolationAlpha);
                loop = Math.max(ENEMY_LOOP_FACTOR * enemy.getBodyScale(), ENEMY_LOOP_MIN);
            } else if (tether.tower().isPresent()) {
                Tower tower = tether.tower().get();
                x = tower.getX();
                y = tower.getY();
                loop = TOWER_LOOP_SHARE * board.scale();
            } else {
                continue;
            }
            float since = (float) (gameTime - tether.from() + interpolationAlpha);
            float length = tether.until() - tether.from();
            float run = Math.clamp(since / RUN_TICKS, 0f, 1f);
            float left = Math.clamp(1f - since / length, 0f, 1f);
            float release = Math.clamp((since - length + RELEASE_TICKS) / RELEASE_TICKS, 0f, 1f);
            Vec2 anchor = nearestStart(paths, board, x, y);
            placed.add(PlacedDraw.of(new TetherCordDraw(x, y, (float) anchor.x(), (float) anchor.y(), loop,
                    tether.tower().isPresent(), run, left, release, since / TickRate.TICKS_PER_SECOND, board.scale()), y));
        }
        return placed;
    }

    /** The draws of {@code breaches} on {@code board}, on tick {@code gameTime}; none while none is open. */
    static List<PlacedDraw> breaches(List<BreachMark> breaches, BoardGeometry board, int gameTime, double interpolationAlpha) {
        if (breaches.isEmpty()) {
            return List.of();
        }
        List<PlacedDraw> placed = new ArrayList<>(breaches.size());
        for (BreachMark breach : breaches) {
            float since = (float) (gameTime - breach.from() + interpolationAlpha);
            float away = breach.until() - breach.from();
            float crack = Math.clamp(since / CRACK_TICKS, 0f, 1f);
            float fall = Math.clamp(since / FALL_TICKS, 0f, 1f);
            float grow = Math.clamp((since - GROW_FROM_TICKS) / GROW_TICKS, 0f, 1f);
            float fade = Math.clamp((since - away) / FADE_TICKS, 0f, 1f);
            // Risen in full only once they are back among the walkers, never a frame early or late.
            float rise = anyAway(breach) ? Math.clamp((since - away + RISE_TICKS) / RISE_TICKS, 0f, ALL_BUT_RISEN) : 1f;
            // The floor opens where they come back a moment before they climb out, and closes after them.
            float opening = Math.clamp((since - away + RISE_TICKS + MOUTH_LEAD_TICKS) / MOUTH_LEAD_TICKS, 0f, 1f);
            float closing = Math.clamp((since - away) / MOUTH_CLOSE_TICKS, 0f, 1f);
            float mouth = (float) (Easing.out(opening) * (1 - Easing.inOut(closing)));
            List<EnemyBodyDraw> falling = new ArrayList<>(fall < 1 ? breach.taken().size() : 0);
            List<EnemyBodyDraw> rising = new ArrayList<>(mouth > 0 ? breach.taken().size() : 0);
            for (BreachMark.Taken taken : breach.taken()) {
                if (fall >= 1 && mouth <= 0) {
                    break;
                }
                EnemyBodyDraw body = EnemyFrameBuilder.bodyOf(taken.enemy(), interpolationAlpha);
                if (fall < 1) {
                    falling.add(at(body, taken.stood().x(), taken.stood().y(), body.headingRadians()));
                }
                // One whose lane starts off the board walks in as any arrival does.
                Vec2 back = taken.back().position();
                if (mouth > 0 && board.containsPoint(back.x(), back.y())) {
                    rising.add(at(body, back.x(), back.y(), taken.back().facingRadians()));
                }
            }
            int seed = breach.from() * 31 + (int) breach.at().x() * 7 + (int) breach.at().y();
            placed.add(PlacedDraw.of(new BreachDraw((float) breach.at().x(), (float) breach.at().y(), breach.radius(),
                    seed, crack, fall, grow, fade, mouth, rise, falling, rising, board.scale()), (float) breach.at().y()));
        }
        return placed;
    }

    private static boolean anyAway(BreachMark breach) {
        for (BreachMark.Taken taken : breach.taken()) {
            if (taken.enemy().accept(EnemyMobVisitor.AS_DEFINED).appearance().errand().isAway()) {
                return true;
            }
        }
        return false;
    }

    /** {@code body} standing at {@code x}, {@code y}, facing {@code heading}. */
    private static EnemyBodyDraw at(EnemyBodyDraw body, double x, double y, double heading) {
        return new EnemyBodyDraw(body.look(), (float) x, (float) y, heading, body.scale(), body.cloakProgress(), body.rank(),
                body.walked(), body.cast(), body.body());
    }

    /** Where the lane whose start on the board lies nearest {@code x}, {@code y} starts: the tear the lanes pour out of. */
    private static Vec2 nearestStart(List<Path> paths, BoardGeometry board, float x, float y) {
        Vec2 nearest = new Vec2(x, y);
        double best = Double.POSITIVE_INFINITY;
        boolean onBoard = false;
        for (Path path : paths) {
            if (path.points().isEmpty()) {
                continue;
            }
            Vec2 start = path.points().getFirst();
            boolean inside = board.containsPoint(start.x(), start.y());
            double distance = Math.hypot(start.x() - x, start.y() - y);
            if (inside && !onBoard || inside == onBoard && distance < best) {
                best = distance;
                nearest = start;
                onBoard = inside;
            }
        }
        return nearest;
    }
}
