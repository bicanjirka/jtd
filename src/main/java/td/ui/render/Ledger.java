package td.ui.render;

/**
 * What those sent in an enemy's place have been hurt with, as squares show it.
 *
 * @param filled   the share of its squares that have taken the colour of some damage, 0 to 1
 * @param physical the share of those that physical damage coloured, the rest being magic's
 */
public record Ledger(float filled, float physical) {

    /** Nothing has hurt it. */
    public static final Ledger EMPTY = new Ledger(0f, 0f);
}
