package td.save;

import java.util.List;

/**
 * What a save keeps of the player's spells: the level spell's stock and the spell bar's slots in their order, each by
 * the word its source is saved as.
 */
public record SpellsSave(int stock, List<String> slots) {

    private static final SpellsSave NONE = new SpellsSave(0, List.of());

    public SpellsSave {
        if (stock < 0) {
            throw new IllegalArgumentException("A stock is never below nothing: " + stock);
        }
        slots = List.copyOf(slots);
    }

    /** No stock and no slot: a game where no spell was ever offered. */
    public static SpellsSave none() {
        return NONE;
    }

    /** Whether it holds nothing worth a line. */
    public boolean isEmpty() {
        return this.stock == 0 && this.slots.isEmpty();
    }
}
