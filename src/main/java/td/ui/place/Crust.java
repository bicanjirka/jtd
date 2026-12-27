package td.ui.place;

import td.path.ArcLengthPath;
import td.path.Vec2;
import td.ui.paint.FlatShapes;
import td.ui.paint.Noise;
import td.ui.paint.Tones;

import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.RadialGradientPaint;
import java.awt.Shape;
import java.awt.geom.AffineTransform;
import java.awt.geom.Point2D;
import java.awt.geom.Rectangle2D;
import java.util.ArrayList;
import java.util.List;

/**
 * A crust of broken plates over light: each plate all that lies nearer to its middle than to another's, less the gap to
 * its neighbours, which widens toward the tear the lanes begin in. Round the tear the plates are wedges, so the gaps meet
 * there. Once the ground is opened the light beneath is cold.
 */
final class Crust {

    private static final Color[] PLATE = {new Color(0x1D1328), new Color(0x22172E), new Color(0x281C37)};
    private static final Color SIDE = new Color(0x120B1A);
    private static final Color EDGE = new Color(0x8D70B8);
    private static final Color COLD_PLATE = new Color(0x16301F);
    private static final Color COLD_SIDE = new Color(0x08150E);
    private static final Color COLD_EDGE = new Color(0x86D3A4);
    private static final float COLD = 0.92f;
    private static final Color HEART = new Color(0x3B2D59);
    private static final Color FAR = new Color(0x1A1224);
    private static final Color COLD_HEART = new Color(0x1F5A3C);
    private static final Color COLD_FAR = new Color(0x07130D);
    /** In cells: how far apart the plates' middles lie, and how near the tear only wedges do. */
    private static final double STEP = 1.75;
    private static final double WEDGES_WITHIN = 2.3;
    private static final int WEDGES = 7;
    /** Farther than the middles of two plates that touch. */
    private static final double NEIGHBOURS = 6;
    /** Where an edge of a plate not cut yet lies, and that it has no neighbour behind it. */
    private static final double UNCUT = 4;
    private static final int NOBODY = -1;

    private final boolean opened;
    private final double grown;
    private final Vec2 tear;
    private final Rectangle2D board;
    private final List<Plate> plates = new ArrayList<>();
    private final List<Gap> gaps = new ArrayList<>();
    private final List<Tone> tones = new ArrayList<>();

    /** A flat piece of the still picture. */
    private record Tone(Shape shape, Color color) {
    }

    /** A corner, and which plate lies behind the edge that begins there. */
    private record Corner(double x, double y, int behind) {
    }

    /** All that lies nearer to {@code x, y} than to another middle: a plate, and its half of the gaps round it. */
    record Plate(Shape shape, double x, double y) {
    }

    /** The gap between two plates round its middle at {@code x, y}, {@code out} cells from the tear. */
    record Gap(Shape shape, double x, double y, double out) {
    }

    Crust(Place.Site site) {
        this.opened = site.stage().opened();
        this.grown = site.stage().grown();
        this.board = new Rectangle2D.Double(-1, -1, site.wide() + 2, site.tall() + 2);
        // Every lane touches the tear, and the first begins in it.
        this.tear = site.lanes().stream().findFirst().map(Crust::start).map(site::inCells)
                .orElseGet(() -> new Vec2(site.wide() / 2, site.tall() / 2));
        this.cut(this.middles(site.wide(), site.tall()));
    }

    private static Vec2 start(ArcLengthPath lane) {
        return lane.poseAt(0).position();
    }

    Vec2 tear() {
        return this.tear;
    }

    List<Plate> plates() {
        return this.plates;
    }

    List<Gap> gaps() {
        return this.gaps;
    }

    void paint(Graphics2D g) {
        Color heart = this.opened ? COLD_HEART : HEART;
        Color far = this.opened ? COLD_FAR : FAR;
        g.setPaint(new RadialGradientPaint(new Point2D.Double(this.tear.x(), this.tear.y()), 8.2f, new float[] {0f, 0.35f, 1f},
                new Color[] {heart, Tones.toward(heart, far, 0.45f), far}));
        g.fill(this.board);
        for (Tone tone : this.tones) {
            g.setColor(tone.color());
            g.fill(tone.shape());
        }
    }

    private double fromTear(double x, double y) {
        return Math.hypot(x - this.tear.x(), y - this.tear.y());
    }

    private double gapAt(double x, double y) {
        double near = Math.clamp(1 - this.fromTear(x, y) / 7.2, 0, 1);
        return this.opened ? 0.03 + 0.15 * near * near : 0.018 + (0.07 + 0.075 * this.grown) * near * near;
    }

    private List<Vec2> middles(double wide, double tall) {
        List<Vec2> middles = new ArrayList<>();
        for (int i = -1; i <= wide / STEP + 1; i++) {
            for (int j = -1; j <= tall / STEP + 1; j++) {
                Vec2 at = new Vec2((i + 0.5 + (Noise.of(i + 20, j + 400) - 0.5) * 0.86) * STEP,
                        (j + 0.5 + (Noise.of(i + 20, j + 440) - 0.5) * 0.86) * STEP);
                if (this.fromTear(at.x(), at.y()) >= WEDGES_WITHIN) {
                    middles.add(at);
                }
            }
        }
        for (int k = 0; k < WEDGES; k++) {
            double angle = 2 * Math.PI * (k + 0.55 * Noise.of(k, 460)) / WEDGES + 0.3;
            double out = 1.45 + 0.3 * Noise.of(k, 461);
            middles.add(new Vec2(this.tear.x() + Math.cos(angle) * out, this.tear.y() + Math.sin(angle) * out));
        }
        return middles;
    }

    private void cut(List<Vec2> middles) {
        List<Tone> tops = new ArrayList<>();
        for (int a = 0; a < middles.size(); a++) {
            Vec2 at = middles.get(a);
            List<Corner> plate = uncut(at);
            List<Corner> whole = plate;
            for (int b = 0; b < middles.size(); b++) {
                Vec2 to = middles.get(b);
                double apart = Math.hypot(to.x() - at.x(), to.y() - at.y());
                if (a != b && apart <= NEIGHBOURS) {
                    double nx = (to.x() - at.x()) / apart;
                    double ny = (to.y() - at.y()) / apart;
                    double x = (to.x() + at.x()) / 2;
                    double y = (to.y() + at.y()) / 2;
                    plate = clipped(plate, nx, ny, nx * x + ny * y - this.gapAt(x, y) / 2, b);
                    whole = clipped(whole, nx, ny, nx * x + ny * y, b);
                }
            }
            if (plate.size() > 2) {
                this.lay(plate, a, tops);
            }
            this.plates.add(new Plate(outline(whole), at.x(), at.y()));
            this.keepGaps(whole, a);
        }
        this.tones.addAll(tops);
    }

    private static List<Corner> uncut(Vec2 at) {
        return List.of(new Corner(at.x() - UNCUT, at.y() - UNCUT, NOBODY), new Corner(at.x() + UNCUT, at.y() - UNCUT, NOBODY),
                new Corner(at.x() + UNCUT, at.y() + UNCUT, NOBODY), new Corner(at.x() - UNCUT, at.y() + UNCUT, NOBODY));
    }

    /** What of {@code plate} lies no farther than {@code most} along {@code nx, ny}, the new edge having {@code behind} behind it. */
    private static List<Corner> clipped(List<Corner> plate, double nx, double ny, double most, int behind) {
        List<Corner> kept = new ArrayList<>();
        for (int i = 0; i < plate.size(); i++) {
            Corner p = plate.get(i);
            Corner q = plate.get((i + 1) % plate.size());
            double over = nx * p.x() + ny * p.y() - most;
            double next = nx * q.x() + ny * q.y() - most;
            if (over <= 0) {
                kept.add(p);
            }
            if (over <= 0 != next <= 0) {
                double way = over / (over - next);
                kept.add(new Corner(p.x() + (q.x() - p.x()) * way, p.y() + (q.y() - p.y()) * way, over <= 0 ? behind : p.behind()));
            }
        }
        return kept;
    }

    private static Shape outline(List<Corner> plate) {
        return FlatShapes.polygon(plate.stream().map(corner -> new double[] {corner.x(), corner.y()}).toArray(double[][]::new));
    }

    /** Lays a plate: its side now, and its top and edges among {@code tops}, which lie over every side. */
    private void lay(List<Corner> plate, int seed, List<Tone> tops) {
        Shape shape = outline(plate);
        float cold = this.opened ? COLD : 0;
        double thick = 0.02 + 0.075 * Math.clamp(1.2 - this.fromTear(plate.getFirst().x(), plate.getFirst().y()) / 6, 0, 1);
        this.tones.add(new Tone(AffineTransform.getTranslateInstance(0, thick).createTransformedShape(shape), Tones.toward(SIDE, COLD_SIDE, cold)));
        Color body = Tones.toward(PLATE[(int) (Noise.of(seed, 450) * PLATE.length) % PLATE.length], COLD_PLATE, cold);
        tops.add(new Tone(shape, body));
        for (int i = 0; i < plate.size(); i++) {
            this.light(plate.get(i), plate.get((i + 1) % plate.size()), body, tops);
        }
    }

    /** An edge toward the level's light catches it, near the tear more than far out. */
    private void light(Corner p, Corner q, Color body, List<Tone> tops) {
        double length = Math.hypot(q.x() - p.x(), q.y() - p.y());
        if (length < 0.25) {
            return;
        }
        double nx = (q.y() - p.y()) / length;
        double ny = (p.x() - q.x()) / length;
        double out = this.fromTear((p.x() + q.x()) / 2, (p.y() + q.y()) / 2);
        double lit = Math.clamp(-nx * 0.6 - ny * 0.7, 0, 1) * (0.3 + 0.7 * Math.clamp(1.15 - out / 6.5, 0, 1));
        if (lit > 0.15) {
            double in = 0.055 * lit;
            Color edge = Tones.toward(EDGE, COLD_EDGE, this.opened ? COLD : 0);
            tops.add(new Tone(FlatShapes.polygon(new double[] {p.x(), p.y()}, new double[] {q.x(), q.y()},
                    new double[] {q.x() - nx * in, q.y() - ny * in}, new double[] {p.x() - nx * in, p.y() - ny * in}),
                    Tones.toward(body, edge, (float) (0.32 * lit))));
        }
    }

    /** The gaps between plate {@code a}, {@code whole} up to the middle of each, and those after it. */
    private void keepGaps(List<Corner> whole, int a) {
        for (int i = 0; i < whole.size(); i++) {
            Corner from = whole.get(i);
            Corner to = whole.get((i + 1) % whole.size());
            if (from.behind() > a) {
                double x = (from.x() + to.x()) / 2;
                double y = (from.y() + to.y()) / 2;
                double length = Math.max(1e-6, Math.hypot(to.x() - from.x(), to.y() - from.y()));
                double half = (this.gapAt(x, y) * 0.5 + 0.012) / length;
                double nx = (to.y() - from.y()) * half;
                double ny = (from.x() - to.x()) * half;
                this.gaps.add(new Gap(FlatShapes.polygon(new double[] {from.x() + nx, from.y() + ny}, new double[] {to.x() + nx, to.y() + ny},
                        new double[] {to.x() - nx, to.y() - ny}, new double[] {from.x() - nx, from.y() - ny}), x, y, this.fromTear(x, y)));
            }
        }
    }
}
