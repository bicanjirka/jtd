package td.ui.sheet;

import java.util.OptionalInt;

/**
 * Where a magazine's row puts its slots and, past them, the box of the next shell; which of them a point is on. Pure.
 *
 * @param slot   how wide and tall a slot is, and the next shell's box
 * @param gap    the space between two slots
 * @param margin the space between the last slot and the next shell's box
 */
record SlotRowLayout(int slot, int gap, int margin) {

    /** The left edge of slot {@code index}. */
    int left(int index) {
        return index * (this.slot + this.gap);
    }

    /** The left edge of the next shell's box, past {@code count} slots. */
    int nextLeft(int count) {
        return count * (this.slot + this.gap) - this.gap + this.margin;
    }

    /** How wide {@code count} slots and the next shell's box are together. */
    int width(int count) {
        return this.nextLeft(count) + this.slot;
    }

    /** Whether {@code (x, y)}, relative to the row's top-left, is on the next shell's box past {@code count} slots. */
    boolean onNext(int x, int y, int count) {
        int left = this.nextLeft(count);
        return y >= 0 && y < this.slot && x >= left && x < left + this.slot;
    }

    /** The slot under {@code (x, y)}, relative to the row's top-left, among {@code count}; empty between slots. */
    OptionalInt slotAt(int x, int y, int count) {
        if (x < 0 || y < 0 || y >= this.slot) {
            return OptionalInt.empty();
        }
        int index = x / (this.slot + this.gap);
        return index < count && x - this.left(index) < this.slot ? OptionalInt.of(index) : OptionalInt.empty();
    }
}
