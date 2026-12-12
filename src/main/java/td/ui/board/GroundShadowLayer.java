package td.ui.board;

import td.board.BoardMood;
import td.ui.paint.SceneLight;
import td.ui.render.TowerShadowDraw;
import td.ui.tower.TowerGroundPainter;
import td.util.ThreadConfined;

import java.awt.Graphics2D;
import java.awt.GraphicsConfiguration;
import java.awt.Rectangle;
import java.awt.RenderingHints;
import java.awt.geom.Rectangle2D;
import java.awt.image.BufferedImage;
import java.util.HashSet;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.stream.Stream;

/**
 * The ground with a boss's dark and the settled towers' shadows laid on it, kept until any of them changes. A change of
 * the shadows lays anew only the part of the picture those that came or went cover, so a light lit over a few towers
 * costs a few shadows, not the board's.
 */
@ThreadConfined(value = ThreadConfined.Owner.EVENT_DISPATCH_THREAD)
final class GroundShadowLayer {

    /** Device pixels round a shadow's box that its picture may still touch: its padding and its rounding to a pixel. */
    private static final int MARGIN = 4;

    private Optional<Laid> laid = Optional.empty();

    /** The ground of {@code layout} with {@code laying} on it, and its dark worked out for both. */
    private record Laid(GroundPainter.Layout layout, GroundPainter.Laying laying, GroundDark.Dark dark, BufferedImage image) {

        boolean isOf(GroundPainter.Layout other, BoardMood mood) {
            return this.layout.equals(other) && this.laying.mood().equals(mood);
        }
    }

    /** Whether the ground it keeps is {@code layout} in {@code mood}. */
    boolean keeps(GroundPainter.Layout layout, BoardMood mood) {
        return this.laid.filter(kept -> kept.isOf(layout, mood)).isPresent();
    }

    /** {@code ground}, the bare picture of {@code layout}, with {@code laying} on it in {@code light}. */
    BufferedImage over(BufferedImage ground, GroundPainter.Layout layout, GroundPainter.Laying laying, SceneLight light,
                       GraphicsConfiguration configuration) {
        Optional<Laid> same = this.laid.filter(kept -> kept.isOf(layout, laying.mood()));
        return same.filter(kept -> kept.laying().equals(laying)).map(Laid::image)
                .orElseGet(() -> this.lay(ground, layout, laying, light, configuration,
                        same.flatMap(kept -> changed(kept.laying().shadows(), laying.shadows(), layout))));
    }

    /** Lays {@code laying} on {@code ground} within {@code part} of the kept picture, or over all of a new one. */
    private BufferedImage lay(BufferedImage ground, GroundPainter.Layout layout, GroundPainter.Laying laying,
                              SceneLight light, GraphicsConfiguration configuration, Optional<Rectangle> part) {
        BufferedImage image = this.laid.map(Laid::image)
                .filter(kept -> kept.getWidth() == ground.getWidth() && kept.getHeight() == ground.getHeight())
                .orElseGet(() -> configuration.createCompatibleImage(ground.getWidth(), ground.getHeight()));
        GroundDark.Dark dark = this.laid.filter(kept -> kept.isOf(layout, laying.mood())).map(Laid::dark)
                .orElseGet(() -> GroundDark.Dark.of(layout, laying.mood()));
        Graphics2D g2 = image.createGraphics();
        try {
            part.ifPresent(g2::clip);
            g2.drawImage(ground, 0, 0, null);
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g2.setRenderingHint(RenderingHints.KEY_ALPHA_INTERPOLATION, RenderingHints.VALUE_ALPHA_INTERPOLATION_QUALITY);
            g2.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BILINEAR);
            g2.scale(layout.zoomX(), layout.zoomY());
            GroundDark.lay(g2, layout, dark);
            WallPainter.paintInDark(g2, layout, laying.mood().darkness().share());
            for (TowerShadowDraw shadow : laying.shadows()) {
                if (part.map(within -> within.intersects(deviceBox(shadow, layout))).orElse(true)) {
                    TowerGroundPainter.paintSettledShadow(g2, shadow, layout.scale(), light);
                }
            }
        } finally {
            g2.dispose();
        }
        this.laid = Optional.of(new Laid(layout, laying, dark, image));
        return image;
    }

    /**
     * The device pixels the shadows that went from {@code before} or came in {@code now} cover; empty when only their
     * order changed, which only a whole laying keeps true, since where shadows overlap the later lies over the earlier.
     */
    private static Optional<Rectangle> changed(List<TowerShadowDraw> before, List<TowerShadowDraw> now,
                                               GroundPainter.Layout layout) {
        Set<TowerShadowDraw> was = new HashSet<>(before);
        Set<TowerShadowDraw> is = new HashSet<>(now);
        return Stream.concat(before.stream().filter(shadow -> !is.contains(shadow)),
                        now.stream().filter(shadow -> !was.contains(shadow)))
                .map(shadow -> deviceBox(shadow, layout)).reduce(Rectangle::union);
    }

    private static Rectangle deviceBox(TowerShadowDraw shadow, GroundPainter.Layout layout) {
        Rectangle2D box = TowerGroundPainter.settledShadowBounds(shadow, layout.scale());
        int left = (int) Math.floor(box.getMinX() * layout.zoomX()) - MARGIN;
        int top = (int) Math.floor(box.getMinY() * layout.zoomY()) - MARGIN;
        int right = (int) Math.ceil(box.getMaxX() * layout.zoomX()) + MARGIN;
        int bottom = (int) Math.ceil(box.getMaxY() * layout.zoomY()) + MARGIN;
        return new Rectangle(left, top, right - left, bottom - top);
    }
}
