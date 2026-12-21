package td.ui.render;

import java.util.List;
import java.util.Optional;

/**
 * Over everything the player reads: a ring round each unit the spell in hand would take, the name of the one it would
 * take, and a ring round the tower that would cast it.
 */
public record AimSignDraw(boolean valid, List<Circle> units, Optional<Label> label, Optional<Circle> caster)
        implements AimDraw {

    public AimSignDraw {
        units = List.copyOf(units);
    }
}
