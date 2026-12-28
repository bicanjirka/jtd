package td.ui.board;

import td.ui.enemy.EnemyExtents;
import td.ui.enemy.EnemySprites;
import td.ui.paint.Easing;
import td.ui.paint.KeptPictures;
import td.ui.paint.Noise;
import td.ui.paint.RiftLights;
import td.ui.paint.SceneLight;
import td.ui.paint.Tones;
import td.ui.render.BreachDraw;
import td.ui.render.EnemyBodyDraw;
import td.util.ThreadConfined;

import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.Shape;
import java.awt.Stroke;
import java.awt.geom.AffineTransform;
import java.awt.geom.Area;
import java.awt.geom.Path2D;
import java.awt.geom.Rectangle2D;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Function;

/**
 * Paints where a breach gives back what it took: at the start of its lane the floor tears open at each one's feet, those
 * that meet as one hole, and it climbs out.
 */
@ThreadConfined(value = ThreadConfined.Owner.EVENT_DISPATCH_THREAD)
final class BreachReturnArt {

    private static final Tint WHOLE_GROUND = Tint.of(RiftLights.breach(false));
    private static final Tint OPENED_GROUND = Tint.of(RiftLights.breach(true));
    /** The share of a hole's far wall the light reaches. */
    private static final double WALL_LIGHT = 0.45;
    /** In cells: the lip's line. */
    private static final double LIP_LINE = 0.024;
    /**
     * A hole under a body: a torn lens lying flat at its feet, as wide as the body against its reach, its height against
     * its width, how many corners its edge has and how far in at most a corner lies, and its far wall against its height.
     */
    private static final double HOLE_WIDE = 1.5;
    private static final double HOLE_FLAT = 0.42;
    private static final int HOLE_CORNERS = 14;
    private static final double HOLE_TORN = 0.12;
    private static final double HOLE_WALL = 0.8;
    /** How far apart, against their widths, holes may lie and still tear as one. */
    private static final double JOIN = 0.25;
    /** The least width of holes torn as one, against their height. */
    private static final double ROUND_AT_LEAST = 0.8;
    /** How dark a body is as it is all but gone down. */
    private static final double DARKEN = 0.9;
    /** How far round a body its cut reaches, against its reach: past any of its art. */
    private static final double CUT_ROOM = 4;
    /** Shapes kept for frames that draw the same again: a breach held through a boss's turn repaints unchanged. */
    private static final int KEPT_SHAPES = 48;
    private static final KeptPictures.Part<Map<Object, Object>> KEPT = KeptPictures.Part.of(_ -> new LinkedHashMap<>(KEPT_SHAPES, 0.75f, true) {
        @Override
        protected boolean removeEldestEntry(Map.Entry<Object, Object> eldest) {
            return this.size() > KEPT_SHAPES;
        }
    });

    private BreachReturnArt() {
    }

    static void paint(Graphics2D g2, BreachDraw b, SceneLight light) {
        if (b.mouth() <= 0) {
            return;
        }
        Stroke stroke = g2.getStroke();
        Tint tint = b.opened() ? OPENED_GROUND : WHOLE_GROUND;
        holes(g2, tint, new HolesKey(b.seed(), b.mouth(), b.cell()), b.rising(), b.mouth(), b.cell());
        if (b.rise() < 1) {
            double down = 1 - Easing.out(b.rise());
            for (EnemyBodyDraw body : b.rising()) {
                through(g2, body, b.mouth(), down, light, tint.deep());
            }
        }
        g2.setStroke(stroke);
    }

    /** What {@code key} names, made by {@code make} the first time; {@code make} may keep shapes of its own. */
    @SuppressWarnings("unchecked")
    private static <K, V> V kept(K key, Function<K, V> make) {
        Map<Object, Object> shapes = KeptPictures.current().part(KEPT);
        V shape = (V) shapes.get(key);
        if (shape == null) {
            shape = make.apply(key);
            shapes.put(key, shape);
        }
        return shape;
    }

    /** {@code hole} opened in the floor, its far wall {@code deep} high: lit deep down, dark up at the lip. */
    private static void hollow(Graphics2D g2, Tint tint, Shape hole, double deep) {
        Shape clip = g2.getClip();
        g2.clip(hole);
        g2.setColor(tint.wall());
        g2.fill(hole);
        g2.translate(0, deep * (1 - WALL_LIGHT));
        g2.setColor(tint.wallLit());
        g2.fill(hole);
        g2.translate(0, deep * WALL_LIGHT);
        g2.setColor(tint.deep());
        g2.fill(hole);
        g2.translate(0, -deep);
        g2.setClip(clip);
    }

    /**
     * A hole at the feet of each of {@code bodies}, {@code opened} of its width: those that meet tear as one. Only the far
     * lip catches the light; the near one is an edge over the dark.
     */
    private static void holes(Graphics2D g2, Tint tint, HolesKey key, List<EnemyBodyDraw> bodies, double opened, double c) {
        if (bodies.isEmpty()) {
            return;
        }
        Holes holes = kept(key, k -> Holes.of(k.seed(), bodies, opened));
        hollow(g2, tint, holes.outline(), HOLE_WALL * holes.tall());
        Shape clip = g2.getClip();
        g2.clip(holes.far());
        g2.setStroke(round(LIP_LINE * c));
        g2.setColor(tint.lip());
        g2.draw(holes.outline());
        g2.setClip(clip);
    }

    /** A torn oval, a unit wide each way from its middle: its notches shallow. */
    private static Shape lens(int seed) {
        Scatter random = new Scatter(seed);
        Path2D.Double edge = new Path2D.Double();
        for (int i = 0; i < HOLE_CORNERS; i++) {
            double angle = (i + (i % (HOLE_CORNERS / 2) == 0 ? 0 : random.between(-0.3, 0.3))) * 2 * Math.PI / HOLE_CORNERS;
            double in = i % (HOLE_CORNERS / 2) == 0 ? 0 : random.between(0, HOLE_TORN);
            double sin = Math.sin(angle);
            double x = Math.cos(angle) * (1 - in);
            double y = HOLE_FLAT * Math.signum(sin) * Math.abs(sin) * (1 - in);
            if (i == 0) {
                edge.moveTo(x, y);
            } else {
                edge.lineTo(x, y);
            }
        }
        edge.closePath();
        return edge;
    }

    /**
     * {@code body} {@code down} of the way gone down through the hole at its feet, {@code opened} of that hole's width:
     * cut at the hole's near lip and darkening into {@code deep} as it goes.
     */
    private static void through(Graphics2D g2, EnemyBodyDraw body, double opened, double down, SceneLight light, Color deep) {
        if (opened <= 0) {
            return;
        }
        Hole hole = Hole.under(body, opened);
        double room = CUT_ROOM * hole.reach();
        double depth = down * (hole.y() - body.y() + hole.above() + Hole.under(body, 1).tall());
        // What lies above the ground line, and what of the hole's near half shows below it.
        Path2D.Double cut = new Path2D.Double();
        cut.moveTo(hole.x() - room, hole.y() - room);
        cut.lineTo(hole.x() + room, hole.y() - room);
        cut.lineTo(hole.x() + room, hole.y());
        cut.lineTo(hole.x() + hole.wide(), hole.y());
        cut.quadTo(hole.x(), hole.y() + 2 * hole.tall(), hole.x() - hole.wide(), hole.y());
        cut.lineTo(hole.x() - room, hole.y());
        cut.closePath();
        Shape clip = g2.getClip();
        g2.clip(cut);
        g2.translate(0, depth);
        EnemySprites.paint(g2, body, light);
        if (down > 0) {
            EnemySprites.paintFlat(g2, body, deep, (float) (DARKEN * Math.sqrt(down)));
        }
        g2.translate(0, -depth);
        g2.setClip(clip);
    }

    private static BasicStroke round(double width) {
        return kept(new StrokeKey((float) width), key -> new BasicStroke(key.width(), BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
    }

    /** The hole at a body's feet: its middle on the ground, its half-width and half-height, the body's reach and height above its point. */
    private record Hole(double x, double y, double wide, double tall, double reach, double above) {

        static Hole under(EnemyBodyDraw body, double opened) {
            double scale = body.scale();
            double reach = EnemyExtents.of(body.look(), body.rank()).reach() * scale;
            double feet = EnemyExtents.of(body.look(), body.rank()).feet() * scale;
            double above = EnemyExtents.of(body.look(), body.rank()).above() * scale;
            double wide = HOLE_WIDE * reach * opened;
            return new Hole(body.x(), body.y() + feet, wide, wide * HOLE_FLAT, reach, above);
        }
    }

    /** Holes torn as one: their outline, what lies above the middle of each, and the tallest's half-height. */
    private record Holes(Area outline, Path2D.Double far, double tall) {

        /** The holes under {@code bodies}: those that meet, or all but meet, torn as one opening round them all. */
        static Holes of(int seed, List<EnemyBodyDraw> bodies, double opened) {
            List<double[]> spans = new ArrayList<>(bodies.size());
            double tall = 0;
            for (EnemyBodyDraw body : bodies) {
                Hole hole = Hole.under(body, opened);
                spans.add(new double[] {hole.x() - hole.wide(), hole.y() - hole.tall(), hole.x() + hole.wide(), hole.y() + hole.tall()});
                tall = Math.max(tall, hole.tall());
            }
            joined(spans);
            Area outline = new Area();
            Path2D.Double far = new Path2D.Double();
            for (int i = 0; i < spans.size(); i++) {
                double[] span = spans.get(i);
                double high = (span[3] - span[1]) / 2;
                // A crowd standing in a file tears a ragged hole round it, never a pod along it.
                double wide = Math.max((span[2] - span[0]) / 2, ROUND_AT_LEAST * high);
                double x = span[0] + wide;
                double y = span[1] + high;
                Area one = new Area(kept(new LensKey(seed * 31 + i), lens -> lens(lens.seed())));
                one.transform(new AffineTransform(wide, 0, 0, high / HOLE_FLAT, x, y));
                outline.add(one);
                far.append(new Rectangle2D.Double(x - 2 * wide, y - 2 * high, 4 * wide, 2 * high), false);
            }
            return new Holes(outline, far, tall);
        }

        /** Merges {@code spans}, each {minX, minY, maxX, maxY}, that meet once each is widened a little, until none do. */
        private static void joined(List<double[]> spans) {
            boolean merged = true;
            while (merged) {
                merged = false;
                for (int i = 0; i < spans.size() && !merged; i++) {
                    for (int j = i + 1; j < spans.size() && !merged; j++) {
                        double[] a = spans.get(i);
                        double[] b = spans.get(j);
                        double padX = JOIN * ((a[2] - a[0]) + (b[2] - b[0])) / 2;
                        double padY = JOIN * ((a[3] - a[1]) + (b[3] - b[1])) / 2;
                        if (a[0] - padX < b[2] && b[0] - padX < a[2] && a[1] - padY < b[3] && b[1] - padY < a[3]) {
                            spans.set(i, new double[] {Math.min(a[0], b[0]), Math.min(a[1], b[1]), Math.max(a[2], b[2]), Math.max(a[3], b[3])});
                            spans.remove(j);
                            merged = true;
                        }
                    }
                }
            }
        }
    }

    /** The tones of a hole over one light: its deep, its far wall in the dark and lit, its lip. */
    private record Tint(Color deep, Color wall, Color wallLit, Color lip) {

        static Tint of(Color light) {
            return new Tint(Tones.toward(light, Color.BLACK, 0.9f), Tones.toward(light, Color.BLACK, 0.7f),
                    Tones.toward(light, Color.BLACK, 0.45f), Tones.toward(light, Color.WHITE, 0.5f));
        }
    }

    private record HolesKey(int seed, float opened, float cell) {
    }

    private record LensKey(int seed) {
    }

    private record StrokeKey(float width) {
    }

    /** The same numbers for the same seed, one after another: a breach keeps its shape from frame to frame. */
    private static final class Scatter {

        private final int seed;
        private int drawn;

        Scatter(int seed) {
            this.seed = seed;
        }

        double between(double low, double high) {
            return low + (high - low) * Noise.of(this.seed, this.drawn++);
        }
    }
}
