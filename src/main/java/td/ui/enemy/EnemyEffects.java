package td.ui.enemy;


import java.awt.Color;
import java.awt.Graphics2D;

/**
 * What the painters of an enemy's statuses share. Fixed sizes there are pixels on screen at the default window: each
 * paint scales by {@link #BOARD_PIXELS_PER_SCREEN_PIXEL} first and reads board sizes through it, so bodies and art keep
 * their proportions.
 */
final class EnemyEffects {

    static final float BOARD_PIXELS_PER_SCREEN_PIXEL = 0.82f;
    static final double TAU = Math.PI * 2;

    private EnemyEffects() {
    }

    static Color faded(Color color, double alpha) {
        return new Color(color.getRed(), color.getGreen(), color.getBlue(), (int) Math.round(Math.clamp(alpha, 0.0, 1.0) * 255));
    }

    static float toScreen(float boardPixels) {
        return boardPixels / BOARD_PIXELS_PER_SCREEN_PIXEL;
    }

    static void enter(Graphics2D g2, float x, float y) {
        g2.translate(x, y);
        g2.scale(BOARD_PIXELS_PER_SCREEN_PIXEL, BOARD_PIXELS_PER_SCREEN_PIXEL);
    }

    static double frac(double value) {
        return value - Math.floor(value);
    }
}
