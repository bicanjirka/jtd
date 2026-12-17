package td.ui.tower;

import td.path.Vec2;
import td.ui.paint.ColorAlpha;
import td.ui.paint.KeptPictures;
import td.ui.paint.Noise;
import td.util.ThreadConfined;

import java.awt.AlphaComposite;
import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.Rectangle;
import java.awt.Shape;
import java.awt.geom.AffineTransform;
import java.awt.geom.Area;
import java.awt.geom.Ellipse2D;
import java.awt.geom.Path2D;
import java.awt.geom.Rectangle2D;
import java.awt.image.BufferedImage;
import java.util.List;
import java.util.function.Consumer;

/**
 * The rolling puffs of a Nuke's mushroom, each in three flat tones. One of the cap's is born in the cloud's middle, comes
 * up hot at its crown, goes out and down over the dome, cooling, and curls in under the rim, where it is gone; the next is
 * already on its way. At the end the cap comes apart into a few large dark pieces, which drift off, draw together and thin
 * out, the lower ones first.
 */
final class NukeCloudArt {

    private static final int PUFFS = 27;
    /**
     * The way of a puff, at even shares of its life: how far out from the cloud's middle and how large, in cap widths;
     * how far above the middle, in cap thicknesses; and how high it counts for its tone, from the cap's foot to its crown.
     */
    private static final double[][] WAY = {
            {0, 0, 0.1, 1}, {0.08, 0.28, 0.78, 1}, {0.29, 0.34, 0.57, 0.82}, {0.55, 0.36, 0.21, 0.5},
            {0.8, 0.355, -0.17, 0.2}, {0.75, 0.3, -0.48, 0.08}, {0.26, 0.2, -0.72, 0}};
    /** How far round to its back the cloud has puffs: those further round would be hidden by the ones before them. */
    private static final double BACK = 0.42;
    /** How many times a puff goes its way in one blast, most of it early. */
    private static final double TURNS = 1.25;
    /** How deep the cloud is against how far its puffs go out: the board is seen from above. */
    private static final double DEPTH = 0.63;
    /** The pieces the cap comes apart in, and how near a puff must be to one to go with it alone. */
    private static final List<Piece> PIECES = List.of(
            new Piece(new Vec2(-0.28, 0.5), new Vec2(-0.4, 0.5), 0),
            new Piece(new Vec2(0.36, 0.5), new Vec2(0.5, 0.6), 0.02),
            new Piece(new Vec2(-0.72, -0.05), new Vec2(-0.8, 0.15), 0.04),
            new Piece(new Vec2(0.74, -0.1), new Vec2(0.95, 0.05), 0.05),
            new Piece(new Vec2(0.02, -0.65), new Vec2(0.15, 0.05), 0.06));
    private static final double TOGETHER = 0.03;
    /** How much closer a piece's puffs draw together as it dies, and how much smaller they get. */
    private static final double DRAWS_IN = 0.5;
    private static final double SHRINKS = 0.32;
    /** How far the cloud with its drifting pieces reaches from the cap's middle, in cap widths. */
    private static final double REACH = 2.3;
    private static final KeptPictures.Part<Layer> KEPT = KeptPictures.Part.of(_ -> new Layer());
    /** The puffs the stem's fire climbs in, and how many times one goes up it in one blast. */
    private static final int CLIMBING = 10;
    private static final double CLIMBS = 1.6;

    /** One puff of radius 1, up and down flattened: all of it, its body lit up and to the left, the light on its top. */
    private static final Area WHOLE = new Area(new Ellipse2D.Double(-1, -0.9, 2, 1.8));
    private static final Area BODY = cut(WHOLE, new Ellipse2D.Double(-1.18, -1.2, 2.1, 1.85), true);
    private static final Area CREST = cut(WHOLE, new Ellipse2D.Double(-1.05, -1.25, 1.7, 1.25), true);
    /** What of each tone the next leaves to be seen, and a little under it: filling less than all of it costs less. */
    private static final Shape SHADED = new Path2D.Double(cut(WHOLE, new Ellipse2D.Double(-1.14, -1.16, 2.02, 1.77), false));
    private static final Shape LIT = new Path2D.Double(cut(BODY, new Ellipse2D.Double(-1.01, -1.21, 1.62, 1.17), false));
    private static final Shape TOP = new Path2D.Double(CREST);

    private final Graphics2D g;
    private final NukeGrowth growth;
    private final int seed;

    NukeCloudArt(Graphics2D g, NukeGrowth growth, int seed) {
        this.g = g;
        this.growth = growth;
        this.seed = seed;
    }

    /**
     * The cap. While it thins out it is painted on a layer of its own, each puff in place of what it covers there: one
     * half gone would otherwise show the next through it.
     */
    void cap() {
        if (this.growth.thinned(0) >= 1) {
            this.puffs();
            return;
        }
        double reach = this.growth.capWidth() * REACH;
        KeptPictures.current().part(KEPT).paint(this.g, new Rectangle2D.Double(this.growth.lean() - reach,
                -this.growth.capHeight() - reach * 0.8, reach * 2, reach * 1.6), layer -> new NukeCloudArt(layer, this.growth, this.seed).puffs());
    }

    /** The cap's puffs round its middle: the youngest, at its crown, before those lower on the dome. */
    private void puffs() {
        double first = Noise.of(this.seed, 3) + TURNS * this.growth.rolled();
        int youngest = (int) Math.ceil(PUFFS * (1 - (first - Math.floor(first)))) % PUFFS;
        for (int i = 0; i < PUFFS; i++) {
            int number = (youngest + i) % PUFFS;
            double way = first + (double) number / PUFFS;
            this.rolling(number + (int) Math.floor(way) * PUFFS, way - Math.floor(way));
        }
        this.collar();
    }

    /** The {@code number}th puff the cap has had, {@code share} of its way gone. */
    private void rolling(int number, double share) {
        NukeGrowth w = this.growth;
        // Turning by the golden ratio, puffs one after another never come up on the same side.
        double round = number * 0.618034 + Noise.of(this.seed, 5);
        double angle = -BACK + (Math.PI + 2 * BACK) * (round - Math.floor(round));
        double size = along(share, 1) * (0.86 + 0.3 * Noise.of(this.seed, number + 20));
        double out = along(share, 0);
        double x = Math.cos(angle) * out;
        double y = -along(share, 2) + Math.sin(angle) * out * DEPTH;
        this.placed(x * w.gathered(), y * w.gathered(), size * w.gathered(), along(share, 3), 1 - share);
    }

    /** The two puffs the stem flares into, over the rim's, which curl in behind them. */
    private void collar() {
        double there = 0.32 * this.growth.gathered() * this.growth.stemmed();
        this.placed(-0.24, 0.62, there, 0.08, 0.5);
        this.placed(0.24, 0.62, there, 0.08, 0.5);
    }

    /**
     * A puff of the cap at {@code x} cap widths and {@code y} cap thicknesses from its middle, gone with the pieces it is
     * near as the cap comes apart.
     */
    private void placed(double x, double y, double size, double height, double fresh) {
        NukeGrowth w = this.growth;
        double parted = w.parted();
        double near = 0;
        double dx = 0;
        double dy = 0;
        double left = 0;
        for (Piece piece : PIECES) {
            double weight = piece.hold(x, y);
            near += weight;
            dx += weight * (piece.drift().x() - (x - piece.middle().x()) * DRAWS_IN);
            dy += weight * (piece.drift().y() - (y - piece.middle().y()) * DRAWS_IN);
            left += weight * w.thinned(piece.late());
        }
        this.puff(w.lean() + (x + dx / near * parted) * w.capWidth(), -w.capHeight() + (y + dy / near * parted) * w.capThickness(),
                size * w.capWidth() * (1 - SHRINKS * parted), height, fresh, left / near);
    }

    /** The puffs going up the stem, seen at its sides, from {@code foot} above the ground to the cap. */
    void climbing(double foot) {
        NukeGrowth w = this.growth;
        double wide = w.stem() * 0.85;
        double left = Math.min(1, 1.5 * (1 - w.swallowed()));
        double top = w.capHeight() - w.capThickness() * 0.3;
        for (int i = 0; i < CLIMBING; i++) {
            double way = (double) i / CLIMBING + CLIMBS * w.rolled();
            double share = way - Math.floor(way);
            int side = i % 2 == 0 ? -1 : 1;
            double half = wide * (0.62 - 0.36 * Math.sin(Math.PI * Math.min(1, share * 1.25)));
            double r = wide * (0.5 - 0.14 * share) * Math.min(1, Math.min(share, 1 - share) * 5);
            this.puff(w.lean() * share * share + side * half, -foot - (top - foot) * share, r * 1.25 * left, 0.05 + 0.1 * share, 0.6, w.stemLeft());
        }
    }

    /**
     * One puff {@code r} large round {@code x, y}: all of it in shadow, its lit body, a dome of light on its top. How
     * high and how {@code fresh} it is sets its {@link NukeGrowth#tone tone}.
     */
    private void puff(double x, double y, double r, double height, double fresh, double alpha) {
        if (r <= 0.3 || alpha <= 0.01) {
            return;
        }
        Color body = this.growth.tone(height, fresh);
        AffineTransform cloud = this.g.getTransform();
        this.g.translate(x, y);
        this.g.scale(r, r);
        this.fill(SHADED, this.growth.shade(body), alpha);
        this.fill(LIT, body, alpha);
        this.fill(TOP, this.growth.light(body, height), alpha);
        this.g.setTransform(cloud);
    }

    private void fill(Shape shape, Color color, double alpha) {
        this.g.setColor(ColorAlpha.faded(color, alpha));
        this.g.fill(shape);
    }

    /** What {@link #WAY} says in {@code column} at {@code share} of it, on a smooth curve through its rows. */
    private static double along(double share, int column) {
        double at = share * (WAY.length - 1);
        int from = Math.min((int) at, WAY.length - 2);
        double t = at - from;
        double before = WAY[Math.max(0, from - 1)][column];
        double a = WAY[from][column];
        double b = WAY[from + 1][column];
        double after = WAY[Math.min(WAY.length - 1, from + 2)][column];
        return a + 0.5 * t * (b - before + t * (2 * before - 5 * a + 4 * b - after + t * (3 * (a - b) + after - before)));
    }

    /** What of {@code shape} lies within {@code light}, or without it. */
    private static Area cut(Area shape, Ellipse2D light, boolean within) {
        Area left = new Area(shape);
        if (within) {
            left.intersect(new Area(light));
        } else {
            left.subtract(new Area(light));
        }
        return left;
    }

    /**
     * One of the pieces the cap comes apart in: its middle from the cap's and how far it drifts, in cap widths and
     * thicknesses, and how late it thins out.
     */
    private record Piece(Vec2 middle, Vec2 drift, double late) {

        /** How strongly it holds a puff at {@code atX, atY}, against the other pieces. */
        double hold(double atX, double atY) {
            double dx = atX - this.middle.x();
            double dy = (atY - this.middle.y()) * 0.7;
            return Math.exp(-(dx * dx + dy * dy) / TOGETHER);
        }
    }

    /** One painter's empty picture to paint a cloud on before it goes on the board; as large as the largest so far. */
    @ThreadConfined(value = ThreadConfined.Owner.ENCLOSING)
    private static final class Layer {

        private BufferedImage picture = new BufferedImage(1, 1, BufferedImage.TYPE_INT_ARGB_PRE);

        /** Runs {@code painting}, which stays in {@code reach} of {@code g2}'s own space, on this layer, then lays it on {@code g2}. */
        void paint(Graphics2D g2, Rectangle2D reach, Consumer<Graphics2D> painting) {
            AffineTransform board = g2.getTransform();
            Rectangle held = board.createTransformedShape(reach).getBounds();
            if (held.width > this.picture.getWidth() || held.height > this.picture.getHeight()) {
                this.picture = new BufferedImage(Math.max(held.width, this.picture.getWidth()),
                        Math.max(held.height, this.picture.getHeight()), BufferedImage.TYPE_INT_ARGB_PRE);
            }
            Graphics2D layer = this.picture.createGraphics();
            layer.setComposite(AlphaComposite.Clear);
            layer.fillRect(0, 0, held.width, held.height);
            layer.setComposite(AlphaComposite.Src);
            layer.setRenderingHints(g2.getRenderingHints());
            layer.translate(-held.x, -held.y);
            layer.transform(board);
            painting.accept(layer);
            layer.dispose();
            g2.setTransform(new AffineTransform());
            g2.drawImage(this.picture, held.x, held.y, held.x + held.width, held.y + held.height, 0, 0, held.width, held.height, null);
            g2.setTransform(board);
        }
    }
}
