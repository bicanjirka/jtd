package td.enemy;

import td.result.BossRow;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.concurrent.atomic.AtomicLong;
import java.util.stream.Stream;

/**
 * The current wave's live enemies and how many are still alive, which is how a cleared wave is
 * noticed. Mobs are added and replaced from an enemy's own {@code doTick}, and
 * {@link #getEnemies} returns a fresh copy.
 */
public class EnemyRoster implements EnemyRegistry {

    private final AtomicInteger count = new AtomicInteger();
    private final AtomicLong entries = new AtomicLong();
    private final AtomicLong births = new AtomicLong();
    private final AtomicLong leaks = new AtomicLong();
    private final AtomicLong intakes = new AtomicLong();
    private final Map<Long, CalledTally> called = new HashMap<>();
    private final List<WalkEndListener> walkEndListeners = new CopyOnWriteArrayList<>();
    private final TurnOfTimeMark turnOfTime = new TurnOfTimeMark();
    private final BossLog bossLog = new BossLog();
    private final LaneBlocks laneBlocks = new LaneBlocks();
    // Swapped whole in one write, so a reader never sees a half-filled roster.
    private volatile List<EnemyMob> enemies = new CopyOnWriteArrayList<>();

    @Override
    public EnemyMob[] getEnemies() {
        return this.enemies.toArray(new EnemyMob[0]);
    }

    /**
     * Replaces the list in one write. Not {@code clear()} then {@code addAll()}: between them a
     * reader sees an empty roster, which reads as a cleared wave.
     */
    public void setEnemies(EnemyMob[] enemies) {
        this.enemies = new CopyOnWriteArrayList<>(List.of(enemies));
        this.intakes.incrementAndGet();
        this.called.clear();
        this.turnOfTime.clear();
    }

    /**
     * The mob {@code by} turned time back on tick {@code gameTime}: nothing else is cast or born on that tick. Who comes
     * after it in the roster holds back; whoever ticked before it did so before time turned.
     */
    void timeTurned(long by, int gameTime) {
        this.turnOfTime.mark(by, gameTime);
    }

    /** Whether time was turned back on tick {@code gameTime}. */
    boolean isTimeTurning(int gameTime) {
        return this.turnOfTime.isOn(gameTime);
    }

    /** Whether time was turned back on tick {@code gameTime} by another than the mob {@code self}. */
    boolean holdsBack(long self, int gameTime) {
        return this.turnOfTime.holdsBack(self, gameTime);
    }

    /** Whether {@code mob} is listed, dead or not. */
    boolean lists(EnemyMob mob) {
        return this.enemies.contains(mob);
    }

    /** How many targetable mobs other than {@code around} stand within {@code radius} pixels of it; copies nothing. */
    public int liveNear(EnemyPosition around, double radius) {
        double radius2 = radius * radius;
        int near = 0;
        for (EnemyMob other : this.enemies) {
            if (other == around || !other.validTarget()) {
                continue;
            }
            double dx = other.getX() - around.getX();
            double dy = other.getY() - around.getY();
            if (dx * dx + dy * dy <= radius2) {
                near++;
            }
        }
        return near;
    }

    /** How many targetable mobs other than {@code around} are on the board, wherever they stand; copies nothing. */
    public int liveBesides(EnemyPosition around) {
        int live = 0;
        for (EnemyMob other : this.enemies) {
            if (other != around && other.validTarget()) {
                live++;
            }
        }
        return live;
    }

    /** Every body of {@code fight} still listed, dead ones too, in the order they came. */
    List<DefinedEnemyMob> bodiesOf(MobFight fight) {
        List<DefinedEnemyMob> bodies = new ArrayList<>();
        for (EnemyMob mob : this.enemies) {
            DefinedEnemyMob body = mob.accept(EnemyMobVisitor.AS_DEFINED);
            if (body.life().fight().id() == fight.id()) {
                bodies.add(body);
            }
        }
        return bodies;
    }

    /** How the level's Boss fights ended. */
    public BossLog bossLog() {
        return this.bossLog;
    }

    /** The stones standing on the lanes, which no enemy walks into. */
    public LaneBlocks laneBlocks() {
        return this.laneBlocks;
    }

    /**
     * How the level's Boss fights went as of {@code gameTime}: those that ended, then each one a live body still fights, in
     * the order the bodies came. Game loop only.
     */
    public List<BossRow> bossRows(int gameTime) {
        Map<Long, MobFight> fights = new LinkedHashMap<>();
        for (EnemyMob mob : this.enemies) {
            MobFight fight = mob.accept(EnemyMobVisitor.AS_DEFINED).life().fight();
            if (fight.isABoss() && !mob.isDead() && !mob.isInactive()) {
                fights.putIfAbsent(fight.id(), fight);
            }
        }
        return Stream.concat(this.bossLog.rows().stream(),
                fights.values().stream().map(fight -> fight.standingAt(gameTime)).flatMap(Optional::stream)).toList();
    }

    /** Every body the mob {@code caller} called that is still listed, dead ones too, in the order they came. */
    List<DefinedEnemyMob> bodiesCalledBy(long caller) {
        List<DefinedEnemyMob> bodies = new ArrayList<>();
        for (EnemyMob mob : this.enemies) {
            DefinedEnemyMob body = mob.accept(EnemyMobVisitor.AS_DEFINED);
            if (body.caller().isPresent() && body.caller().getAsLong() == caller) {
                bodies.add(body);
            }
        }
        return bodies;
    }

    /** Every enemy alive and on the board. */
    List<DefinedEnemyMob> allOnBoard() {
        return this.enemies.stream().map(mob -> mob.accept(EnemyMobVisitor.AS_DEFINED)).filter(DefinedEnemyMob::validTarget).toList();
    }

    /** What became of the bodies the mob {@code caller} called. */
    CalledTally calledBy(long caller) {
        return this.called.getOrDefault(caller, CalledTally.none());
    }

    /** {@code body}, which another mob brought, joins the wave; what becomes of one that was called is tallied. */
    void addBorn(DefinedEnemyMob body) {
        this.add(body);
        body.caller().ifPresent(caller -> this.called.put(caller, this.calledBy(caller).withOneMore()));
    }

    /** A body the mob {@code caller} called came to its end. */
    void calledEnded(long caller, EnemyInspection.Fate how) {
        this.called.computeIfPresent(caller, (_, tally) -> tally.withOneEnded(how));
    }

    /** The mob that called {@code called}, dead or not; empty once it is listed no more, and for one nobody called. */
    Optional<DefinedEnemyMob> callerOf(DefinedEnemyMob called) {
        if (called.caller().isPresent()) {
            for (EnemyMob mob : this.enemies) {
                DefinedEnemyMob other = mob.accept(EnemyMobVisitor.AS_DEFINED);
                if (other.id() == called.caller().getAsLong()) {
                    return Optional.of(other);
                }
            }
        }
        return Optional.empty();
    }

    /** Whether a mob of {@code definitionId} other than {@code except} is not dead yet, waiting to enter included. */
    public boolean anyAlive(String definitionId, EnemyMob except) {
        for (EnemyMob other : this.enemies) {
            if (other != except && !other.isDead()
                    && other.accept(mob -> mob.definition().id().equals(definitionId))) {
                return true;
            }
        }
        return false;
    }

    public void setCount(int count) {
        this.count.set(count);
    }

    /** Mobs still alive. Unlike {@link #getEnemies}' length, excludes dead mobs still fading. */
    public int aliveCount() {
        return this.count.get();
    }

    /**
     * The mob stays listed for its death fade. Its walk is over, killed or leaked, as its fate says; every
     * {@link WalkEndListener} hears of it.
     */
    public void reportEnded(EnemyWalk walk) {
        if (walk.fate() == EnemyInspection.Fate.LEAKED && walk.livesOnLeak() > 0) {
            this.leaks.incrementAndGet();
        }
        this.count.decrementAndGet();
        for (WalkEndListener listener : this.walkEndListeners) {
            listener.walkEnded(walk);
        }
    }

    /**
     * Mobs that have reached the end of their path so far, in every wave: compare two readings. One that takes no life there
     * has another price, and spoils no round.
     */
    public long leaks() {
        return this.leaks.get();
    }

    public void addWalkEndListener(WalkEndListener listener) {
        this.walkEndListeners.add(listener);
    }

    /** A mob going live takes the next place in the entry order. */
    public long recordEntry() {
        return this.entries.incrementAndGet();
    }

    /** A mob being built takes the next id, which no other mob built against this roster shares. */
    public long recordBirth() {
        return this.births.incrementAndGet();
    }

    /** How many mobs have gone live so far: a mob whose ordinal is higher entered after this call. */
    public long entries() {
        return this.entries.get();
    }

    /**
     * How many times it has taken a mob in, been replaced whole or emptied: who it lists is as a reading found them
     * while this stays the same, but for mobs taken off since, which a reader checks for itself.
     */
    long intakes() {
        return this.intakes.get();
    }

    public void clear() {
        this.turnOfTime.clear();
        this.count.set(0);
        this.enemies.forEach(mob -> mob.accept(EnemyMobVisitor.AS_DEFINED).life().takenOff());
        this.enemies.clear();
        this.intakes.incrementAndGet();
        this.called.clear();
        this.laneBlocks.clear();
    }

    /** Takes one mob off the board and pays nothing; a live one stops counting toward the wave. */
    public void remove(EnemyMob mob) {
        if (this.enemies.remove(mob) && !mob.isDead()) {
            this.count.decrementAndGet();
            DefinedEnemyMob off = mob.accept(EnemyMobVisitor.AS_DEFINED);
            off.life().takenOff();
            off.caller().ifPresent(caller -> this.calledEnded(caller, mob.fate()));
        }
    }

    public void add(EnemyMob mob) {
        this.enemies.add(mob);
        this.intakes.incrementAndGet();
        this.count.incrementAndGet();
    }

    /**
     * Swaps {@code outgoing} for {@code incoming}. The count is unchanged and no listener hears of it: a hatch is not a
     * kill, so it pays no bounty, does not shorten the wave and is no end of a body another mob called.
     */
    public void replace(EnemyMob outgoing, EnemyMob incoming) {
        this.enemies.remove(outgoing);
        this.enemies.add(incoming);
        this.intakes.incrementAndGet();
    }
}
