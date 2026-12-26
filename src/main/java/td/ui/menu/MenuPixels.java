package td.ui.menu;

import td.ui.paint.Easing;

import java.awt.Rectangle;
import java.awt.image.BufferedImage;
import java.awt.image.DataBufferInt;
import java.util.stream.IntStream;

/** How one of the menu's pictures is laid over another, pixel by pixel, each a picture of the whole menu at {@code zoom}. */
final class MenuPixels {

    /** How soft the front of a spreading scene is, in the menu's pixels. */
    private static final double FRONT = 260;

    private MenuPixels() {
    }

    static BufferedImage picture(int width, int height, int type) {
        return new BufferedImage(Math.max(1, width), Math.max(1, height), type);
    }

    static BufferedImage copyOf(BufferedImage image) {
        BufferedImage copy = picture(image.getWidth(), image.getHeight(), image.getType());
        System.arraycopy(of(image), 0, of(copy), 0, of(image).length);
        return copy;
    }

    static int[] of(BufferedImage image) {
        return ((DataBufferInt) image.getRaster().getDataBuffer()).getData();
    }

    /** {@code from} with {@code strength} of 256 parts of {@code to}. */
    static int mix(int from, int to, int strength) {
        int redBlue = (from & 0xFF00FF) + (((to & 0xFF00FF) - (from & 0xFF00FF)) * strength >> 8) & 0xFF00FF;
        int green = (from & 0xFF00) + (((to & 0xFF00) - (from & 0xFF00)) * strength >> 8) & 0xFF00;
        return 0xFF000000 | redBlue | green;
    }

    /** Lays {@code scene} over {@code shown}, out from {@code card} as far as {@code share} of the menu. */
    static void spread(BufferedImage shown, BufferedImage scene, double zoom, Rectangle card, double share) {
        int[] out = of(shown);
        int[] from = of(scene);
        if (share >= 1) {
            System.arraycopy(from, 0, out, 0, out.length);
            return;
        }
        int across = shown.getWidth();
        double reach = share * (Math.hypot(across, shown.getHeight()) / zoom + FRONT);
        IntStream.range(0, shown.getHeight()).parallel().forEach(y -> {
            double down = outside(y / zoom, card.y, card.getMaxY());
            for (int x = 0; x < across; x++) {
                double away = Math.hypot(outside(x / zoom, card.x, card.getMaxX()), down);
                int at = y * across + x;
                out[at] = mix(out[at], from[at], (int) (256 * Easing.inOut((reach - away) / FRONT)));
            }
        });
    }

    private static double outside(double at, double from, double to) {
        return Math.max(0, Math.max(from - at, at - to));
    }
}
