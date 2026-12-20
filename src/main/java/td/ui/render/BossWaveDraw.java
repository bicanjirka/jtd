package td.ui.render;

/**
 * What a boss sends out over the ground in a moment of its fight, or draws in to it.
 *
 * @param reach how far it gets, in board pixels; where it comes from, for what is drawn in
 * @param last  whether its last phase burns, whose light may be another
 * @param share how much of the moment is over, 0 to 1
 */
public record BossWaveDraw(Moment moment, EnemyLook look, float x, float y, float reach, boolean last, float share) implements BossDraw {

    /** What happens to it. */
    public enum Moment {
        /** It comes on the board. */
        ENTERS,
        /** It draws itself together for its next phase. */
        GATHERS,
        /** It breaks into a phase. */
        BURSTS,
        /** A hit breaks its shield. */
        SHIELD_BREAKS,
        /** It is killed. */
        FALLS
    }

    @Override
    public DrawHeight drawHeight() {
        return DrawHeight.GROUND;
    }
}
