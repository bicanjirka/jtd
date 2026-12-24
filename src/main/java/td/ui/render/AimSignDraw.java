package td.ui.render;

import java.util.List;

/** The signs of the spell in hand over everything the player reads, in the order they are painted. */
public record AimSignDraw(SpellLook spell, List<Sign> signs) implements AimDraw {

    public AimSignDraw {
        signs = List.copyOf(signs);
    }
}
