package td.tower.ability;

import td.term.Term;

/**
 * An ability a node gives its tower: what the player calls it, the currency it charges with and what one cast costs.
 * What a cast does is the tower's, through the mechanic that brought it.
 *
 * @param term     its name, picture and meaning
 * @param currency the tower's currency, named and pictured as the player reads it
 * @param cost     what one cast takes, in whole units
 * @param kept     whether its bar is build state: empty when bought, carried from wave to wave and kept by a save
 * @param byPlayer whether the player casts it rather than the tower: its bar then holds one charge and no more
 */
public record Ability(Term term, Term currency, int cost, boolean kept, boolean byPlayer) {

    public Ability {
        if (cost < 1 || cost > AbilityBar.CAPACITY) {
            throw new IllegalArgumentException("An ability costs from one unit to what a bar holds: " + cost);
        }
    }

    /** An ability whose bar is fight state: every wave starts it over. */
    public static Ability of(Term term, Term currency, int cost) {
        return new Ability(term, currency, cost, false, false);
    }

    /** This ability with its bar kept from wave to wave and by a save. */
    public Ability keptBetweenWaves() {
        return new Ability(this.term, this.currency, this.cost, true, this.byPlayer);
    }

    /** This ability cast by the player, not by its tower. */
    public Ability castByPlayer() {
        return new Ability(this.term, this.currency, this.cost, this.kept, true);
    }
}
