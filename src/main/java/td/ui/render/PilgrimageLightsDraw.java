package td.ui.render;

import java.util.List;

/** The lights the pilgrims of the Pilgrimage carry: all that lies on the ground, or all that is carried over it. */
public record PilgrimageLightsDraw(List<Light> lights, boolean onGround) implements PilgrimageBossDraw {

    public PilgrimageLightsDraw {
        lights = List.copyOf(lights);
    }

    /**
     * One pilgrim's, at its foot.
     *
     * @param size    how big it is, in board pixels
     * @param streakX how far back, to where, its streak reaches; nowhere for one that does not run
     */
    public record Light(float x, float y, float size, float streakX, float streakY) {
    }

    @Override
    public DrawHeight drawHeight() {
        return this.onGround ? DrawHeight.GROUND : DrawHeight.LOW_AIR;
    }
}
