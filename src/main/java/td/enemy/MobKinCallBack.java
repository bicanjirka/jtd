package td.enemy;

import td.enemy.MobMoments.Moment;
import td.path.Vec2;
import td.util.ThreadConfined;
import td.world.GameWorld;
import td.world.LoadedLevel;

import java.util.List;
import java.util.Optional;
import java.util.stream.IntStream;

/**
 * Where one mob's kin fell and rises again: it watches for the last of its kin to fall, once it has seen one alive, and
 * marks then the lanes' crossing nearest that fall as the place it calls it back to.
 */
@ThreadConfined(value = ThreadConfined.Owner.GAME_LOOP)
public final class MobKinCallBack implements MobMechanic {

    private final String kinId;

    /** The last of its kin it saw alive. */
    private Optional<DefinedEnemyMob> kin = Optional.empty();
    private Optional<Rising> rising = Optional.empty();
    private boolean called;

    MobKinCallBack(String kinId) {
        this.kinId = kinId;
    }

    /**
     * Where a fallen kin rises: {@code along} lane {@code lane}, at {@code at} on the board.
     *
     * @param lane  the lane the fallen walked, which the risen walks on from there
     * @param along how far along that lane, as it runs now
     * @param at    the place on the board
     */
    public record Rising(int lane, double along, Vec2 at) {
    }

    @Override
    public void follow(DefinedEnemyMob mob, GameWorld world, int gameTime) {
        if (this.called) {
            return;
        }
        if (world.enemies().anyAlive(this.kinId, mob)) {
            if (this.kin.filter(seen -> !seen.isDead()).isEmpty()) {
                this.kin = this.living(world, mob);
            }
            this.rising = Optional.empty();
            return;
        }
        if (this.rising.isEmpty() && this.kin.isPresent()) {
            this.rising = Optional.of(risingWhere(this.kin.get(), world.level()));
            mob.moments().record(Moment.KIN_FELL, gameTime);
        }
    }

    private Optional<DefinedEnemyMob> living(GameWorld world, DefinedEnemyMob mob) {
        for (EnemyMob other : world.enemies().getEnemies()) {
            DefinedEnemyMob body = other.accept(EnemyMobVisitor.AS_DEFINED);
            if (body != mob && !body.isDead() && body.definition().id().equals(this.kinId)) {
                return Optional.of(body);
            }
        }
        return Optional.empty();
    }

    /** At the crossing of {@code fallen}'s lane with any other of {@code level} nearest where it fell; where it fell if none. */
    private static Rising risingWhere(DefinedEnemyMob fallen, LoadedLevel level) {
        int lane = fallen.pathIndex();
        double fell = fallen.motion().distance();
        return level.laneAt(lane).course().map(course -> {
            List<Double> crossings = IntStream.range(0, level.pathCount()).filter(other -> other != lane)
                    .mapToObj(other -> level.laneAt(other).course().map(course::crossings).orElse(List.of()))
                    .flatMap(List::stream).toList();
            double along = nearest(crossings, fell);
            return new Rising(lane, along, course.poseAt(along).position());
        }).orElse(new Rising(lane, fell, new Vec2(fallen.getX(), fallen.getY())));
    }

    /** Of {@code crossings}, the one nearest {@code fell}; of two as near, the one behind; {@code fell} itself if none. */
    static double nearest(List<Double> crossings, double fell) {
        double best = fell;
        double bestOff = Double.POSITIVE_INFINITY;
        for (double crossing : crossings) {
            double off = Math.abs(crossing - fell);
            if (off < bestOff || off == bestOff && crossing < best) {
                best = crossing;
                bestOff = off;
            }
        }
        return best;
    }

    /** Calls one of {@code rebornId} back where its kin rises, called by {@code caster}: whether it did, which it does once. */
    boolean callBack(DefinedEnemyMob caster, String rebornId, GameWorld world, int gameTime) {
        if (this.called || this.rising.isEmpty()) {
            return false;
        }
        Rising where = this.rising.get();
        MobBirths.callBack(caster, rebornId, where.lane(), where.along(), world, gameTime);
        this.called = true;
        return true;
    }

    /** Where its fallen kin rises, from its fall until it is called back; empty while one lives or none has fallen. */
    public Optional<Rising> rising() {
        return this.called ? Optional.empty() : this.rising;
    }

    /** Whether it called its kin back. */
    public boolean hasCalled() {
        return this.called;
    }
}
