package td.save;

/** What a save keeps of the player's spells: the level spell's stock. */
public record SpellsSave(int stock) {

    private static final SpellsSave NONE = new SpellsSave(0);

    public SpellsSave {
        if (stock < 0) {
            throw new IllegalArgumentException("A stock is never below nothing: " + stock);
        }
    }

    /** No stock, as on a level that gives no such spell. */
    public static SpellsSave none() {
        return NONE;
    }

    /** Whether it holds nothing worth a line. */
    public boolean isEmpty() {
        return this.stock == 0;
    }
}
