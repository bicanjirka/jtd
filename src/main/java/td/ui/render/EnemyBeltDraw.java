package td.ui.render;

import java.util.List;

/**
 * The row of signs before an enemy's feet, centred on {@code x, y}: its {@code signs} in order, the last {@code piled}
 * of them in a small pile beside the row; {@code uncapped} when every sign shows, as on the enemy the player inspects.
 */
public record EnemyBeltDraw(float x, float y, float alpha, List<BeltSign> signs, int piled, boolean uncapped)
        implements EnemyOverlayDraw {

    public EnemyBeltDraw {
        signs = List.copyOf(signs);
    }
}
