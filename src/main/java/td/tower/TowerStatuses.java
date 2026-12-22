package td.tower;

import td.tower.proc.Proc;
import td.tower.upgrade.UpgradeNode;
import td.util.ThreadConfined;

import java.util.HashSet;
import java.util.List;
import java.util.OptionalInt;
import java.util.Set;
import java.util.function.IntSupplier;

/**
 * The statuses a tower holds, timed ones and shot charges: every change to them publishes what they add as one layer
 * of its stats. The same term restarts, but shots never cut a timed one short; a primed shot queues one more, different
 * terms stack.
 */
@ThreadConfined(value = ThreadConfined.Owner.GAME_LOOP)
public final class TowerStatuses {

    private final ActiveTowerStatuses held = new ActiveTowerStatuses();
    private final TowerStatPublisher published;
    private final IntSupplier tick;

    /** @param tick the tick of the tower's latest turn, which a timed status counts from */
    TowerStatuses(TowerStatPublisher published, IntSupplier tick) {
        this.published = published;
        this.tick = tick;
    }

    /** Grants {@code status} now. A timed status, and a shot status that says so, lasts longer with the buff duration. */
    public void grant(TowerStatus status) {
        this.held.grant(status, this.tick.getAsInt(), this.published.stats().timedBuffLength());
        this.publish();
    }

    /** Whether it holds a status of {@code term} now. */
    public boolean holds(TowerTerm term) {
        return this.held.holds(term);
    }

    /** The tick it began to hold a status of {@code term}, however often granted again since; empty while it holds none. */
    public OptionalInt heldSince(TowerTerm term) {
        return this.held.heldSince(term);
    }

    /** The tick a timed status of {@code term} ends, as long as it was granted for; empty while it holds none timed. */
    public OptionalInt endsAt(TowerTerm term) {
        return this.held.endsAt(term);
    }

    /** Spends one shot of every shot status, as an attack that begins does. */
    void spendShot() {
        if (this.held.spendShot()) {
            this.publish();
        }
    }

    /** Ends the timed statuses that have run out by {@code gameTime}; whether any did. */
    boolean expire(int gameTime) {
        return this.publishIf(this.held.expire(gameTime));
    }

    /** Takes away the statuses the procs of {@code removed} grant, which go with their nodes; whether it held any. */
    boolean revokeGrantedBy(List<UpgradeNode> removed) {
        if (removed.isEmpty()) {
            return false;
        }
        Set<TowerTerm> terms = new HashSet<>();
        for (UpgradeNode node : removed) {
            for (Proc proc : node.effects().procs()) {
                proc.payload().grantedStatus().ifPresent(status -> terms.add(status.term()));
            }
        }
        return this.publishIf(this.held.revoke(terms));
    }

    /** Drops every status, as a wave's end does. */
    void clear() {
        this.held.clear();
        this.publish();
    }

    /** Each held status as its pane shows it now. */
    List<TowerBuffState> states() {
        return this.held.states(this.tick.getAsInt());
    }

    private boolean publishIf(boolean changed) {
        if (changed) {
            this.publish();
        }
        return changed;
    }

    private void publish() {
        this.published.hold(new StatusLayer(this.held.modifiers(), this.held.capabilities(), this.held.held()));
    }
}
