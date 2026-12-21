package td.ui.render;

import java.util.List;

/** What the spell in hand would reach, flat on the ground: its rings, its lanes, the stretches of paths and its cells. */
public record AimGroundDraw(boolean valid, List<Circle> rings, List<Band> lanes, List<Trail> trails,
                            List<Square> cells) implements AimDraw {

    public AimGroundDraw {
        rings = List.copyOf(rings);
        trails = List.copyOf(trails);
        lanes = List.copyOf(lanes);
        cells = List.copyOf(cells);
    }
}
