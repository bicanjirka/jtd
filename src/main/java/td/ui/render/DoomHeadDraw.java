package td.ui.render;

/**
 * A Doom's bite on the enemy at {@code body}: a demon's head diving from above, its jaws snapping shut over the body
 * as the Doom pays out. {@code progress} runs 0..1 over the head's life; {@code strength}, 0..1, sizes it. A
 * {@code quick} bite has no dive: the head appears closed over the body and fades.
 */
public record DoomHeadDraw(EnemyBodyDraw body, float strength, float progress, boolean quick) implements SpellDraw {

    /** Where in its life the head's jaws close, as the Doom pays out. */
    public static final float BITE = 0.8f;
}
