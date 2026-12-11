package td.ui.render;

import java.util.List;

/** Ice that has come up out of the ground beside the Long Winter's path as it walked by. */
public record WinterSpikesDraw(List<Spike> spikes, float alpha) implements LongWinterBossDraw {

    /**
     * @param height how tall it stands now
     * @param seed   what decides its shape
     */
    public record Spike(float x, float y, float height, int seed) {
    }

    public WinterSpikesDraw {
        spikes = List.copyOf(spikes);
    }

    @Override
    public DrawHeight drawHeight() {
        return DrawHeight.GROUND;
    }
}
