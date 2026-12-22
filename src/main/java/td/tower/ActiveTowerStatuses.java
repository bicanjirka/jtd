package td.tower;

import td.stat.StatModifiers;
import td.util.ThreadConfined;

import java.util.ArrayList;
import java.util.EnumSet;
import java.util.List;
import java.util.OptionalInt;
import java.util.Set;

/** The statuses one tower holds now, each with what is left of it: an end tick or a count of shots. */
@ThreadConfined(value = ThreadConfined.Owner.GAME_LOOP)
final class ActiveTowerStatuses {

    private final List<Held> held = new ArrayList<>();

    /**
     * Grants {@code status} at {@code nowTick}: a running copy of a status that adds takes its shots on top,
     * any other is replaced, but a timed one by shots: what runs for a time is never cut short by a count of shots.
     * A timed status lasts its duration times {@code buffLength}; a shot status its shots, times {@code buffLength}
     * when it is lengthened.
     */
    void grant(TowerStatus status, int nowTick, float buffLength) {
        int running = this.indexOf(status.term());
        if (running >= 0 && status.shots() > 0 && this.held.get(running).status().shots() == 0) {
            return;
        }
        int since = running >= 0 ? this.held.get(running).since() : nowTick;
        Held next = status.shots() > 0
                ? Held.ofShots(status, since, status.lengthened() ? Math.round(status.shots() * buffLength) : status.shots())
                : Held.timed(status, since, nowTick, Math.round(status.durationTicks() * buffLength));
        if (running >= 0 && status.adds() && status.shots() > 0) {
            Held queued = this.held.get(running);
            this.held.set(running, Held.ofShots(queued.status(), since, queued.shotsLeft() + next.shotsLeft()));
        } else if (running >= 0) {
            this.held.set(running, next);
        } else {
            this.held.add(next);
        }
    }

    /** Drops the timed statuses past their end; whether anything changed. */
    boolean expire(int nowTick) {
        return this.held.removeIf(h -> h.status().shots() == 0 && nowTick >= h.endsAt());
    }

    /** Drops every status named by {@code terms}, however long it had left; whether anything changed. */
    boolean revoke(Set<TowerTerm> terms) {
        return this.held.removeIf(h -> terms.contains(h.status().term()));
    }

    /** Drops every status. */
    void clear() {
        this.held.clear();
    }

    /** Spends one shot of every shot status, dropping those with none left; whether anything changed. */
    boolean spendShot() {
        boolean changed = false;
        for (int i = this.held.size() - 1; i >= 0; i--) {
            Held h = this.held.get(i);
            if (h.status().shots() == 0) {
                continue;
            }
            changed = true;
            if (h.shotsLeft() <= 1) {
                this.held.remove(i);
            } else {
                this.held.set(i, Held.ofShots(h.status(), h.since(), h.shotsLeft() - 1));
            }
        }
        return changed;
    }

    /** What every held status does together. */
    StatModifiers<TowerStat> modifiers() {
        StatModifiers<TowerStat> total = StatModifiers.none();
        for (Held h : this.held) {
            total = total.plus(h.status().modifiers());
        }
        return total;
    }

    /** Every status held, in the order they were granted. */
    List<TowerStatus> held() {
        return this.held.stream().map(Held::status).toList();
    }

    /** What every held status lets the tower do together. */
    Set<TowerCapability> capabilities() {
        Set<TowerCapability> all = EnumSet.noneOf(TowerCapability.class);
        for (Held h : this.held) {
            all.addAll(h.status().capabilities());
        }
        return all;
    }

    boolean holds(TowerTerm term) {
        return this.indexOf(term) >= 0;
    }

    /** The tick it began to hold a status of {@code term}, however often granted again since; empty while it holds none. */
    OptionalInt heldSince(TowerTerm term) {
        int at = this.indexOf(term);
        return at < 0 ? OptionalInt.empty() : OptionalInt.of(this.held.get(at).since());
    }

    private int indexOf(TowerTerm term) {
        for (int i = 0; i < this.held.size(); i++) {
            if (this.held.get(i).status().term() == term) {
                return i;
            }
        }
        return -1;
    }

    /** The tick a timed status of {@code term} ends; empty while it holds none, or one that lasts for shots. */
    OptionalInt endsAt(TowerTerm term) {
        int at = this.indexOf(term);
        return at < 0 || this.held.get(at).status().shots() > 0 ? OptionalInt.empty()
                : OptionalInt.of(this.held.get(at).endsAt());
    }

    /** Each held status as its pane shows it: a shot status by its shots left, a timed one by its clock. */
    List<TowerBuffState> states(int nowTick) {
        List<TowerBuffState> states = new ArrayList<>();
        for (Held h : this.held) {
            TowerBuffState state = TowerBuffState.of(h.status().term(), h.status().describe());
            if (h.status().shots() > 0) {
                states.add(h.shotsLeft() > 1 ? state.withStacks(h.shotsLeft()) : state);
            } else {
                states.add(state.withClock(Math.max(0, h.endsAt() - nowTick), h.clockTicks()));
            }
        }
        return states;
    }

    private record Held(TowerStatus status, int since, int endsAt, int shotsLeft, int clockTicks) {

        static Held ofShots(TowerStatus status, int since, int shotsLeft) {
            return new Held(status, since, 0, shotsLeft, 0);
        }

        static Held timed(TowerStatus status, int since, int nowTick, int ticks) {
            return new Held(status, since, nowTick + ticks, 0, ticks);
        }
    }
}
