package td.ui.menu;

import td.ui.paint.Easing;
import td.ui.paint.Hud;
import td.util.ThreadConfined;

import java.awt.Graphics2D;
import java.awt.Rectangle;
import java.awt.RenderingHints;
import java.awt.geom.AffineTransform;
import java.awt.image.BufferedImage;
import java.awt.image.DataBufferInt;
import java.util.Arrays;
import java.util.List;
import java.util.OptionalInt;
import java.util.stream.IntStream;

/**
 * What lies behind the menu's text: in each card its level's scene, standing still, and over all the rest the scene of the
 * card under the pointer, which spreads out of that card. Both are one picture of one scene, so no seam shows between.
 */
@ThreadConfined(value = ThreadConfined.Owner.EVENT_DISPATCH_THREAD)
public final class MenuBackdrop {

    /** How soft the front of a spreading scene is, in the menu's pixels. */
    private static final double FRONT = 260;
    /** How far a card's scene is dimmed while the pointer is elsewhere. */
    private static final double VEIL = 0.38;
    /** How dark a scene is under a card's words. It thins to nothing before the card's edge, where the scene runs on. */
    private static final double WORDS_SHADE = 0.74;
    /** How far over the card's foot, where the words stand, the shade begins and is whole, in the menu's pixels. */
    private static final double WORDS_FROM = 178;
    private static final double WORDS_FULL = 133;
    private static final double WORDS_EDGE = 16;

    /** In seconds: longer than any scene takes to go. */
    private static final double LONG_GONE = 60;

    private final List<MenuScene> scenes;
    private final SceneStack stack;
    private final BufferedImage[] pictures;
    private final double[] paintedAt;
    private final boolean[] paintedWhole;
    private BufferedImage shown = picture(1, 1);
    private List<Rectangle> cards = List.of();
    private double zoom;

    MenuBackdrop(List<MenuScene> scenes) {
        this.scenes = List.copyOf(scenes);
        this.stack = new SceneStack(scenes.size());
        this.pictures = new BufferedImage[scenes.size()];
        this.paintedAt = new double[scenes.size()];
        this.paintedWhole = new boolean[scenes.size()];
        Arrays.fill(this.pictures, this.shown);
    }

    /** The pointer is on card {@code card}, or on none. */
    public void point(OptionalInt card) {
        this.stack.point(card);
    }

    public void advance(double seconds) {
        this.stack.advance(seconds);
    }

    /** The menu went out of sight: when it comes back, no scene lies over it. Its pictures are painted anew then. */
    public void clear() {
        this.stack.point(OptionalInt.empty());
        this.stack.advance(LONG_GONE);
        this.shown = picture(1, 1);
        Arrays.fill(this.pictures, this.shown);
    }

    /** Whether nothing will move until the pointer does. */
    public boolean isStill() {
        return this.stack.isStill();
    }

    /** How far card {@code card} is lit up by the pointer, 0 to 1. */
    public double litShare(int card) {
        return this.stack.paceOf(card);
    }

    /** Paints a menu of {@code width} by {@code height} whose level cards lie at {@code cards}. */
    public void paint(Graphics2D g, int width, int height, List<Rectangle> cards) {
        if (cards.stream().anyMatch(Rectangle::isEmpty)) {
            // The window is too low for cards, and a scene has no place to be drawn round.
            g.setColor(Hud.BACKGROUND);
            g.fillRect(0, 0, width, height);
            return;
        }
        this.fit(width, height, cards, g.getTransform().getScaleX());
        int[] out = pixels(this.shown);
        Arrays.fill(out, Hud.BACKGROUND.getRGB());
        for (SceneStack.Layer layer : this.stack.layers()) {
            if (layer.scene().isPresent()) {
                int scene = layer.scene().getAsInt();
                this.refresh(scene, true, width, height);
                this.spread(pixels(this.pictures[scene]), this.cards.get(scene), layer.spread(), width, height);
            } else if (layer.spread() < 1) {
                this.fadeOut(layer.spread());
            } else {
                Arrays.fill(out, Hud.BACKGROUND.getRGB());
            }
        }
        for (int i = 0; i < this.scenes.size(); i++) {
            this.refresh(i, false, width, height);
            this.openCard(i);
        }
        AffineTransform before = g.getTransform();
        // Pixel on pixel: a picture drawn through a scale is resampled, even at a scale of one.
        g.setTransform(AffineTransform.getTranslateInstance(before.getTranslateX(), before.getTranslateY()));
        g.drawImage(this.shown, 0, 0, null);
        g.setTransform(before);
    }

    private void fit(int width, int height, List<Rectangle> cards, double zoom) {
        int across = (int) Math.ceil(width * zoom);
        int down = (int) Math.ceil(height * zoom);
        if (this.shown.getWidth() == across && this.shown.getHeight() == down && this.cards.equals(cards)) {
            return;
        }
        this.zoom = zoom;
        this.cards = List.copyOf(cards);
        this.shown = picture(across, down);
        Arrays.setAll(this.pictures, _ -> picture(across, down));
        Arrays.fill(this.paintedAt, -1);
    }

    /** Paints scene {@code scene} as it is now, or no more of it than its card shows where {@code isWhole} is false. */
    private void refresh(int scene, boolean isWhole, int width, int height) {
        double seconds = this.stack.secondsOf(scene);
        if (this.paintedAt[scene] == seconds && (this.paintedWhole[scene] || !isWhole)) {
            return;
        }
        Graphics2D g = this.pictures[scene].createGraphics();
        g.scale(this.zoom, this.zoom);
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g.setRenderingHint(RenderingHints.KEY_STROKE_CONTROL, RenderingHints.VALUE_STROKE_PURE);
        Rectangle card = this.cards.get(scene);
        if (!isWhole) {
            g.clipRect(card.x, card.y, card.width, card.height);
        }
        this.scenes.get(scene).paint(g, new SceneView(width, height, card), seconds);
        g.dispose();
        this.paintedAt[scene] = seconds;
        this.paintedWhole[scene] = isWhole;
    }

    /** Lays {@code scene} over what is shown, out from {@code card} as far as {@code share} of the menu. */
    private void spread(int[] scene, Rectangle card, double share, int width, int height) {
        int[] out = pixels(this.shown);
        int across = this.shown.getWidth();
        if (share >= 1) {
            System.arraycopy(scene, 0, out, 0, out.length);
            return;
        }
        double reach = share * (Math.hypot(width, height) + FRONT);
        IntStream.range(0, this.shown.getHeight()).parallel().forEach(y -> {
            double down = outside(y / this.zoom, card.y, card.getMaxY());
            for (int x = 0; x < across; x++) {
                double away = Math.hypot(outside(x / this.zoom, card.x, card.getMaxX()), down);
                int at = y * across + x;
                out[at] = mix(out[at], scene[at], (int) (256 * Easing.inOut((reach - away) / FRONT)));
            }
        });
    }

    private void fadeOut(double share) {
        int[] out = pixels(this.shown);
        int bare = Hud.BACKGROUND.getRGB();
        int strength = (int) (256 * share);
        IntStream.range(0, out.length).parallel().forEach(i -> out[i] = mix(out[i], bare, strength));
    }

    private void openCard(int scene) {
        int[] out = pixels(this.shown);
        int[] from = pixels(this.pictures[scene]);
        int across = this.shown.getWidth();
        double open = 1 - VEIL * (1 - this.stack.paceOf(scene));
        Rectangle card = this.cards.get(scene);
        int left = this.pixel(card.x);
        int top = this.pixel(card.y);
        int right = Math.min(across, this.pixel(card.getMaxX()));
        double[] inward = IntStream.range(left, right)
                .mapToDouble(x -> Easing.inOut(Math.min(x / this.zoom - card.x, card.getMaxX() - x / this.zoom) / WORDS_EDGE)).toArray();
        IntStream.range(top, Math.min(this.shown.getHeight(), this.pixel(card.getMaxY()))).parallel().forEach(y -> {
            double down = y / this.zoom - card.y;
            double shade = WORDS_SHADE * Easing.inOut((WORDS_FROM - card.height + down) / (WORDS_FROM - WORDS_FULL)) * Easing.inOut((card.height - down) / WORDS_EDGE);
            for (int x = left; x < right; x++) {
                int at = y * across + x;
                out[at] = mix(from[at], Hud.BACKGROUND.getRGB(), (int) (256 * (1 - open * (1 - shade * inward[x - left]))));
            }
        });
    }

    private int pixel(double at) {
        return (int) Math.round(at * this.zoom);
    }

    private static double outside(double at, double from, double to) {
        return Math.max(0, Math.max(from - at, at - to));
    }

    /** {@code from} with {@code strength} of 256 parts of {@code to}. */
    private static int mix(int from, int to, int strength) {
        int redBlue = (from & 0xFF00FF) + (((to & 0xFF00FF) - (from & 0xFF00FF)) * strength >> 8) & 0xFF00FF;
        int green = (from & 0xFF00) + (((to & 0xFF00) - (from & 0xFF00)) * strength >> 8) & 0xFF00;
        return 0xFF000000 | redBlue | green;
    }

    private static BufferedImage picture(int width, int height) {
        return new BufferedImage(Math.max(1, width), Math.max(1, height), BufferedImage.TYPE_INT_RGB);
    }

    private static int[] pixels(BufferedImage image) {
        return ((DataBufferInt) image.getRaster().getDataBuffer()).getData();
    }
}
