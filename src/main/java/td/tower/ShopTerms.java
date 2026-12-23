package td.tower;

import td.term.Term;

import java.util.List;

/**
 * What the shop names of a tower.
 *
 * @param free   what its tree's own nodes of every tier give, earned or not
 * @param toBuy  what it names among the nodes it may buy
 * @param spells the spells its nodes may give the player to cast
 */
public record ShopTerms(List<Term> free, List<Term> toBuy, List<Term> spells) {

    private static final ShopTerms NONE = new ShopTerms(List.of(), List.of(), List.of());

    public ShopTerms {
        free = List.copyOf(free);
        toBuy = List.copyOf(toBuy);
        spells = List.copyOf(spells);
    }

    public static ShopTerms none() {
        return NONE;
    }
}
