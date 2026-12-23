package td.tower;

import td.stat.StatModifiers;
import td.term.Term;

import java.util.List;

/**
 * What a tower's sheet says of it besides its rows.
 *
 * @param description what no row says, for the shop: what the tower does, then when to build it
 * @param targeting   whom it aims at, as its row words it; empty for a tower that aims at no one
 * @param gives       what it hands the towers around it
 * @param toBuy       what the shop names among the nodes it may buy, a few picked by hand
 * @param spells      every spell its nodes may give the player to cast
 */
public record SheetHeading(String description, String targeting, StatModifiers<TowerStat> gives, List<Term> toBuy,
                           List<Term> spells) {

    /** The most the shop names under "To buy", so the popup stays short beside the rest of what it says. */
    public static final int MOST_TO_BUY = 6;

    public SheetHeading {
        if (toBuy.size() > MOST_TO_BUY) {
            throw new IllegalArgumentException("The shop names at most " + MOST_TO_BUY + " nodes to buy: " + toBuy);
        }
        toBuy = List.copyOf(toBuy);
        spells = List.copyOf(spells);
    }

    /** A tower that hands the towers around it nothing and names nothing to buy. */
    public static SheetHeading of(String description, String targeting) {
        return new SheetHeading(description, targeting, StatModifiers.none(), List.of(), List.of());
    }

    public SheetHeading withGives(StatModifiers<TowerStat> gives) {
        return new SheetHeading(this.description, this.targeting, gives, this.toBuy, this.spells);
    }

    /** The same heading, the shop naming {@code picks} to buy. */
    public SheetHeading withToBuy(Term... picks) {
        return new SheetHeading(this.description, this.targeting, this.gives, List.of(picks), this.spells);
    }

    /** The same heading, the shop naming {@code casts} as the player's spells. */
    public SheetHeading withSpells(Term... casts) {
        return new SheetHeading(this.description, this.targeting, this.gives, this.toBuy, List.of(casts));
    }
}
