package td.ui.enemy;

import td.ui.being.BeingPainter;
import td.ui.paint.BoltShapes;
import td.ui.paint.BossLook;
import td.ui.paint.BossLooks;
import td.ui.paint.Easing;
import td.ui.paint.FlatShapes;
import td.ui.paint.MarkerLooks;
import td.ui.paint.SceneLight;
import td.ui.paint.StillPictures;
import td.ui.render.EnemyLook;
import td.ui.render.MarkerLook;
import td.ui.render.WardenAmberDraw;
import td.ui.render.WardenBossDraw;
import td.ui.render.WardenCombDraw;
import td.ui.render.WardenCordDraw;
import td.ui.render.WardenDropDraw;
import td.ui.render.WardenFlightDraw;
import td.ui.render.WardenHoneyDraw;
import td.ui.render.WardenThreadDraw;
import td.util.ThreadConfined;

import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.Shape;
import java.awt.Stroke;
import java.awt.geom.AffineTransform;
import java.awt.geom.Area;
import java.awt.geom.Ellipse2D;
import java.awt.geom.Line2D;
import java.awt.geom.Path2D;
import java.awt.geom.Rectangle2D;
import java.util.Comparator;
import java.util.function.DoubleUnaryOperator;
import java.util.stream.IntStream;

/**
 * Paints the Warden's comb, the threads to her attendants, the cords of her feeders, the amber she sheds and the block
 * that closes over her. The comb, threads and cords are signals: flat, in one fixed
 * light, whatever the camera's angle.
 */
@ThreadConfined(value = ThreadConfined.Owner.EVENT_DISPATCH_THREAD)
final class WardenArt {

    private static final BossLook LOOK = BossLooks.of(EnemyLook.WARDEN);
    private static final Color AMBER = LOOK.material().lit();
    private static final Color AMBER_EDGE = LOOK.material().dark();
    private static final Color FED = MarkerLooks.color(MarkerLook.BLEEDING);
    private static final Color HUSK = BeingPainter.mix(AMBER_EDGE, LOOK.dark(), 0.55);
    private static final Color SHINE = BeingPainter.mix(AMBER, Color.WHITE, 0.6);
    private static final Color POOLED = BeingPainter.mix(AMBER, Color.WHITE, 0.14);
    private static final Color WAX = LOOK.lastLight();
    private static final Color SPENT = BeingPainter.mix(AMBER_EDGE, LOOK.dark(), 0.5);
    /** Where each cell of the ring stands beside the one she lies on, in cell widths, clockwise from the top. */
    private static final double[][] CELLS = ring();
    private static final double SQRT3 = Math.sqrt(3);
    private static final float THREAD_WIDTH = 0.03f;
    /** A cord's half breadth at the feeder and at the shell, and its dark edge past that, in cells. */
    private static final double CORD_THIN = 0.018;
    private static final double CORD_BROAD = 0.028;
    private static final double CORD_EDGE = 0.026;
    /** How flat honey on the shell or on the ground shows. */
    private static final double LIES = 0.55;
    private static final int POOL_SEED = 5;
    private static final int CORD_JOINTS = 48;
    private static final double CORD_LEAST = 0.02;
    /** The drops down a cord, how far each runs before and behind its middle as a share of the cord, and how much it swells and lights it. */
    private static final int CORD_DROPS = 2;
    private static final double DROP_HEAD = 0.05;
    private static final double DROP_TAIL = 0.22;
    private static final double DROP_SWELLS = 0.05;
    private static final double DROP_LIT = 0.05;
    /** The outline of the lump that closes over her, in its own radii round the middle of its foot. */
    private static final Area LUMP = new Area(BeingPainter.silhouette(WardenBeing.lump(), 0, 1, 0));
    /** The amber's front along her, from her sting to past her crown: where it stands at first and at last. */
    private static final double FRONT_FROM = -0.7;
    private static final double FRONT_TO = 1.5;
    /** Its corners, each how far behind its foremost and how far across her; it lies back to {@link #FRONT_WIDE} either side. */
    private static final double[][] FRONT = {{0.6, -1.7}, {0, -0.34}, {0.08, 0.42}, {0.6, 1.7}};
    private static final double FRONT_WIDE = 1.7;
    /** What lies over all of the lump once its place is quiet, and how much of the lump it hides: she still shows in it. */
    private static final Shape WHOLE = EnemyHiddenArt.outerEdge(LUMP);
    private static final Color DUSK = new Color(0x160D06);
    private static final double DUSKY = 0.63;
    /** The front's lit edge and the dark one before it. */
    private static final double FRONT_LIT = 0.07;
    private static final double FRONT_DARK = 0.06;

    private WardenArt() {
    }

    static void paintOf(Graphics2D g2, WardenBossDraw draw, int scale) {
        switch (draw) {
            case WardenCombDraw comb -> StillPictures.paint(g2, comb, () -> reach(comb), g -> paintComb(g, comb));
            case WardenThreadDraw thread -> paintThread(g2, thread, scale);
            case WardenCordDraw cord -> paintCord(g2, cord, scale);
            case WardenHoneyDraw honey -> paintHoney(g2, honey, scale);
            case WardenAmberDraw block -> StillPictures.paint(g2, block, () -> reach(block), g -> paintBlock(g, block));
            case WardenDropDraw drop -> paintDrop(g2, drop);
            case WardenFlightDraw flight -> paintFlight(g2, flight);
        }
    }

    /** The cells of the rings round the middle one, ordered clockwise from straight up. */
    private static double[][] ring() {
        return IntStream.rangeClosed(-2, 2).boxed()
                .flatMap(q -> IntStream.rangeClosed(-2, 2).mapToObj(r -> new int[] {q, r}))
                .filter(c -> {
                    int far = Math.max(Math.abs(c[0]), Math.max(Math.abs(c[1]), Math.abs(c[0] + c[1])));
                    return far == 1 || far == 2;
                })
                .map(c -> new double[] {c[0] + c[1] / 2.0, Math.sqrt(3) / 2 * c[1]})
                .sorted(Comparator.comparingDouble(WardenArt::clockwise).thenComparingDouble(c -> Math.hypot(c[0], c[1])))
                .toArray(double[][]::new);
    }

    private static double clockwise(double[] at) {
        double turn = Math.atan2(at[0], -at[1]);
        return turn < -1e-9 ? turn + 2 * Math.PI : turn;
    }

    /** The box round {@code comb}: two rings of cells round the middle one, and the line round each. */
    private static Rectangle2D reach(WardenCombDraw comb) {
        double out = comb.cell() * 2.75;
        return new Rectangle2D.Double(comb.x() - out, comb.y() - out, out * 2, out * 2);
    }

    private static void paintComb(Graphics2D g2, WardenCombDraw comb) {
        float filledCells = comb.filled() * WardenCombDraw.CELLS;
        Stroke stroke = g2.getStroke();
        g2.setStroke(new BasicStroke(BossShapes.stroke(g2, comb.cell() * 0.08f)));
        for (int i = 0; i < CELLS.length; i++) {
            double cx = comb.x() + CELLS[i][0] * comb.cell();
            double cy = comb.y() + CELLS[i][1] * comb.cell();
            Shape hex = FlatShapes.polygon(FlatShapes.hexagon(cx, cy, comb.cell() / SQRT3 * 0.9, Math.PI / 6, 1));
            float red = Math.clamp(comb.fed() - (CELLS.length - 1 - i), 0f, 1f);
            boolean fed = red > 0f;
            float full = fed ? red : Math.clamp(filledCells - i, 0f, 1f);
            Color fill = fed ? FED : AMBER;
            if (full > 0f) {
                g2.setColor(EnemyEffects.faded(BeingPainter.mix(fill, HUSK, comb.husk()), comb.alpha() * (0.35f + 0.6f * full)));
                g2.fill(hex);
            } else if (comb.stopped() || comb.husk() > 0f) {
                g2.setColor(EnemyEffects.faded(LOOK.dark(), comb.alpha() * 0.75f));
                g2.fill(hex);
            }
            g2.setColor(EnemyEffects.faded(BeingPainter.mix(AMBER_EDGE, HUSK, comb.husk()), comb.alpha() * 0.9f));
            g2.draw(hex);
        }
        g2.setStroke(stroke);
    }

    private static void paintThread(Graphics2D g2, WardenThreadDraw thread, int scale) {
        Stroke stroke = g2.getStroke();
        g2.setStroke(new BasicStroke(BossShapes.stroke(g2, THREAD_WIDTH * scale), BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
        g2.setColor(EnemyEffects.faded(WAX, thread.alpha()));
        g2.draw(new Line2D.Float(thread.fromX(), thread.fromY(), thread.toX(), thread.toY()));
        g2.setStroke(stroke);
    }

    /**
     * A cord of honey sagging from the feeder to the shell, thin at the feeder and broader at the shell, with long drops swelling it on their way down to her; a cut one gone dark, its free end whipping back towards the feeder.
     */
    private static void paintCord(Graphics2D g2, WardenCordDraw cord, int scale) {
        double dx = cord.toX() - cord.fromX();
        double dy = cord.toY() - cord.fromY();
        double length = Math.hypot(dx, dy);
        double reach = Easing.out(cord.drawn()) * (1 - Easing.out(cord.cut()));
        if (length < 1 || reach < CORD_LEAST) {
            return;
        }
        double out = Math.sin(Math.PI * cord.cut()) * length * 0.3 + cord.bow();
        double midX = cord.fromX() + dx * 0.5 - dy / length * out;
        double midY = cord.fromY() + dy * 0.5 + dx / length * out;
        double[][] line = new double[CORD_JOINTS + 1][];
        for (int i = 0; i <= CORD_JOINTS; i++) {
            double t = reach * i / CORD_JOINTS;
            double u = 1 - t;
            line[i] = new double[] {u * u * cord.fromX() + 2 * u * t * midX + t * t * cord.toX(), u * u * cord.fromY() + 2 * u * t * midY + t * t * cord.toY()};
        }
        boolean held = cord.cut() <= 0f;
        double thin = held ? 1 : 1 - cord.cut();
        double edge = CORD_EDGE * scale * thin;
        DoubleUnaryOperator half = t -> thin * scale * (cordHalf(t * reach) + (held ? DROP_SWELLS * drop(t * reach, cord.flow()) : 0));
        fill(g2, HUSK, cord.alpha(), BoltShapes.band(line, t -> half.applyAsDouble(t) + edge));
        fill(g2, BeingPainter.mix(AMBER, SPENT, cord.cut()), cord.alpha(), BoltShapes.band(line, half));
        if (held) {
            fill(g2, SHINE, cord.alpha(), BoltShapes.band(line, t -> scale * DROP_LIT * Math.max(0, drop(t * reach, cord.flow()) - 0.25)));
        }
    }

    /** A flat puddle of honey with a dark edge; on the shell, where it lies on amber, it is lighter than that. */
    private static void paintHoney(Graphics2D g2, WardenHoneyDraw honey, int scale) {
        double reach = honey.reach() * Easing.out(Math.min(1, honey.share())) * Math.max(1, honey.share());
        double edge = Math.min(reach, CORD_EDGE * scale);
        fill(g2, HUSK, honey.alpha(), puddle(honey, reach));
        fill(g2, honey.fed() ? POOLED : AMBER, honey.alpha(), puddle(honey, reach - edge));
    }

    private static Shape puddle(WardenHoneyDraw honey, double reach) {
        Path2D.Double puddle = AuraShapes.path();
        AuraShapes.addPool(puddle, 0, 0, reach, POOL_SEED);
        AffineTransform flat = AffineTransform.getTranslateInstance(honey.x(), honey.y());
        flat.scale(1, LIES);
        return flat.createTransformedShape(puddle);
    }

    /** Half a cord's breadth {@code t} of the way to her, in cells. */
    private static double cordHalf(double t) {
        return CORD_THIN + (CORD_BROAD - CORD_THIN) * t;
    }

    /** How much of a drop is {@code t} of the way down a cord, 0 to 1: long, its head blunt towards her and its tail drawn out. */
    private static double drop(double t, float flow) {
        double most = 0;
        for (int i = 0; i < CORD_DROPS; i++) {
            double ahead = t - (i + flow) / CORD_DROPS;
            double far = ahead > 0 ? ahead / DROP_HEAD : -ahead / DROP_TAIL;
            most = Math.max(most, far < 1 ? (1 - far * far) * (1 - far * far) : 0);
        }
        // One comes out of the feeder and goes into the shell small.
        return most * Math.min(1, Math.min(t, 1 - t) * 8);
    }

    private static void fill(Graphics2D g2, Color color, double alpha, Shape shape) {
        g2.setColor(EnemyEffects.faded(color, alpha));
        g2.fill(shape);
    }

    /**
     * The lump of amber she lay sealed in, coming over her from her sting to her crown: behind its front it is as it will stay, before
     * it she lies bare. Its place gone quiet, it is a darker gold.
     */
    private static void paintBlock(Graphics2D g2, WardenAmberDraw block) {
        double radius = block.size() / 2;
        AffineTransform board = g2.getTransform();
        g2.translate(block.x(), block.y());
        if (block.share() < 1f) {
            BeingPainter.paint(g2, WardenBeing.uncovered(block.heading()), 0, radius, SceneLight.none(), 0);
            double front = FRONT_FROM + (FRONT_TO - FRONT_FROM) * block.share();
            Shape clip = g2.getClip();
            g2.clip(come(front, -FRONT_WIDE, block.heading(), radius));
            BeingPainter.paint(g2, WardenBeing.entombed(block.heading()), 0, radius, SceneLight.none(), 0);
            g2.setClip(clip);
            fill(g2, AmberLump.DARK, 1, edge(front + FRONT_DARK, front, block.heading(), radius));
            fill(g2, AmberLump.LIGHT, 1, edge(front, front - FRONT_LIT, block.heading(), radius));
        } else {
            BeingPainter.paint(g2, WardenBeing.entombed(block.heading()), 0, radius, SceneLight.none(), 0);
        }
        if (block.quiet() > 0f) {
            fill(g2, DUSK, DUSKY * block.quiet(), AffineTransform.getScaleInstance(radius, radius).createTransformedShape(WHOLE));
        }
        g2.setTransform(board);
    }

    /** What of the lump lies between a front at {@code to} and one at {@code from}. */
    private static Shape edge(double to, double from, double heading, double radius) {
        Area strip = new Area(come(to, from, heading, 1));
        strip.intersect(LUMP);
        return AffineTransform.getScaleInstance(radius, radius).createTransformedShape(strip);
    }

    /** Where the amber has come between a front at {@code from} and one at {@code to}, over one who lies headed {@code heading}. */
    private static Shape come(double to, double from, double heading, double radius) {
        double[][] corners = new double[2 * FRONT.length][];
        for (int i = 0; i < FRONT.length; i++) {
            corners[i] = new double[] {to - FRONT[i][0], FRONT[i][1]};
            corners[corners.length - 1 - i] = new double[] {from - FRONT[i][0], FRONT[i][1]};
        }
        AffineTransform along = AffineTransform.getScaleInstance(radius, radius);
        along.translate(0, -BeingPainter.LIFT * WardenBeing.HELD_Z);
        along.rotate(heading);
        return along.createTransformedShape(FlatShapes.polygon(corners));
    }

    /** The box round {@code block} and its shadow. */
    private static Rectangle2D reach(WardenAmberDraw block) {
        double s = block.size();
        return new Rectangle2D.Double(block.x() - s, block.y() - s * 1.2, s * 2, s * 2.2);
    }

    /**
     * A tapering streak of wax from the tail to the flying attendant, its brighter core shorter, and two wing blades over its
     * back, beating as it goes.
     */
    private static void paintFlight(Graphics2D g2, WardenFlightDraw flight) {
        double dx = flight.toX() - flight.fromX();
        double dy = flight.toY() - flight.fromY();
        double length = Math.hypot(dx, dy);
        double cell = flight.cell();
        if (length >= 1) {
            double sideX = -dy / length;
            double sideY = dx / length;
            double wide = 0.17 * cell;
            g2.setColor(EnemyEffects.faded(WAX, 0.4 * flight.alpha()));
            g2.fill(FlatShapes.polygon(new double[] {flight.fromX(), flight.fromY()},
                    new double[] {flight.toX() + sideX * wide, flight.toY() + sideY * wide},
                    new double[] {flight.toX() - sideX * wide, flight.toY() - sideY * wide}));
            double coreX = flight.toX() - dx * 0.55;
            double coreY = flight.toY() - dy * 0.55;
            g2.setColor(EnemyEffects.faded(SHINE, 0.55 * flight.alpha()));
            g2.fill(FlatShapes.polygon(new double[] {coreX, coreY},
                    new double[] {flight.toX() + sideX * wide * 0.4, flight.toY() + sideY * wide * 0.4},
                    new double[] {flight.toX() - sideX * wide * 0.4, flight.toY() - sideY * wide * 0.4}));
        }
        double flap = Math.sin(2 * Math.PI * flight.beat()) * 0.6;
        double rootX = flight.toX();
        double rootY = flight.toY() - 0.38 * cell;
        double span = 0.42 * cell;
        double root = 0.08 * cell;
        g2.setColor(EnemyEffects.faded(SHINE, 0.85 * flight.alpha()));
        for (int side = -1; side <= 1; side += 2) {
            double tipX = rootX + side * span * Math.cos(flap);
            double tipY = rootY - span * Math.sin(flap) * 0.7;
            g2.fill(FlatShapes.polygon(new double[] {rootX, rootY - root}, new double[] {tipX, tipY - root * 0.5},
                    new double[] {tipX - side * root, tipY + root}, new double[] {rootX, rootY + root}));
        }
    }

    private static void paintDrop(Graphics2D g2, WardenDropDraw drop) {
        double s = drop.size();
        g2.setColor(EnemyEffects.faded(AMBER, 0.85 * drop.alpha()));
        g2.fill(new Ellipse2D.Double(drop.x() - s * 0.5, drop.y() - s * 0.35, s, s * 0.7));
        g2.setColor(EnemyEffects.faded(SHINE, drop.alpha()));
        g2.fill(new Ellipse2D.Double(drop.x() - s * 0.25, drop.y() - s * 0.25, s * 0.3, s * 0.2));
    }
}
