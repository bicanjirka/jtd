package td.economy;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;

/**
 * Credits, score and lives as one {@link EconomyState}, written from the EDT (buying, selling) and
 * the game-loop thread (kills, leaks). Each mutation fires exactly one notification, outside the
 * lock, since listeners re-enter.
 * <p>
 * It is the books of one level: closed as the level is decided, after which nothing pays, scores, costs a life or is
 * bought. What else counts toward the level's result asks {@link #isClosed}.
 */
public class EconomyLedger {

    private static final Logger LOG = LoggerFactory.getLogger(EconomyLedger.class);

    private final List<EconomyListener> listeners = new CopyOnWriteArrayList<>();

    private volatile EconomyState economy = EconomyState.startingWith(0, 5);
    private volatile boolean freeBuild;
    private volatile boolean refundsInFull;
    private volatile boolean closed;

    /**
     * While on, payments go through uncharged and refunds pay nothing, so the credits move only by what the game
     * pays. A level starting or loading leaves it as it is.
     */
    public void setFreeBuild(boolean on) {
        this.freeBuild = on;
        LOG.debug("Free build {}", on);
        this.fireEconomyChangedEvent(this.economy);
    }

    public boolean freeBuild() {
        return this.freeBuild;
    }

    /**
     * While on, whatever is sold or given up pays back all that was paid for it, used or not. A level starting or loading
     * leaves it as it is.
     */
    public void setRefundsInFull(boolean on) {
        this.refundsInFull = on;
        LOG.debug("Refunds in full {}", on);
        this.fireEconomyChangedEvent(this.economy);
    }

    public boolean refundsInFull() {
        return this.refundsInFull;
    }

    /** What is really paid back of {@code owed}: all of it, or nothing during free build. */
    public Refund refundOf(Refund owed) {
        return this.freeBuild ? Refund.none() : owed;
    }

    /**
     * Opens the books with the level's starting credits and lives, notifying like any change. Assigns inside the
     * lock so a concurrent kill's read-modify-write is not lost.
     */
    public void startEconomy(int startingCredits, int startingLives) {
        EconomyState seeded;
        synchronized (this) {
            seeded = EconomyState.startingWith(startingCredits, startingLives);
            this.economy = seeded;
            this.closed = false;
        }
        LOG.debug("Economy seeded: {}", seeded);
        this.fireEconomyChangedEvent(seeded);
    }

    /** The level is decided: from now until {@link #startEconomy} no event counts and no payment goes through. */
    public void close() {
        synchronized (this) {
            this.closed = true;
        }
    }

    public boolean isClosed() {
        return this.closed;
    }

    /** Applies one event atomically, firing one notification; with no effect and none fired once closed. */
    public void apply(EconomyDelta delta) {
        EconomyState updated;
        synchronized (this) {
            if (this.closed) {
                return;
            }
            updated = this.economy.after(delta);
            this.economy = updated;
        }
        LOG.debug("Economy {} -> {}", delta, updated);
        this.fireEconomyChangedEvent(updated);
    }

    /**
     * Credits, score and lives from one snapshot. <strong>Use this when you need more than one of
     * them</strong>: separate reads can straddle a change and report a state that never existed.
     */
    public EconomyState state() {
        return this.economy;
    }

    public int getScore() {
        return this.economy.score();
    }

    public int getCredits() {
        return this.economy.credits();
    }

    public int getLives() {
        return this.economy.lives();
    }

    public boolean canPay(int amount) {
        return this.freeBuild || this.economy.canAfford(amount);
    }

    /** How much cash {@code amount} is short of; 0 when {@link #canPay} says it can be paid. */
    public int shortOf(int amount) {
        return this.freeBuild ? 0 : Math.max(0, amount - this.economy.credits());
    }

    /**
     * Pays {@code amount} if the credits cover it, or uncharged during free build; a refusal tells the listeners, since
     * something went unbought. A free payment notifies like a charged one: buying moves what the next one costs. Once
     * closed it refuses everything and tells no one, since no credits would help.
     */
    public boolean doPay(int amount) {
        boolean paid;
        EconomyState updated;
        synchronized (this) {
            if (this.closed) {
                return false;
            }
            boolean free = this.freeBuild;
            paid = free || this.economy.canAfford(amount);
            updated = paid && !free ? this.economy.after(EconomyDelta.credits(-amount)) : this.economy;
            this.economy = updated;
        }
        if (!paid) {
            this.listeners.forEach(EconomyListener::paymentRefused);
            return false;
        }
        LOG.debug("Paid {} -> {} credits", amount, updated.credits());
        this.fireEconomyChangedEvent(updated);
        return true;
    }

    public void addEconomyListener(EconomyListener l) {
        this.listeners.add(l);
    }

    private void fireEconomyChangedEvent(EconomyState state) {
        for (EconomyListener l : this.listeners) {
            l.economyChanged(state);
        }
    }
}
