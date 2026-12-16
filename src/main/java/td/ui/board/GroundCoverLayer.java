package td.ui.board;

import td.board.BoardMood;
import td.ui.render.TowerShadowDraw;
import td.ui.render.ZoneDraw;
import td.ui.render.ZonePatchDraw;
import td.ui.tower.TowerGroundPainter;
import td.ui.tower.ZonePainter;
import td.util.ThreadConfined;

import java.awt.Graphics2D;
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
 * The ground with a boss's dark and the towers' {@link GroundCover} laid on it, kept until any of them changes. It is laid
 * whole at once, or a strip in each paint while another ground is shown. A change of the cover lays anew only the part of
 * the picture it touches, so a tower that rises costs one shadow and a jam that shortens its range one field. It is kept
 * because a translucent picture as large as the fields together, laid every frame, costs more than the rest of the ground.
 */
@ThreadConfined(value = ThreadConfined.Owner.EVENT_DISPATCH_THREAD)
final class GroundCoverLayer {

    /** Device pixels round a shadow's or a disc's box that its picture may still touch: its padding and its rounding to a pixel. */
    private static final int MARGIN = 4;
    /** How many strips a ground is laid in where it may take some paints. */
    private static final int STRIPS = 6;

    private final KeptDarks darks;
    private final ZonePainter zones;
    private Optional<Laid> laid = Optional.empty();

    /** Its dark comes from {@code darks} and its fields are painted by {@code zones}. */
    GroundCoverLayer(KeptDarks darks, ZonePainter zones) {
        this.darks = darks;
        this.zones = zones;
    }

    /** What lies on the ground in its picture: the towers' cover, over what a boss's fight has made of it. */
    private record Laying(GroundCover cover, BoardMood mood) {
    }

    /** The ground of {@code layout} with {@code laying} on it, in the first {@code strips} of its picture. */
    private record Laid(GroundPainter.Layout layout, Laying laying, BufferedImage image, int strips) {

        boolean isOf(GroundPainter.Layout other, BoardMood mood) {
            return this.layout.equals(other) && this.laying.mood().equals(mood);
        }

        boolean isWhole() {
            return this.strips == STRIPS;
        }
    }

    /** Whether the ground it keeps, or is laying, is {@code layout} in {@code mood}. */
    boolean isOf(GroundPainter.Layout layout, BoardMood mood) {
        return this.laid.filter(kept -> kept.isOf(layout, mood)).isPresent();
    }

    /** Does one step more toward {@code scene} in {@code mood}, if one is left; whether it is whole. */
    boolean layOn(GroundMoods.Scene scene, BoardMood mood) {
        Laid begun = this.laid.filter(kept -> kept.isOf(scene.layout(), mood)).orElseGet(() ->
                new Laid(scene.layout(), new Laying(scene.cover(), mood), this.imageFor(scene), 0));
        if (begun.isWhole()) {
            return true;
        }
        this.laid = Optional.of(begun);
        if (this.darks.of(scene.layout(), mood).workOn()) {
            int height = begun.image().getHeight();
            int top = height * begun.strips() / STRIPS;
            int bottom = height * (begun.strips() + 1) / STRIPS;
            this.lay(scene, begun.laying(), begun.image(), Optional.of(new Rectangle(0, top, begun.image().getWidth(), bottom - top)));
            this.laid = Optional.of(new Laid(begun.layout(), begun.laying(), begun.image(), begun.strips() + 1));
        }
        return false;
    }

    /** {@code scene} in {@code mood}, laid at once where it is not kept. */
    BufferedImage over(GroundMoods.Scene scene, BoardMood mood) {
        Laying laying = new Laying(scene.cover(), mood);
        Optional<Laid> same = this.laid.filter(kept -> kept.isOf(scene.layout(), mood) && kept.isWhole());
        if (same.filter(kept -> kept.laying().equals(laying)).isEmpty()) {
            BufferedImage image = this.imageFor(scene);
            this.lay(scene, laying, image, same.flatMap(kept -> changed(kept.laying().cover(), scene.cover(), scene.layout())));
            this.laid = Optional.of(new Laid(scene.layout(), laying, image, STRIPS));
        }
        return this.laid.map(Laid::image).orElseThrow();
    }

    /** The image it has, if that is as large as {@code scene}, else a new one. */
    private BufferedImage imageFor(GroundMoods.Scene scene) {
        int width = scene.bare().image().getWidth();
        int height = scene.bare().image().getHeight();
        return this.laid.map(Laid::image).filter(kept -> kept.getWidth() == width && kept.getHeight() == height)
                .orElseGet(() -> scene.configuration().createCompatibleImage(width, height));
    }

    /** Lays {@code laying} on the bare ground of {@code scene}, in {@code image} within {@code part}, or over all of it when there is none. */
    private void lay(GroundMoods.Scene scene, Laying laying, BufferedImage image, Optional<Rectangle> part) {
        GroundPainter.Layout layout = scene.layout();
        Graphics2D g2 = image.createGraphics();
        try {
            part.ifPresent(g2::clip);
            g2.drawImage(scene.bare().image(), 0, 0, null);
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g2.setRenderingHint(RenderingHints.KEY_ALPHA_INTERPOLATION, RenderingHints.VALUE_ALPHA_INTERPOLATION_QUALITY);
            g2.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BILINEAR);
            g2.scale(layout.zoomX(), layout.zoomY());
            GroundDark.lay(g2, layout, this.darks.of(layout, laying.mood()));
            WallPainter.paintInDark(g2, layout, laying.mood().darkness().share());
            for (TowerShadowDraw shadow : laying.cover().shadows()) {
                if (part.map(deviceBox(shadow, layout)::intersects).orElse(true)) {
                    TowerGroundPainter.paintSettledShadow(g2, shadow, layout.scale(), scene.light());
                }
            }
            for (ZonePatchDraw field : laying.cover().fields()) {
                this.zones.paintPatch(g2, field, layout.scale());
            }
        } finally {
            g2.dispose();
        }
    }

    /**
     * The box, in device pixels, of all that went from {@code before} or came in {@code now}; none when only an order
     * changed, which only a whole laying keeps true, since where shadows overlap the later lies over the earlier.
     */
    private static Optional<Rectangle> changed(GroundCover before, GroundCover now, GroundPainter.Layout layout) {
        return Stream.concat(
                cameOrWent(before.shadows(), now.shadows()).map(shadow -> deviceBox(shadow, layout)),
                cameOrWent(before.fieldDiscs(), now.fieldDiscs()).map(disc -> deviceBox(disc.disc(), layout)))
                .reduce(Rectangle::union);
    }

    private static <T> Stream<T> cameOrWent(List<T> before, List<T> now) {
        Set<T> was = new HashSet<>(before);
        Set<T> is = new HashSet<>(now);
        return Stream.concat(before.stream().filter(one -> !is.contains(one)), now.stream().filter(one -> !was.contains(one)));
    }

    private static Rectangle deviceBox(TowerShadowDraw shadow, GroundPainter.Layout layout) {
        return deviceBox(TowerGroundPainter.settledShadowBounds(shadow, layout.scale()), layout);
    }

    private static Rectangle deviceBox(ZoneDraw disc, GroundPainter.Layout layout) {
        float radius = disc.radius();
        return deviceBox(new Rectangle2D.Float(disc.centerX() - radius, disc.centerY() - radius, radius * 2, radius * 2), layout);
    }

    private static Rectangle deviceBox(Rectangle2D box, GroundPainter.Layout layout) {
        int left = (int) Math.floor(box.getMinX() * layout.zoomX()) - MARGIN;
        int top = (int) Math.floor(box.getMinY() * layout.zoomY()) - MARGIN;
        int right = (int) Math.ceil(box.getMaxX() * layout.zoomX()) + MARGIN;
        int bottom = (int) Math.ceil(box.getMaxY() * layout.zoomY()) + MARGIN;
        return new Rectangle(left, top, right - left, bottom - top);
    }
}
