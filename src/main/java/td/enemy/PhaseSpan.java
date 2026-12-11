package td.enemy;

import td.term.TermNumbers;

import java.util.OptionalInt;

/**
 * The phases of a boss's fight that something counts in, from {@code first} to {@code last}, the fight's first being 0;
 * an empty {@code last} is every one that follows.
 */
public record PhaseSpan(int first, OptionalInt last) {

    private static final PhaseSpan ALL = from(0);

    public PhaseSpan {
        if (first < 0 || last.isPresent() && last.getAsInt() < first) {
            throw new IllegalArgumentException("It counts in no phase: " + first + " to " + last);
        }
    }

    /** Every phase, and all of an enemy that fights in none. */
    public static PhaseSpan all() {
        return ALL;
    }

    public static PhaseSpan from(int first) {
        return new PhaseSpan(first, OptionalInt.empty());
    }

    public static PhaseSpan between(int first, int last) {
        return new PhaseSpan(first, OptionalInt.of(last));
    }

    boolean holds(int phase) {
        return phase >= this.first && (this.last.isEmpty() || phase <= this.last.getAsInt());
    }

    /** The last phase it names, which the fight must come to. */
    int latestNamed() {
        return this.last.orElse(this.first);
    }

    /** As the player reads it, counting the phases from 1; nothing for every one. */
    String told() {
        String from = TermNumbers.number(this.first + 1);
        if (this.last.isEmpty()) {
            return this.first == 0 ? "" : "from phase " + from + " on";
        }
        return this.last.getAsInt() == this.first ? "in phase " + from
                : "in phases " + from + " to " + TermNumbers.number(this.last.getAsInt() + 1);
    }
}
