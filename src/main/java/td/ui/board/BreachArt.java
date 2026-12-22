package td.ui.board;

import td.ui.enemy.EnemyExtents;
import td.ui.enemy.EnemySprites;
import td.ui.paint.ColorAlpha;
import td.ui.paint.Easing;
import td.ui.paint.Glows;
import td.ui.paint.Noise;
import td.ui.paint.SceneLight;
import td.ui.paint.SpellLooks;
import td.ui.paint.Tones;
import td.ui.render.BreachDraw;
import td.ui.render.EnemyBodyDraw;
import td.ui.render.SpellLook;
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
 * Paints a breach: cracks run out from the middle, the floor tears open in a narrow hole under each taken and it sinks
 * through, and the floor gapes after them to the true radius, its far wall lit from below by the rift. Once they are
 * gone it closes; where each walks in again, the floor tears open a moment before and it climbs out of it.
 */
@ThreadConfined(value = ThreadConfined.Owner.EVENT_DISPATCH_THREAD)
final class BreachArt {

    private static final Color RIFT = SpellLooks.color(SpellLook.BREACH);
    private static final Color DEEP = Tones.toward(RIFT, Color.BLACK, 0.9f);
    private static final Color WALL = Tones.toward(RIFT, Color.BLACK, 0.7f);
    private static final Color WALL_LIT = Tones.toward(RIFT, Color.BLACK, 0.45f);
    private static final Color LIP = Tones.toward(RIFT, Color.WHITE, 0.5f);
    /** The pit's torn edge: its corners, and how far in from the true radius its notches and its teeth lie. */
    private static final int CORNERS = 22;
    private static final double NOTCH = 0.16;
    private static final double TOOTH = 0.04;
    /** How deep the pit shows its far wall, as a share of the radius, and the share of it the light reaches. */
    private static final double WALL_DEEP = 0.3;
    private static final double WALL_LIGHT = 0.45;
    private static final int CRACKS = 5;
    /** In cells: the lip's line and the cracks'. */
    private static final double LIP_LINE = 0.04;
    /** The share of the lip's line a hole's lip takes. */
    private static final double SMALL_LIP = 0.6;
    private static final double CRACK_LINE = 0.035;
    private static final double HALO = 0.14;
    /** The share of the cracks' time they take to run out. */
    private static final double CRACKS_RUN = 0.6;
    /** The share of the fall from which the floor gapes after the taken. */
    private static final double PIT_FROM = 0.4;
    /** The share of the healing spent closing. */
    private static final double CLOSES = 0.4;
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
    /** The shares of the fall: the holes open, the bodies sink from and to, and the holes close after them. */
    private static final double HOLE_OPENS = 0.15;
    private static final double SINK_FROM = 0.05;
    private static final double SINK_TO = 0.6;
    private static final double HOLES_SHUT = 0.9;
    /** How dark a body is as it is all but gone down. */
    private static final double DARKEN = 0.9;
    /** How far round a body its cut reaches, against its reach: past any of its art. */
    private static final double CUT_ROOM = 4;
    /** Shapes kept for frames that draw the same again: a breach held through a boss's turn repaints unchanged. */
    private static final int KEPT_SHAPES = 48;
    private static final Map<Object, Object> KEPT = new LinkedHashMap<>(KEPT_SHAPES, 0.75f, true) {
        @Override
        protected boolean removeEldestEntry(Map.Entry<Object, Object> eldest) {
            return this.size() > KEPT_SHAPES;
        }
    };

    private BreachArt() {
    }

    static void paint(Graphics2D g2, BreachDraw b, SceneLight light) {
        double c = b.cell();
        Stroke stroke = g2.getStroke();
        Pit pit = kept(new PitKey(b.seed(), Math.round(b.radius())), key -> Pit.of(key.seed(), key.radius()));
        double tear = Easing.out(Math.clamp((b.fall() - PIT_FROM) / (1 - PIT_FROM), 0, 1));
        double size = tear * (1 - Easing.inOut(Math.min(1, b.shut() / CLOSES)));
        if (tear < 1) {
            cracks(g2, b, pit, Easing.out(Math.min(1, b.open() / CRACKS_RUN)), 1 - tear);
        }
        double opened = Easing.out(Math.clamp(b.fall() / HOLE_OPENS, 0, 1))
                * (1 - Easing.inOut(Math.clamp((b.fall() - SINK_TO) / (HOLES_SHUT - SINK_TO), 0, 1)));
        if (opened > 0) {
            // The floor gives way only within the breach's reach.
            Shape clip = g2.getClip();
            g2.translate(b.x(), b.y());
            g2.clip(pit.outline());
            g2.translate(-b.x(), -b.y());
            holes(g2, new HolesKey(b.seed(), false, (float) opened, b.cell()), b.falling(), opened, c);
            g2.setClip(clip);
        }
        if (size > 0) {
            pit(g2, b.x(), b.y(), b.radius(), pit, size, glow(b), c);
        }
        double sunk = Easing.inOut(Math.clamp((b.fall() - SINK_FROM) / (SINK_TO - SINK_FROM), 0, 1));
        if (sunk < 1) {
            for (EnemyBodyDraw body : b.falling()) {
                through(g2, body, opened, sunk, light);
            }
        }
        if (b.mouth() > 0) {
            holes(g2, new HolesKey(b.seed(), true, b.mouth(), b.cell()), b.rising(), b.mouth(), c);
            if (b.rise() < 1) {
                double down = 1 - Easing.out(b.rise());
                for (EnemyBodyDraw body : b.rising()) {
                    through(g2, body, b.mouth(), down, light);
                }
            }
        }
        g2.setStroke(stroke);
    }

    /** The rift's light in the pit: strongest as the taken go down. */
    private static double glow(BreachDraw b) {
        return 0.5 + 0.5 * Math.sin(Math.PI * Math.min(1, b.fall()));
    }

    /** What {@code key} names, made by {@code make} the first time; {@code make} may keep shapes of its own. */
    @SuppressWarnings("unchecked")
    private static <K, V> V kept(K key, Function<K, V> make) {
        V shape = (V) KEPT.get(key);
        if (shape == null) {
            shape = make.apply(key);
            KEPT.put(key, shape);
        }
        return shape;
    }

    /** Jagged cracks from the middle toward the rim, {@code share} of the way, at {@code alpha}. */
    private static void cracks(Graphics2D g2, BreachDraw b, Pit pit, double share, double alpha) {
        if (alpha <= 0 || share <= 0) {
            return;
        }
        Shape lines = kept(new CracksKey(b.seed(), b.x(), b.y(), (float) share), key -> crackLines(key, pit));
        double c = b.cell();
        g2.setStroke(round(HALO * c));
        g2.setColor(ColorAlpha.faded(RIFT, 0.3 * alpha));
        g2.draw(lines);
        g2.setStroke(round(CRACK_LINE * c));
        g2.setColor(ColorAlpha.faded(LIP, alpha));
        g2.draw(lines);
    }

    private static Shape crackLines(CracksKey key, Pit pit) {
        Scatter random = new Scatter(key.seed() * 7 + 3);
        Path2D.Double lines = new Path2D.Double();
        for (int k = 0; k < CRACKS; k++) {
            double[] corner = pit.edge()[(k * pit.edge().length / CRACKS) % pit.edge().length];
            lines.moveTo(key.x(), key.y());
            int steps = 4;
            for (int s = 1; s <= steps; s++) {
                double along = key.share() * s / steps;
                double aside = s == steps ? 0 : random.between(-0.13, 0.13);
                lines.lineTo(key.x() + (corner[0] + corner[1] * aside) * along, key.y() + (corner[1] - corner[0] * aside) * along);
            }
        }
        return lines;
    }

    /**
     * The pit, {@code size} of its full width round {@code x}, {@code y}: its dark, its far wall, the deep part of the wall
     * lit from below, the rift's light at {@code glow}, and the lip.
     */
    private static void pit(Graphics2D g2, double x, double y, double r, Pit pit, double size, double glow, double c) {
        AffineTransform was = g2.getTransform();
        g2.translate(x, y);
        g2.scale(size, size);
        hollow(g2, pit.outline(), WALL_DEEP * r);
        g2.setTransform(was);
        Glows.paint(g2, x, y + 0.2 * r * size, 0.62 * r * size, RIFT, 0.85 * glow);
        g2.translate(x, y);
        g2.scale(size, size);
        g2.setStroke(round(LIP_LINE * c / size));
        g2.setColor(LIP);
        g2.draw(pit.outline());
        g2.setTransform(was);
    }

    /** {@code hole} opened in the floor, its far wall {@code deep} high: lit deep down, dark up at the lip. */
    private static void hollow(Graphics2D g2, Shape hole, double deep) {
        Shape clip = g2.getClip();
        g2.clip(hole);
        g2.setColor(WALL);
        g2.fill(hole);
        g2.translate(0, deep * (1 - WALL_LIGHT));
        g2.setColor(WALL_LIT);
        g2.fill(hole);
        g2.translate(0, deep * WALL_LIGHT);
        g2.setColor(DEEP);
        g2.fill(hole);
        g2.translate(0, -deep);
        g2.setClip(clip);
    }

    /**
     * A hole at the feet of each of {@code bodies}, {@code opened} of its width: those that meet tear as one. Only the far
     * lip catches the light; the near one is an edge over the dark.
     */
    private static void holes(Graphics2D g2, HolesKey key, List<EnemyBodyDraw> bodies, double opened, double c) {
        if (bodies.isEmpty()) {
            return;
        }
        Holes holes = kept(key, k -> Holes.of(k.seed(), bodies, opened));
        hollow(g2, holes.outline(), HOLE_WALL * holes.tall());
        Shape clip = g2.getClip();
        g2.clip(holes.far());
        g2.setStroke(round(LIP_LINE * c * SMALL_LIP));
        g2.setColor(LIP);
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
     * cut at the hole's near lip and darkening as it goes.
     */
    private static void through(Graphics2D g2, EnemyBodyDraw body, double opened, double down, SceneLight light) {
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
            EnemySprites.paintFlat(g2, body, DEEP, (float) (DARKEN * Math.sqrt(down)));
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

    /** The pit's torn edge, its corners and its outline round its middle at its full radius. */
    private record Pit(double[][] edge, Path2D.Double outline) {

        static Pit of(int seed, double r) {
            Scatter random = new Scatter(seed);
            double turn = random.between(0, Math.PI * 2);
            double[][] points = new double[CORNERS][];
            Path2D.Double outline = new Path2D.Double();
            for (int i = 0; i < CORNERS; i++) {
                double angle = turn + (i + random.between(-0.35, 0.35)) * 2 * Math.PI / CORNERS;
                double in = i % 3 == 1 ? random.between(NOTCH * 0.5, NOTCH) : random.between(0, TOOTH);
                double out = r * (1 - in);
                points[i] = new double[] {out * Math.cos(angle), out * Math.sin(angle)};
                if (i == 0) {
                    outline.moveTo(points[i][0], points[i][1]);
                } else {
                    outline.lineTo(points[i][0], points[i][1]);
                }
            }
            outline.closePath();
            return new Pit(points, outline);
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

    private record PitKey(int seed, int radius) {
    }

    private record CracksKey(int seed, float x, float y, float share) {
    }

    private record HolesKey(int seed, boolean back, float opened, float cell) {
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
