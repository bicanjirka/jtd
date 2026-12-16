package td.ui.render;

import java.util.List;

/**
 * The cuts the Untouchable leaves in the ground it crosses.
 *
 * @param last whether its last phase runs
 */
public record UntouchableScoresDraw(List<Score> scores, boolean last, float alpha) implements UntouchableBossDraw {

    public UntouchableScoresDraw {
        scores = List.copyOf(scores);
    }

    /**
     * One cut, through ({@code x, y}) at {@code angle}.
     *
     * @param reach how far it runs each way
     * @param drawn how much of it is made, 0 to 1
     * @param gone  how far it has gone again, 0 to 1
     */
    public record Score(float x, float y, double angle, float reach, float drawn, float gone) {
    }

    @Override
    public DrawHeight drawHeight() {
        return DrawHeight.GROUND;
    }
}
