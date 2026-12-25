package td.enemy;

import td.path.Vec2;
import td.util.ThreadConfined;

import java.util.Optional;
import java.util.concurrent.atomic.AtomicReference;
import java.util.function.Predicate;

/**
 * The enemy the player is inspecting. The EDT only posts a request ({@link #requestAt},
 * {@link #requestClear}); the game-loop thread applies it with the other requests ({@link #applyRequest}),
 * before a tick or a frame, so a live mob is only ever read by its owner.
 * <p>
 * A selection outlives the mob's death, leak or hatch, keeping its last snapshot with that fate
 * until the next request. A mob that leaves the roster still alive is dropped.
 * <p>
 * The enemy a click last picked is also the one the player points out to the towers. That outlasts the inspection, so
 * selecting a tower in a fight does not take it back: only a click on another enemy or on none does.
 */
@ThreadConfined(value = ThreadConfined.Owner.GAME_LOOP)
public final class EnemySelection {

    /** A click this close to a body's edge, relative to its radius, still picks it. */
    private static final float CLICK_RADIUS_FACTOR = 1.5f;
    private static final float MIN_CLICK_RADIUS = 12f;
    private static final Request NONE = new Request.None();

    private final AtomicReference<Request> pending = new AtomicReference<>(NONE);
    private Optional<EnemyMob> selected = Optional.empty();
    private Optional<EnemyMob> pointedOut = Optional.empty();

    /** From any thread: select the enemy nearest to this board pixel, or clear if none is near. */
    public void requestAt(int boardX, int boardY) {
        this.pending.set(new Request.At(boardX, boardY));
    }

    /** From any thread: drop the selection. */
    public void requestClear() {
        this.pending.set(new Request.Clear());
    }

    /** Applies any pending request, and lets go of whom the player points out once it is dead or gone. */
    public void applyRequest(EnemyRegistry enemies) {
        Request request = this.pending.getAndSet(NONE);
        EnemyMob[] roster = enemies.getEnemies();
        switch (request) {
            case Request.None ignored -> {
            }
            case Request.Clear ignored -> this.selected = Optional.empty();
            case Request.At at -> {
                this.selected = nearest(roster, at.x(), at.y());
                this.pointedOut = this.selected;
            }
        }
        this.pointedOut = this.pointedOut.filter(mob -> !mob.isDead() && contains(roster, mob));
    }

    /** Snapshots the selection. Empty when nothing is selected. */
    public Optional<EnemyInspection> inspect(EnemyRegistry enemies) {
        EnemyMob[] roster = enemies.getEnemies();
        this.selected = this.selected.filter(mob -> mob.fate() != EnemyInspection.Fate.ALIVE || contains(roster, mob));
        return this.selected.map(EnemyMob::inspect);
    }

    /** The selected mob while it is still alive, for the selection ring. */
    public Optional<EnemyMob> selectedAlive() {
        return this.selected.filter(mob -> !mob.isDead() && mob.fate() == EnemyInspection.Fate.ALIVE);
    }

    /** The enemy the player points out to the towers. */
    public Optional<EnemyMob> pointedOut() {
        return this.pointedOut;
    }

    /** The enemy in {@code roster} a click at {@code x}, {@code y} picks: the nearest whose body it is close to. */
    private static Optional<EnemyMob> nearest(EnemyMob[] roster, int x, int y) {
        Optional<EnemyMob> nearest = Optional.empty();
        double nearestDistance2 = Double.MAX_VALUE;
        for (EnemyMob mob : roster) {
            if (!stands(mob)) {
                continue;
            }
            double dx = mob.getX() - x;
            double dy = mob.getY() - y;
            double distance2 = dx * dx + dy * dy;
            float reach = Math.max(CLICK_RADIUS_FACTOR * mob.getBodyScale(), MIN_CLICK_RADIUS);
            if (distance2 <= reach * reach && distance2 < nearestDistance2) {
                nearest = Optional.of(mob);
                nearestDistance2 = distance2;
            }
        }
        return nearest;
    }

    /**
     * The enemy in {@code roster} among those {@code among} accepts whose body's edge is nearest {@code at}, within
     * {@code reach} of it; of those {@code at} is inside, the one whose middle is nearest.
     */
    public static Optional<EnemyMob> nearestWithin(EnemyMob[] roster, Vec2 at, double reach, Predicate<EnemyMob> among) {
        Optional<EnemyMob> nearest = Optional.empty();
        double leastEdge = reach;
        double leastMiddle = Double.MAX_VALUE;
        for (EnemyMob mob : roster) {
            double edge = edgeDistance(mob, at);
            double middle = Math.hypot(mob.getX() - at.x(), mob.getY() - at.y());
            boolean nearer = edge < leastEdge || edge == leastEdge && middle < leastMiddle;
            if (nearer && stands(mob) && among.test(mob)) {
                nearest = Optional.of(mob);
                leastEdge = edge;
                leastMiddle = middle;
            }
        }
        return nearest;
    }

    /** How far {@code at} is from the edge of {@code mob}'s body; 0 inside it. */
    public static double edgeDistance(EnemyMob mob, Vec2 at) {
        return Math.max(0, Math.hypot(mob.getX() - at.x(), mob.getY() - at.y()) - mob.getBodyScale());
    }

    /** Whether {@code mob} is alive and on the board. */
    private static boolean stands(EnemyMob mob) {
        return !mob.isDead() && !mob.isInactive() && !mob.accept(EnemyMobVisitor.AS_DEFINED).life().errand().isAway();
    }

    private static boolean contains(EnemyMob[] roster, EnemyMob mob) {
        for (EnemyMob enemy : roster) {
            if (enemy == mob) {
                return true;
            }
        }
        return false;
    }

    private sealed interface Request {

        record None() implements Request {
        }

        record Clear() implements Request {
        }

        record At(int x, int y) implements Request {
        }
    }
}
