package td.ui.render;

import java.util.List;
import java.util.Optional;

/**
 * Over everything the player reads: a frame round each unit the spell in hand would take, the middle of each place a
 * shell would land, a cross on each place it was aimed where it would cast nothing, the name of the one it would take,
 * and a ring round the tower that would cast it.
 */
public record AimSignDraw(boolean valid, List<Circle> units, List<Ring> landings, List<Circle> crosses,
                          Optional<Label> label, Optional<Circle> caster) implements AimDraw {

    public AimSignDraw {
        units = List.copyOf(units);
        landings = List.copyOf(landings);
        crosses = List.copyOf(crosses);
    }
}
