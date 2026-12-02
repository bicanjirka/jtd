package td.ui.render;

import java.util.List;

/**
 * The row of signs under an enemy, centred on {@code x, y}: its {@code signs} in order, then {@code piled} more shown
 * as one; {@code uncapped} when every sign shows, as on the enemy the player inspects.
 */
public record EnemyBeltDraw(float x, float y, float alpha, List<BeltSign> signs, int piled, boolean uncapped)
        implements EnemyOverlayDraw {

    public EnemyBeltDraw {
        signs = List.copyOf(signs);
    }
}
