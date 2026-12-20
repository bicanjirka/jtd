package td.ui.render;

/**
 * One lit pane in a Beacon's lantern: a kind of tower that stands in its light, in that kind's colour, or the mark its
 * Prism carries from that kind, in the mark's.
 */
public sealed interface LanternPane {

    /** A kind of tower in the light. */
    record Kind(TowerLook look) implements LanternPane {
    }

    /** The mark the light's Prism carries from a kind in it. */
    record Mark(MarkerLook look) implements LanternPane {
    }
}
