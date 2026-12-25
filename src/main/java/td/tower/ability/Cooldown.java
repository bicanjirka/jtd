package td.tower.ability;

import td.term.Term;
import td.term.TermNumbers;
import td.term.TermText;
import td.util.TickRate;

/**
 * The cooldown of a spell the player casts, in place of the currency an {@link Ability} its tower casts charges with:
 * what the player calls the spell, how long it lasts, and what of the tower's work shortens it.
 *
 * @param spell       the spell's name, picture and meaning
 * @param ticks       how long it lasts when nothing shortens it
 * @param shortenedBy what takes time off it and how much, lower-case first, no full stop
 */
public record Cooldown(Term spell, int ticks, TermText shortenedBy) {

    public Cooldown {
        if (ticks < 1) {
            throw new IllegalArgumentException("A cooldown lasts at least a tick: " + ticks);
        }
    }

    /** The cooldown of {@code spell}, {@code seconds} long, which {@code shortenedBy} says how the tower shortens. */
    public static Cooldown of(Term spell, float seconds, TermText shortenedBy) {
        return new Cooldown(spell, ticksOf(seconds), shortenedBy);
    }

    /** {@code seconds} as content writes them, to the nearest tick, the finest step there is. */
    public static int ticksOf(float seconds) {
        return Math.round(seconds * TickRate.TICKS_PER_SECOND);
    }

    /** How long it lasts and what shortens it, as a node says it: "its cooldown is 30 s; ...". */
    public TermText words() {
        return TermText.of("its cooldown is " + TermNumbers.seconds(this.ticks / TickRate.TICKS_PER_SECOND) + "; ")
                .plus(this.shortenedBy);
    }
}
