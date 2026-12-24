package td.ui.render;

import java.util.List;

/**
 * What the spell in hand would reach, flat on the ground.
 *
 * @param valid whether a cast there would land: if not, its marks are broken and red
 * @param flow  how many cells what flows along a way has come, on the wall clock
 */
public record AimGroundDraw(SpellLook spell, boolean valid, double flow, List<Ground> marks) implements AimDraw {

    public AimGroundDraw {
        marks = List.copyOf(marks);
    }
}
