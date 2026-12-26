package td.ui.menu;

import td.ui.paint.Easing;
import td.ui.paint.Hud;
import td.util.ThreadConfined;

import java.awt.Graphics2D;
import java.awt.Rectangle;
import java.awt.RenderingHints;
import java.awt.geom.AffineTransform;
import java.awt.image.BufferedImage;
import java.util.Arrays;
import java.util.List;
import java.util.Optional;
import java.util.OptionalInt;
import java.util.function.Consumer;
import java.util.function.ObjIntConsumer;
import java.util.stream.IntStream;

/**
 * What lies behind the menu's text: in each card its level's scene, standing still, and over all the rest the scene of the
 * card under the pointer, which spreads out of that card. Both are one picture of one scene, so no seam shows between.
 */
@ThreadConfined(value = ThreadConfined.Owner.EVENT_DISPATCH_THREAD)
public final class MenuBackdrop {

    /** How far a card's scene is dimmed while the pointer is elsewhere. */
    private static final double VEIL = 0.38;
    /** How dark a scene is under a card's words. It thins to nothing before the card's edge, where the scene runs on. */
    private static final double WORDS_SHADE = 0.74;
    /** How far over the card's foot, where the words stand, the shade begins and is whole, in the menu's pixels. */
    private static final double WORDS_FROM = 178;
    private static final double WORDS_FULL = 133;
    private static final double WORDS_EDGE = 16;

    private static final double HALF = 0.5;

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
        this.cards = List.of();
    }

    /** Whether nothing will move until the pointer does. */
    public boolean isStill() {
        return this.stack.isStill();
    }

    /** How far card {@code card} is lit up by the pointer, 0 to 1. */
    public double litShare(int card) {
        return this.stack.paceOf(card);
    }

    /** Whether the place of card {@code card} is the one that moves. */
    public boolean isAwake(int card) {
        return this.stack.paceOf(card) > HALF;
    }

    /** How many times what is loud in the place of card {@code card} has happened so far. */
    public long beatsOf(int card) {
        return this.scenes.get(card).beatsBy(this.stack.secondsOf(card));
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
        this.layScenes(width, height);
        this.openCards(width, height);
        AffineTransform before = g.getTransform();
        // Pixel on pixel: a picture drawn through a scale is resampled, even at a scale of one.
        g.setTransform(AffineTransform.getTranslateInstance(before.getTranslateX(), before.getTranslateY()));
        g.drawImage(this.shown, 0, 0, null);
        g.setTransform(before);
    }

    /**
     * The way out of the menu into the level of card {@code card}, from how the menu looks now; none where it was not
     * painted yet or has no room for cards.
     *
     * @param front paints what stands on the card of that index, the card's corner at the origin
     * @param title paints what stands over the cards
     */
    public Optional<MenuLeave> leaveInto(int card, ObjIntConsumer<Graphics2D> front, Consumer<Graphics2D> title) {
        if (this.cards.isEmpty()) {
            return Optional.empty();
        }
        int width = (int) Math.round(this.shown.getWidth() / this.zoom);
        int height = (int) Math.round(this.shown.getHeight() / this.zoom);
        this.layScenes(width, height);
        BufferedImage behind = MenuPixels.copyOf(this.shown);
        this.openCards(width, height);
        List<BufferedImage> pictures = IntStream.range(0, this.cards.size()).mapToObj(i -> this.cardWith(front, i)).toList();
        BufferedImage over = MenuPixels.picture(this.shown.getWidth(), this.pixel(this.cards.getFirst().y), BufferedImage.TYPE_INT_ARGB);
        Graphics2D g = over.createGraphics();
        g.scale(this.zoom, this.zoom);
        title.accept(g);
        g.dispose();
        return Optional.of(new MenuLeave(new MenuLeave.Place(this.scenes.get(card), new SceneView(width, height, this.cards.get(card)),
                this.stack.secondsOf(card), this.stack.coverOf(card)), new MenuLeave.Fronts(card, this.cards, pictures, over), behind, this.zoom));
    }

    /** What card {@code index} shows: its scene and what stands on it. */
    private BufferedImage cardWith(ObjIntConsumer<Graphics2D> front, int index) {
        Rectangle card = this.cards.get(index);
        BufferedImage whole = picture(this.pixel(card.width), this.pixel(card.height));
        Graphics2D g = whole.createGraphics();
        g.drawImage(this.shown, -this.pixel(card.x), -this.pixel(card.y), null);
        g.scale(this.zoom, this.zoom);
        front.accept(g, index);
        g.dispose();
        return whole;
    }

    private void layScenes(int width, int height) {
        int[] out = MenuPixels.of(this.shown);
        Arrays.fill(out, Hud.BACKGROUND.getRGB());
        for (SceneStack.Layer layer : this.stack.layers()) {
            if (layer.scene().isPresent()) {
                int scene = layer.scene().getAsInt();
                this.refresh(scene, true, width, height);
                MenuPixels.spread(this.shown, this.pictures[scene], this.zoom, this.cards.get(scene), layer.spread());
            } else if (layer.spread() < 1) {
                this.fadeOut(layer.spread());
            } else {
                Arrays.fill(out, Hud.BACKGROUND.getRGB());
            }
        }
    }

    private void openCards(int width, int height) {
        for (int i = 0; i < this.scenes.size(); i++) {
            this.refresh(i, false, width, height);
            this.openCard(i);
        }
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

    private void fadeOut(double share) {
        int[] out = MenuPixels.of(this.shown);
        int bare = Hud.BACKGROUND.getRGB();
        int strength = (int) (256 * share);
        IntStream.range(0, out.length).parallel().forEach(i -> out[i] = MenuPixels.mix(out[i], bare, strength));
    }

    private void openCard(int scene) {
        int[] out = MenuPixels.of(this.shown);
        int[] from = MenuPixels.of(this.pictures[scene]);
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
                out[at] = MenuPixels.mix(from[at], Hud.BACKGROUND.getRGB(), (int) (256 * (1 - open * (1 - shade * inward[x - left]))));
            }
        });
    }

    private int pixel(double at) {
        return (int) Math.round(at * this.zoom);
    }

    private static BufferedImage picture(int width, int height) {
        return MenuPixels.picture(width, height, BufferedImage.TYPE_INT_RGB);
    }
}
