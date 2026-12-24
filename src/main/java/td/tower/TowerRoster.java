package td.tower;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import td.board.BoardGeometry;
import td.damage.AttackOrigin;
import td.economy.EconomyDelta;
import td.economy.EconomyLedger;
import td.world.GameHost;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.concurrent.atomic.AtomicReference;
import java.util.function.Consumer;
import java.util.function.Supplier;

/**
 * Towers on the board and their buy/sell lifecycle. The board geometry is supplied, since a tower
 * can be sold after a new level loaded.
 */
public class TowerRoster {

    private static final Logger LOG = LoggerFactory.getLogger(TowerRoster.class);

    private final GameHost host;
    private final EconomyLedger economy;
    private final Supplier<BoardGeometry> board;
    /**
     * Replaced whole on every build and sale, so the game loop reads one list each tick without copying it, and whoever
     * adds up what the towers did meets each once, on the board or sold. Written under this roster's lock, since a build
     * and a sale each read it and replace it, and they need not come from one thread; readers take it without the lock.
     */
    private volatile BuiltTowers built = BuiltTowers.none();
    /**
     * Towers sold while their moment lasts, replaced whole: a sale appends one, on whichever thread sells, and the render
     * pulse stamps and forgets, so both swap it by compare-and-set and neither loses the other's change.
     */
    private final AtomicReference<List<Departure>> departed = new AtomicReference<>(List.of());
    /**
     * Ticks since the last render pulse. Only the thread that ticks writes it, the render pulse running there too; volatile
     * for a roster ticked from one thread after another.
     */
    private volatile int ticksUnrendered;

    public TowerRoster(GameHost host, EconomyLedger economy, Supplier<BoardGeometry> board) {
        this.host = host;
        this.economy = economy;
        this.board = board;
    }

    /** What pays these towers their XP for every walk that ends, to hand to the enemies. */
    public ExperienceAwarder experienceAwarder() {
        return new ExperienceAwarder(this);
    }

    /** A snapshot; later additions and removals don't show in it. */
    public List<Tower> all() {
        return this.built.standing();
    }

    /** The towers on the board and those sold off it, as one snapshot. */
    public BuiltTowers built() {
        return this.built;
    }

    /** Takes up what a saved game's sold towers did, on a board none was sold from yet. */
    public synchronized void restoreSold(TowerTotals sold) {
        this.built = this.built.withSoldBefore(sold);
    }

    /** The towers sold whose moment is not yet forgotten, oldest first, as one snapshot. */
    public List<Departure> departed() {
        return this.departed.get();
    }

    /**
     * The render pulse at {@code animationSeconds} on the wall clock: stamps the towers sold since the last one, and
     * forgets those sold too long ago. Changes nothing, and builds nothing, while no departure needs it.
     */
    public void noteDepartures(double animationSeconds) {
        this.ticksUnrendered = 0;
        List<Departure> before = this.departed.get();
        List<Departure> after = stamped(before, animationSeconds);
        while (after != before && !this.departed.compareAndSet(before, after)) {
            before = this.departed.get();
            after = stamped(before, animationSeconds);
        }
    }

    /**
     * A tick of the game. Once a moment's ticks passed with no render pulse, nothing draws the towers sold, as in a
     * headless run, so none is kept.
     */
    public void noteTick() {
        if (this.ticksUnrendered < MomentMemory.TICKS) {
            this.ticksUnrendered++;
            return;
        }
        List<Departure> before = this.departed.get();
        if (!before.isEmpty()) {
            this.departed.compareAndSet(before, List.of());
        }
    }

    private static List<Departure> stamped(List<Departure> list, double animationSeconds) {
        boolean changes = false;
        for (Departure departure : list) {
            changes |= departure.atSeconds().isEmpty()
                    || MomentMemory.forgetsOnWallClock(departure.atSeconds().getAsDouble(), animationSeconds);
        }
        if (!changes) {
            return list;
        }
        return list.stream().map(departure -> departure.stampedAt(animationSeconds))
                .filter(departure -> !MomentMemory.forgetsOnWallClock(departure.atSeconds().getAsDouble(),
                        animationSeconds))
                .toList();
    }

    private static List<Departure> plus(List<Departure> list, Departure departure) {
        List<Departure> grown = new ArrayList<>(list);
        grown.add(departure);
        return List.copyOf(grown);
    }

    /** The tower whose hits and effects come from {@code origin}, as its name and cell: {@code Sniper@7,4}. */
    public Optional<String> attackerName(AttackOrigin origin) {
        BoardGeometry geometry = this.board.get();
        return this.all().stream().filter(t -> t.origin() == origin).findFirst()
                .map(t -> t.displayName() + "@" + geometry.cellX(t.getX()) + "," + geometry.cellY(t.getY()));
    }

    /** What the next tower of {@code type} costs, given the copies already on the board. */
    public int priceOf(TowerFactory.Type type) {
        int copies = 0;
        for (Tower t : this.all()) {
            if (t.getType() == type) {
                copies++;
            }
        }
        return type.priceFor(copies);
    }

    public void add(Tower t) {
        this.join(t);
        this.recalculateAllStats();
    }

    private synchronized void join(Tower t) {
        this.built = this.built.with(t);
    }

    private synchronized void leave(Tower t) {
        this.built = this.built.withSold(t);
    }

    private synchronized void forgetBuilt() {
        this.built = BuiltTowers.none();
    }

    /**
     * Recomputes every tower's stats, since any arrival or departure can change what the others
     * receive. Quadratic in tower count, which is fine for a user action over tens of towers;
     * measure before adding an index. Those that give go first: what one gives reaches as far as its own stats say, and
     * they depend on no other's.
     */
    void recalculateAllStats() {
        List<Tower> all = this.all();
        for (Tower t : all) {
            if (t.emitsBuffs()) {
                t.recalculateStats();
            }
        }
        for (Tower t : all) {
            if (!t.emitsBuffs()) {
                t.recalculateStats();
            }
        }
    }

    /**
     * Game loop, once {@code opener} opened a tier: its own stats, and every tower's if it gives others anything, since
     * only what a tower gives carries from one tower to another.
     */
    void recalculateAfterTierOf(Tower opener) {
        if (opener.emitsBuffs()) {
            this.recalculateAllStats();
        } else {
            opener.recalculateStats();
        }
    }

    /** Game loop, once what any tower gives others came, went or changed its reach: every tower's stats again. */
    public void lightChanged() {
        this.recalculateAllStats();
    }

    /** Game loop, when the wave's last enemy is gone: {@link TowerLifecycle#endWave} for every tower. */
    public void endWave() {
        this.settle(Tower::endWave);
    }

    /** Game loop, as a wave starts: {@link TowerLifecycle#readyForWave} for every tower. */
    public void readyForWave() {
        this.settle(Tower::readyForWave);
    }

    /**
     * Every tower by {@code turn}, then every tower's stats: one settled early asked what the others give it while they
     * still held the wave's jam.
     */
    private void settle(Consumer<Tower> turn) {
        this.all().forEach(turn);
        this.recalculateAllStats();
    }

    /**
     * Takes {@code t} off the board and pays its refund; with no effect once the level is over. Keeps it as a departure
     * before it leaves the board, so a frame finds it in one list or both, never none.
     */
    public void sell(Tower t) {
        if (this.economy.isClosed()) {
            return;
        }
        this.departed.updateAndGet(list -> plus(list, Departure.unstamped(t)));
        BoardGeometry geometry = this.takeOffBoard(t);
        this.recalculateAllStats();
        this.economy.apply(EconomyDelta.credits(t.getSellPrice()));
        LOG.info("Tower sold: {} at ({},{}), refund={}", t.getType(), geometry.cellX(t.getX()), geometry.cellY(t.getY()),
                t.getSellPrice());
    }

    /** Takes every tower off the board, and forgets the sold ones: nothing of the level stays to be drawn or counted. */
    public void clear() {
        for (Tower t : this.all()) {
            this.takeOffBoard(t);
        }
        this.forgetBuilt();
        this.departed.set(List.of());
    }

    /** Frees {@code t}'s cell and drops it; returns the board it stood on. */
    private BoardGeometry takeOffBoard(Tower t) {
        BoardGeometry geometry = this.board.get();
        this.host.clearCell(geometry.cellX(t.getX()), geometry.cellY(t.getY()));
        t.doCleanup();
        this.leave(t);
        return geometry;
    }
}
