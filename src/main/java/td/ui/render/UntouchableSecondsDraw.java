package td.ui.render;

import java.util.List;

/**
 * The doubles of itself that stand by the Untouchable, the farthest first.
 *
 * @param last whether its last phase runs
 */
public record UntouchableSecondsDraw(List<Second> seconds, boolean last, float alpha) implements UntouchableBossDraw {

    public UntouchableSecondsDraw {
        seconds = List.copyOf(seconds);
    }

    /**
     * One of them.
     *
     * @param drawn  how much of it there is, 0 to 1
     * @param lunges how far through a lunge it is, 0 for none
     */
    public record Second(EnemyBodyDraw body, float drawn, float lunges) {
    }

    @Override
    public DrawHeight drawHeight() {
        return DrawHeight.GROUND;
    }
}
