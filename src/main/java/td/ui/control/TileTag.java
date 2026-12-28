package td.ui.control;

import td.term.TermNumbers;

/**
 * What hangs on a tile's tag: its price, red while the tile is dimmed, or a count, grey while it is.
 *
 * @param money whether it is a price, which a dimmed tile shows as short of cash
 */
public record TileTag(String text, boolean money) {

    private static final TileTag ENDLESS = new TileTag("∞", false);

    public static TileTag ofPrice(int credits) {
        return new TileTag(TermNumbers.cash(credits), true);
    }

    public static TileTag ofCount(int count) {
        return new TileTag(String.valueOf(count), false);
    }

    /** A count that never runs out. */
    public static TileTag endless() {
        return ENDLESS;
    }
}
