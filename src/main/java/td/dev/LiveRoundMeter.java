package td.dev;

import td.enemy.DefinedEnemyMob;
import td.enemy.EnemyInspection.Fate;
import td.enemy.EnemyMob;
import td.enemy.EnemyMobVisitor;
import td.enemy.EnemyWalk;
import td.enemy.WalkEndListener;
import td.util.ThreadConfined;
import td.wave.WaveClock;
import td.world.GameWorld;

import java.util.function.IntSupplier;
import java.util.stream.IntStream;

/**
 * Measures the round that is out: what it lost, what its kills paid and how close its enemies came. Register it both with
 * the world's playtest hooks and as a listener of the enemies' walks. Off, it measures nothing; a round already out as it
 * is turned on is passed over, since its beginning was missed.
 * <p>
 * It learns that a round is over on the frame after its last tick, or on the tick after if that comes first, for the game
 * settles a round at the very end of a tick.
 */
@ThreadConfined(value = ThreadConfined.Owner.GAME_LOOP)
public final class LiveRoundMeter implements WalkEndListener {

    private final GameWorld world;
    private final IntSupplier round;
    /** Set by the EDT, the count of waves first, so that whoever sees it on sees that too. */
    private volatile boolean on;
    private volatile long missed;
    private volatile LiveRound live = LiveRound.none();
    private volatile LiveRound finished = LiveRound.none();
    private volatile Standing standing = new Standing(LiveRound.none(), 0);

    private long sent;
    private int number;
    private int kills;
    private int leaks;
    private int paid;
    private float[] closest = new float[0];
    private boolean over = true;

    /**
     * The round out between two ticks, when what fell and what lives add up: a tower kills after a tick has told how the
     * round goes.
     *
     * @param left its enemies still alive, those yet to walk in and those the fight brought too
     */
    public record Standing(LiveRound round, int left) {
    }

    /** @param round the number of the round out, from 1 */
    public LiveRoundMeter(GameWorld world, IntSupplier round) {
        this.world = world;
        this.round = round;
    }

    /** Any one thread. */
    public void setOn(boolean on) {
        if (on && !this.on) {
            this.missed = this.world.waves().started();
        }
        this.on = on;
    }

    /** The round out as of the last enemy that fell, tick or frame, or the last one measured; {@link LiveRound#none()} before any. Any thread. */
    public LiveRound live() {
        return this.live;
    }

    /** The round out as of the last frame, its enemies counted at the same moment. Any thread. */
    public Standing standing() {
        return this.standing;
    }

    /**
     * The last round measured to its end. The next round may be sent on the very tick that would have shown this one over,
     * so {@link #live} may never say so. Any thread.
     */
    public LiveRound finished() {
        return this.finished;
    }

    @Override
    public void walkEnded(EnemyWalk walk) {
        WaveClock clock = this.world.waves().clock();
        if (!this.on || !clock.out() || this.world.economy().isClosed()) {
            return;
        }
        this.follow(clock);
        if (!this.isMeasuring()) {
            return;
        }
        if (walk.fate() == Fate.LEAKED) {
            // One that takes no life is no leak to the round's bonus either.
            this.leaks += walk.livesOnLeak() > 0 ? 1 : 0;
        } else {
            this.kills++;
            this.paid += walk.credits();
        }
        // The kill has paid by now, and the money is looked at between two ticks as much as within one.
        this.live = this.measured();
    }

    /** A playtest hook: after the enemies moved, before the towers act. */
    public void doTick(int time) {
        if (!this.on) {
            return;
        }
        WaveClock clock = this.world.waves().clock();
        this.follow(clock);
        if (!this.isMeasuring()) {
            return;
        }
        if (this.isRoundOver(clock)) {
            this.finish();
            return;
        }
        for (EnemyMob enemy : this.world.enemies().getEnemies()) {
            DefinedEnemyMob mob = enemy.accept(EnemyMobVisitor.AS_DEFINED);
            float reached = mob.fate() == Fate.LEAKED ? 1f : mob.pathShare();
            this.closest[mob.pathIndex()] = Math.max(this.closest[mob.pathIndex()], reached);
        }
        this.live = this.measured();
    }

    /**
     * Once a frame, on the game loop or while it is stopped: tells how the round stands after the towers' turn, and that it is
     * over where no tick comes to tell it, as in a lost game, which pauses itself.
     */
    public void doFrame() {
        if (!this.on || !this.isMeasuring()) {
            return;
        }
        if (this.isRoundOver(this.world.waves().clock())) {
            this.finish();
        } else {
            this.live = this.measured();
        }
        this.standing = new Standing(this.live, this.world.enemies().aliveCount());
    }

    /** Whether nothing more of the round measured counts, given that no other is out. */
    private boolean isRoundOver(WaveClock clock) {
        return !clock.out() || this.world.economy().isClosed();
    }

    /** Turns to the round out if it is another than the one measured so far, which then is over. */
    private void follow(WaveClock clock) {
        if (!clock.out() || clock.started() == this.sent) {
            return;
        }
        if (this.isMeasuring()) {
            this.finish();
        }
        this.sent = clock.started();
        this.over = false;
        this.number = this.round.getAsInt();
        this.kills = 0;
        this.leaks = 0;
        this.paid = 0;
        this.closest = new float[this.world.level().pathCount()];
    }

    /** Whether the round {@link #sent} was seen from its beginning and is not known to be over. */
    private boolean isMeasuring() {
        return !this.over && this.sent > this.missed;
    }

    private void finish() {
        this.over = true;
        this.finished = this.measured();
        this.live = this.finished;
    }

    private LiveRound measured() {
        return new LiveRound(this.sent, this.number, this.kills, this.leaks, this.paid,
                IntStream.range(0, this.closest.length).mapToObj(lane -> this.closest[lane]).toList(), this.over);
    }
}
