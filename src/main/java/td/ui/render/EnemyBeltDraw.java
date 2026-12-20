package td.ui.render;

import java.util.List;

/**
 * The row of signs before an enemy's feet, centred on {@code x, y}: its {@code signs} in order, the last {@code piled}
 * of them in a small pile beside the row; {@code uncapped} when every sign shows, as on the enemy the player inspects.
 *
 * @param clears the tallest its symbols may be, in board pixels, before they run into another enemy's belt
 */
public record EnemyBeltDraw(float x, float y, float alpha, List<BeltSign> signs, int piled, boolean uncapped,
                            float clears)
        implements EnemyOverlayDraw {

    /** From one symbol's centre to the next, in symbol heights. */
    public static final float SIGN_STEP = 1.3f;
    /** What the pile takes past the row, in symbol heights. */
    private static final float PILE_WIDTH = 0.8f;

    public EnemyBeltDraw {
        signs = List.copyOf(signs);
    }

    /** How far the belt reaches left of its middle as symbols, in symbol heights. */
    public float leftReach() {
        return (this.signs.size() - this.piled) * SIGN_STEP / 2f;
    }

    /** How far it reaches right of its middle, its pile included, in symbol heights. */
    public float rightReach() {
        return this.leftReach() + (this.piled > 0 ? PILE_WIDTH : 0f);
    }

    public EnemyBeltDraw withClears(float height) {
        return new EnemyBeltDraw(this.x, this.y, this.alpha, this.signs, this.piled, this.uncapped, height);
    }
}
