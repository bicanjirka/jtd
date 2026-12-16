package td.ui.render;

import java.util.List;
import java.util.Optional;

/** Petals the Immaculate's lotus has shed: flying over the board, or lying on it. */
public record ImmaculatePetalsDraw(List<Loose> petals, boolean inAir) implements ImmaculateBossDraw {

    public ImmaculatePetalsDraw {
        petals = List.copyOf(petals);
    }

    /**
     * One of them.
     *
     * @param high  how high over ({@code x, y}) it is, in pixels
     * @param turn  the way it points
     * @param reach how long it is, in cells
     * @param stain what it is stained with; white if nothing
     */
    public record Loose(float x, float y, float high, float turn, float reach, Optional<MarkerLook> stain, float alpha) {
    }

    @Override
    public DrawHeight drawHeight() {
        return this.inAir ? DrawHeight.HIGH_AIR : DrawHeight.GROUND;
    }
}
