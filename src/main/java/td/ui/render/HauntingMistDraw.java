package td.ui.render;

import td.path.Vec2;

import java.util.List;

/**
 * The mist left on the stretches the Haunting crossed unhurt.
 *
 * @param standing whether it stands up off the lanes; it lies on them if not
 */
public record HauntingMistDraw(List<Bank> banks, boolean standing, float seconds) implements HauntingBossDraw {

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

    @Override
    public DrawHeight drawHeight() {
        return this.standing ? DrawHeight.HIGH_AIR : DrawHeight.GROUND;
    }
}
