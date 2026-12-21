package td.ui.tower;

import td.ui.paint.StillPictures;
import td.ui.render.FlameDraw;

import java.awt.Graphics2D;
import java.awt.Shape;
import java.awt.geom.Arc2D;
import java.awt.geom.Ellipse2D;
import java.awt.geom.Path2D;
import java.awt.geom.Rectangle2D;
import java.util.ArrayList;
import java.util.List;

/**
 * The Scorchers' flame. Every stream of the frame is painted in one pass, layer by layer, so streams that cross burn as
 * one flame: a layer is filled once as the union of every stream's, and where fires of two colours meet, the colour flows
 * from one to the other inside that one silhouette ({@link FlameBlend}). Each fire fills its true cone in a shape of its
 * own ({@link FlameShapes}); the bands its nodes give it burn over it at their true widths out to its reach, the middle
 * gold and then blue, the core always the palest. It is painted anew in every frame it burns in, and kept as a picture only
 * while the game stands still; the enemies burning in it are enemies' draws of their own.
 */
final class FlameArt {

    /** A stream shorter than this is not drawn. */
    private static final double LEAST_CELLS = 0.03;
    private static final FlameDraw.Fire[] FIRES = FlameDraw.Fire.values();
    private static final FlameTones.Layer[] LAYERS = FlameTones.Layer.values();
    /** How opaque each layer is: the lane shows a little through the cone, never through what burns hot. */
    private static final float[] ALPHA = {0.8f, 0.86f, 0.9f, 0.94f, 0.94f, 0.97f};
    private static final double NOZZLE_GLOW_CELLS = 0.14;
    private static final double NOZZLE_GLOW_ALPHA = 0.5;
    private static final int SPARKS = 5;
    /** How far its shapes may reach past a wedge's front and sides, as shares of it, and what is thrown off past both, in cells. */
    private static final double FRONT_OVERSHOOTS = 1.1;
    private static final double SIDES_OVERSHOOT = 1.35;
    private static final double THROWN_OFF_CELLS = 0.3;

    private FlameArt() {
    }

    static void paint(Graphics2D g2, FlameDraw flame) {
        flame.neck().ifPresentOrElse(neck -> {
            Ellipse2D round = new Ellipse2D.Float(neck.x() - neck.radius(), neck.y() - neck.radius(), neck.radius() * 2,
                    neck.radius() * 2);
            StillPictures.paint(g2, flame, round::getBounds2D, g -> {
                Shape clip = g.getClip();
                g.clip(round);
                burn(g, flame);
                g.setClip(clip);
            });
        }, () -> StillPictures.paint(g2, flame, () -> reach(flame), g -> burn(g, flame)));
    }

    /** The part of the board any of it may lie on: its streams' wedges, with what their tongues and sparks overshoot. */
    private static Rectangle2D reach(FlameDraw flame) {
        Rectangle2D.Double all = null;
        for (FlameDraw.Stream s : flame.streams()) {
            FlameWedge w = FlameWedge.of(s, flame.cellPixels());
            double out = w.at(FRONT_OVERSHOOTS);
            double half = Math.min(Math.PI, w.half() * SIDES_OVERSHOOT);
            Rectangle2D wedge = new Arc2D.Double(w.x() - out, w.y() - out, out * 2, out * 2, -Math.toDegrees(w.heading() + half),
                    Math.toDegrees(half * 2), Arc2D.PIE).getBounds2D();
            if (all == null) {
                all = new Rectangle2D.Double();
                all.setRect(wedge);
            } else {
                all.add(wedge);
            }
        }
        double room = THROWN_OFF_CELLS * flame.cellPixels();
        for (FlameDraw.Stream s : flame.streams()) {
            room = Math.max(room, THROWN_OFF_CELLS * flame.cellPixels() + Math.hypot(s.liftX(), s.liftY()));
        }
        return all == null ? new Rectangle2D.Double() : new Rectangle2D.Double(all.x - room, all.y - room, all.width + room * 2, all.height + room * 2);
    }

    private static void burn(Graphics2D g2, FlameDraw flame) {
        double t = flame.seconds();
        List<FlameDraw.Stream> streams = new ArrayList<>();
        List<FlameWedge> wedges = new ArrayList<>();
        for (FlameDraw.Stream s : flame.streams()) {
            FlameWedge w = FlameWedge.of(s, flame.cellPixels());
            if (w.length() > LEAST_CELLS * w.cell() && w.weight() > 0) {
                streams.add(s);
                wedges.add(w);
            }
        }
        // Streams that meet no other fire are filled flat, each fire's as one; those that do, all as one in flowing colour.
        boolean[] mixes = mixing(streams, wedges);
        Path2D.Double[][] alone = new Path2D.Double[FIRES.length][];
        Path2D.Double[] mixed = null;
        List<FlameWedge> mixedWedges = new ArrayList<>();
        List<FlameDraw.Fire> mixedFires = new ArrayList<>();
        for (int i = 0; i < streams.size(); i++) {
            FlameDraw.Stream s = streams.get(i);
            int fire = s.fire().ordinal();
            if (mixes[i]) {
                mixed = mixed == null ? layers() : mixed;
                mixedWedges.add(wedges.get(i));
                mixedFires.add(s.fire());
                shape(mixed, s, wedges.get(i), t);
            } else {
                alone[fire] = alone[fire] == null ? layers() : alone[fire];
                shape(alone[fire], s, wedges.get(i), t);
            }
        }
        FlameBlend blend = mixed == null ? null : FlameBlend.of(mixedWedges, mixedFires);
        for (FlameTones.Layer layer : LAYERS) {
            int at = layer.ordinal();
            for (FlameDraw.Fire fire : FIRES) {
                if (alone[fire.ordinal()] != null) {
                    g2.setColor(TowerLifeArt.faded(FlameTones.of(fire, layer), ALPHA[at]));
                    g2.fill(alone[fire.ordinal()][at]);
                }
            }
            if (mixed != null && mixed[at].getCurrentPoint() != null) {
                blend.fill(g2, mixed[at], layer, ALPHA[at]);
            }
        }
        for (int i = 0; i < streams.size(); i++) {
            thrownOff(g2, wedges.get(i), streams.get(i), t);
        }
    }

    /** Which streams meet another fire, or one of their own that does: what overlaps is never filled apart. */
    private static boolean[] mixing(List<FlameDraw.Stream> streams, List<FlameWedge> wedges) {
        boolean[] mixes = new boolean[streams.size()];
        boolean more = true;
        while (more) {
            more = false;
            for (int i = 0; i < mixes.length; i++) {
                if (!mixes[i] && drawnIn(i, mixes, streams, wedges)) {
                    mixes[i] = true;
                    more = true;
                }
            }
        }
        return mixes;
    }

    private static boolean drawnIn(int at, boolean[] mixes, List<FlameDraw.Stream> streams, List<FlameWedge> wedges) {
        for (int i = 0; i < mixes.length; i++) {
            if (i != at && (mixes[i] || streams.get(i).fire() != streams.get(at).fire())
                    && FlameBlend.meet(wedges.get(at), wedges.get(i))) {
                return true;
            }
        }
        return false;
    }

    private static Path2D.Double[] layers() {
        Path2D.Double[] layers = new Path2D.Double[LAYERS.length];
        for (int i = 0; i < layers.length; i++) {
            // Every shape winds the same way, so filling a layer once is the union of all in it.
            layers[i] = new Path2D.Double(Path2D.WIND_NON_ZERO);
        }
        return layers;
    }

    private static void shape(Path2D.Double[] layers, FlameDraw.Stream s, FlameWedge w, double t) {
        double half = w.half();
        Path2D.Double shade = layers[FlameTones.Layer.SHADE.ordinal()];
        Path2D.Double body = layers[FlameTones.Layer.BODY.ordinal()];
        Path2D.Double light = layers[FlameTones.Layer.LIGHT.ordinal()];
        double gust = gust(s);
        boolean bare = s.middleHeat() == 0;
        switch (s.fire()) {
            case FLAME -> {
                int n = w.across(half, 0.9, 3);
                FlameShapes.tongues(shade, w, half, n, 0.78, 1.02, t, 0.07);
                FlameShapes.petals(body, w, half, n, 0.86, 0.95, t);
                if (bare) {
                    FlameShapes.petals(light, w, half * 0.4, 1, 1.2, 0.6, t * 1.2);
                }
            }
            case DRAGON -> {
                // The roar rolls in billows behind a front torn into sharp flames, which tell it from a cloud.
                int n = w.across(half, 0.55, 4);
                FlameShapes.tongues(shade, w, half, n, 0.66, 1.04, t * 1.4, 0.05);
                FlameShapes.petals(body, w, half, n, 0.72, 0.99, t * 1.4);
                FlameShapes.billows(body, w, half * 0.94, 0.62, t, FlameShapes.Puff.BODY);
                FlameShapes.billows(light, w, half * 0.94, 0.62, t, FlameShapes.Puff.CROWN);
            }
            case SOUL -> {
                int n = w.across(half, 0.56, 4);
                FlameShapes.talons(shade, w, half, n, 0.6, 1.04, t);
                FlameShapes.blades(body, w, half, n, 0.56, 0.95, t);
                if (bare) {
                    FlameShapes.petals(light, w, half * 0.34, 1, 1.1, 0.5, t * 1.2);
                }
            }
            case COLD -> {
                FlameShapes.needles(shade, w, half, 0.2, 5, 0.84, 1.03, gust);
                FlameShapes.swell(body, w, half * 0.88, 0.66, t * 0.6);
                // The gust of the last pulse is still on its way out as the next leaves.
                int pulse = (int) Math.floor(s.pulses());
                FlameShapes.gust(light, w, gust * 0.5, pulse);
                FlameShapes.gust(light, w, 0.5 + gust * 0.5, pulse - 1);
            }
        }
        double middle = s.middleHalfWidthRadians() * FlameWedge.widthLeft(s);
        if (!bare) {
            band(layers[FlameTones.Layer.GOLD.ordinal()], s, w, middle, 1, t);
        }
        if (s.middleHeat() > 1) {
            band(layers[FlameTones.Layer.BLUE.ordinal()], s, w, middle * 0.84, 0.95, t);
        }
        if (s.coreHalfWidthRadians() > 0) {
            core(layers[FlameTones.Layer.CORE.ordinal()], s, w, t);
        }
    }

    /** How far through its breath a cold stream is, 0 as a pulse lands to 1 at the next. */
    private static double gust(FlameDraw.Stream s) {
        return s.pulses() - Math.floor(s.pulses());
    }

    /** The middle band in its fire's own shape, {@code out} of its way to the reach. */
    private static void band(Path2D.Double path, FlameDraw.Stream s, FlameWedge w, double band, double out, double t) {
        switch (s.fire()) {
            case FLAME -> FlameShapes.tongues(path, w, band, 3, 0.74 * out, 0.99 * out, t * 1.1, 0.05);
            case DRAGON -> FlameShapes.tongues(path, w, band, 4, 0.7 * out, 0.99 * out, t * 1.5, 0.05);
            case SOUL -> FlameShapes.talons(path, w, band, 3, 0.64 * out, 0.99 * out, t);
            case COLD -> FlameShapes.needles(path, w, band, 0.2, 4, 0.78 * out, 0.99 * out, gust(s));
        }
    }

    private static void core(Path2D.Double path, FlameDraw.Stream s, FlameWedge w, double t) {
        double band = s.coreHalfWidthRadians() * FlameWedge.widthLeft(s);
        switch (s.fire()) {
            case FLAME -> FlameShapes.tongue(path, w, band, 0.7, 0.97, t);
            case DRAGON -> FlameShapes.tongues(path, w, band, 2, 0.72, 0.98, t * 1.6, 0.08);
            case SOUL -> FlameShapes.talons(path, w, band, 1, 0.62, 0.98, t);
            case COLD -> FlameShapes.needles(path, w, band, 0.2, 3, 0.74, 0.98, gust(s));
        }
    }

    /** A light at its nozzle, and what each fire throws off: sparks, wisps that rise, or flakes that drift. */
    private static void thrownOff(Graphics2D g2, FlameWedge w, FlameDraw.Stream s, double t) {
        FlameDraw.Fire fire = s.fire();
        TowerLifeArt.glow(g2, w.px(s.inner(), 0), w.py(s.inner(), 0), w.cell() * NOZZLE_GLOW_CELLS,
                FlameTones.of(fire, FlameTones.Layer.CORE), NOZZLE_GLOW_ALPHA * w.weight() * w.weight());
        for (int i = 0; i < SPARKS; i++) {
            double life = t * 0.9 + i * 0.27 + TowerLifeArt.hash(w.seed(), i);
            double flown = life - Math.floor(life);
            double a = w.half() * 1.5 * (TowerLifeArt.hash(w.seed() + (long) Math.floor(life) * 7, i) - 0.5);
            double r = w.at(0.3 + 0.75 * flown);
            double size = w.cell() * 0.03 * Math.min(1, (1 - flown) * 4) * Math.min(1, flown * 6) * (1 - s.spent());
            double open = a * Math.min(1, w.angle(r, w.half()) / w.half());
            double x = w.px(r, open);
            double y = w.py(r, open) - flown * 0.16 * w.cell();
            g2.setColor(FlameTones.of(fire, flown < 0.6 ? FlameTones.Layer.CORE : FlameTones.Layer.LIGHT));
            if (fire == FlameDraw.Fire.COLD) {
                flake(g2, x, y, size * 2.4, t * 1.5 + i);
            } else {
                g2.fill(new Ellipse2D.Double(x - size, y - size, size * 2, size * 2));
            }
        }
    }

    /** A six-armed flake. */
    private static void flake(Graphics2D g2, double x, double y, double size, double turned) {
        Path2D.Double star = new Path2D.Double();
        for (int k = 0; k < 12; k++) {
            double out = k % 2 == 0 ? size : size * 0.34;
            double a = turned + k * Math.PI / 6;
            if (k == 0) {
                star.moveTo(x + Math.cos(a) * out, y + Math.sin(a) * out);
            } else {
                star.lineTo(x + Math.cos(a) * out, y + Math.sin(a) * out);
            }
        }
        star.closePath();
        g2.fill(star);
    }
}
