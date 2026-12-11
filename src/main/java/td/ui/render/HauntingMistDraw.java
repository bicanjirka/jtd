package td.ui.render;

import td.path.Vec2;

import java.util.List;

/**
 * The mist left on the stretches the Haunting crossed unhurt.
 *
 * @param cell     how big a cell is, in board pixels
 * @param standing whether it stands up off the lanes; it lies on them if not
 */
public record HauntingMistDraw(List<Bank> banks, float cell, boolean standing, float seconds) implements HauntingBossDraw {

    public HauntingMistDraw {
        banks = List.copyOf(banks);
    }

    /**
     * The mist on one stretch.
     *
     * @param course the lane under it, at even steps
     * @param share  how far it has gathered, 0 to 1, or stood up and gone
     */
    public record Bank(List<Vec2> course, float share, int seed) {

        public Bank {
            course = List.copyOf(course);
        }
    }
}
