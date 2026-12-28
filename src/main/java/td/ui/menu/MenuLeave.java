package td.ui.menu;

import td.ui.paint.Easing;
import td.util.ThreadConfined;

import java.awt.AlphaComposite;
import java.awt.Graphics2D;
import java.awt.Rectangle;
import java.awt.RenderingHints;
import java.awt.geom.AffineTransform;
import java.awt.image.BufferedImage;
import java.util.List;
import java.util.function.Consumer;
import java.util.stream.IntStream;

/**
 * The way out of the menu into a level: the cards drift apart and are gone, the chosen one opens, and the level's place
 * comes nearer until the level itself shows through it, from the place's middle outward. It makes one picture a moment of
 * all that, the level in it, so that nothing else has to be painted meanwhile.
 */
@ThreadConfined(value = ThreadConfined.Owner.EVENT_DISPATCH_THREAD)
public final class MenuLeave {

    private static final double SECONDS = 1.7;
    private static final double SPREAD_SECONDS = 0.55;
    /** The chosen card's words go first, so that its place is seen to open. */
    private static final double CHOSEN_GONE = 0.35;
    private static final double OTHERS_GONE = 0.6;
    /** How far a card drifts from the chosen one until it is gone, in the menu's pixels. */
    private static final double DRIFT = 130;
    private static final double TITLE_RISE = 46;
    /** How much nearer the place is at the end. */
    private static final double NEARER = 1.1;
    /** The level's panels take some events to come to rest: painted sooner, one would jump as the menu is gone. */
    private static final double LEVEL_LAID_FROM = 0.4;
    private static final double LEVEL_SHOWS_FROM = 0.8;
    /** How soft the hole is through which the level shows, as a share of the menu's diagonal. */
    private static final double SOFT = 0.75;

    private final Place place;
    private final Fronts fronts;
    private final BufferedImage behind;
    private final double zoom;
    private final BufferedImage scene;
    private final BufferedImage shown;
    /** The level as far as it was painted yet. */
    private final BufferedImage level;
    /** How far it is on its way, in seconds; it waits where the level is to show until {@link #levelIsLaid}. */
    private double gone;
    /** The seconds since it began: the place goes on moving and coming nearer while the level is waited for. */
    private double lived;
    private boolean laid;

    /** The chosen level's place as the menu shows it: moved for {@code seconds}, {@code cover} of the way over the menu. */
    record Place(MenuScene scene, SceneView view, double seconds, double cover) {
    }

    /** What stands before the places: the picture of each card, the chosen one among them, and what is over the cards. */
    record Fronts(int chosen, List<Rectangle> cards, List<BufferedImage> pictures, BufferedImage title) {
    }

    /** @param behind the menu without its cards */
    MenuLeave(Place place, Fronts fronts, BufferedImage behind, double zoom) {
        this.place = place;
        this.fronts = fronts;
        this.behind = behind;
        this.zoom = zoom;
        this.scene = MenuPixels.copyOf(behind);
        this.shown = MenuPixels.copyOf(behind);
        this.level = MenuPixels.copyOf(behind);
        this.compose();
    }

    /** Has {@code painter} paint the level, or what of it has changed since. It is not seen before the next {@link #advance}. */
    public void paintLevel(Consumer<Graphics2D> painter) {
        Graphics2D g = this.level.createGraphics();
        g.scale(this.zoom, this.zoom);
        painter.accept(g);
        g.dispose();
    }

    /** Whether it is time to paint the level, so that it is there when it is to show. */
    public boolean awaitsLevel() {
        return !this.laid && this.gone >= LEVEL_LAID_FROM;
    }

    /** All of the level is painted: from now on it may show. */
    public void levelIsLaid() {
        this.laid = true;
    }

    public void advance(double seconds) {
        this.lived += seconds;
        this.gone = this.laid ? this.gone + seconds : Math.min(LEVEL_SHOWS_FROM, this.gone + seconds);
        this.compose();
    }

    /** Whether nothing of the menu is left. */
    public boolean isOver() {
        return this.gone >= SECONDS;
    }

    /** Whether the level shows through by now. */
    public boolean isOpen() {
        return this.gone > LEVEL_SHOWS_FROM;
    }

    /** Paints the moment it is at, which costs no more than a picture. */
    public void paint(Graphics2D g) {
        AffineTransform before = g.getTransform();
        g.setTransform(AffineTransform.getTranslateInstance(before.getTranslateX(), before.getTranslateY()));
        g.drawImage(this.shown, 0, 0, null);
        g.setTransform(before);
    }

    private void compose() {
        this.paintPlace();
        double cover = this.place.cover + this.gone / SPREAD_SECONDS;
        if (cover < 1) {
            System.arraycopy(MenuPixels.of(this.behind), 0, MenuPixels.of(this.shown), 0, MenuPixels.of(this.shown).length);
        }
        MenuPixels.spread(this.shown, this.scene, this.zoom, this.place.view.card(), Easing.inOut(cover));
        this.paintFronts();
        if (this.isOpen()) {
            this.openLevel();
        }
    }

    private void paintPlace() {
        Graphics2D g = this.scene.createGraphics();
        g.scale(this.zoom, this.zoom);
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g.setRenderingHint(RenderingHints.KEY_STROKE_CONTROL, RenderingHints.VALUE_STROKE_PURE);
        this.comeNearer(g);
        this.place.scene.paint(g, this.place.view, this.place.seconds + this.lived);
        g.dispose();
    }

    /** Draws round the place's middle as near as it has come. */
    private void comeNearer(Graphics2D g) {
        double near = 1 + NEARER * Math.pow(Math.min(1, this.lived / SECONDS), 2);
        double x = this.place.view.focusX();
        double y = this.place.view.focusY();
        g.translate(x - x * near, y - y * near);
        g.scale(near, near);
    }

    private void paintFronts() {
        Graphics2D g = this.shown.createGraphics();
        double left = 1 - Easing.inOut(this.gone / OTHERS_GONE);
        double drift = DRIFT * Math.pow(Math.min(1, this.gone / OTHERS_GONE), 1.6);
        Rectangle chosen = this.fronts.cards.get(this.fronts.chosen);
        for (int i = 0; i < this.fronts.cards.size(); i++) {
            if (i != this.fronts.chosen) {
                Rectangle card = this.fronts.cards.get(i);
                double x = card.getCenterX() - chosen.getCenterX();
                double y = card.getCenterY() - chosen.getCenterY();
                double away = Math.hypot(x, y);
                this.place(g, this.fronts.pictures.get(i), card.x + drift * x / away, card.y + drift * y / away, left);
            }
        }
        this.place(g, this.fronts.title, 0, -TITLE_RISE * drift / DRIFT, left);
        g.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BILINEAR);
        g.scale(this.zoom, this.zoom);
        this.comeNearer(g);
        g.scale(1 / this.zoom, 1 / this.zoom);
        this.place(g, this.fronts.pictures.get(this.fronts.chosen), chosen.x, chosen.y, 1 - Easing.inOut(this.gone / CHOSEN_GONE));
        g.dispose();
    }

    /** On a whole pixel, since a picture between two is resampled. */
    private void place(Graphics2D g, BufferedImage picture, double x, double y, double strength) {
        if (strength > 0) {
            g.setComposite(AlphaComposite.SrcOver.derive((float) strength));
            g.drawImage(picture, (int) Math.round(x * this.zoom), (int) Math.round(y * this.zoom), null);
        }
    }

    /** Lets the level show through a soft hole round the place's middle, which takes all of the menu in the end. */
    private void openLevel() {
        int[] out = MenuPixels.of(this.shown);
        int[] from = MenuPixels.of(this.level);
        int across = this.shown.getWidth();
        double whole = Math.hypot(across, this.shown.getHeight());
        double soft = whole * SOFT;
        double reach = Easing.inOut(LEVEL_SHOWS_FROM, SECONDS, this.gone) * (whole + soft);
        double middleX = this.place.view.focusX() * this.zoom;
        double middleY = this.place.view.focusY() * this.zoom;
        IntStream.range(0, this.shown.getHeight()).parallel().forEach(y -> {
            double down = (y - middleY) * (y - middleY);
            for (int x = 0; x < across; x++) {
                double away = Math.sqrt((x - middleX) * (x - middleX) + down);
                int at = y * across + x;
                out[at] = MenuPixels.mix(out[at], from[at], (int) (256 * Easing.inOut((reach - away) / soft)));
            }
        });
    }
}
