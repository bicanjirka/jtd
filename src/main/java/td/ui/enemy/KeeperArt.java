package td.ui.enemy;

import td.path.Vec2;
import td.ui.being.BeingPainter;
import td.ui.paint.BossLooks;
import td.ui.paint.Easing;
import td.ui.paint.FlatShapes;
import td.ui.paint.Glows;
import td.ui.paint.Noise;
import td.ui.render.EnemyLook;
import td.ui.render.GlassTurnDraw;
import td.ui.render.KeeperBossDraw;
import td.ui.render.SandBurstDraw;
import td.ui.render.SandBurstDraw.Place;
import td.ui.render.SandHumpsDraw;
import td.ui.render.SandPoolDraw;
import td.ui.render.SandRiseDraw;
import td.ui.render.StandScorchDraw;
import td.ui.render.StasisPaneDraw;
import td.ui.render.TimeTailDraw;
import td.ui.render.TurnAboutDraw;
import td.ui.render.TurnedBodyDraw;
import td.ui.render.WindDialDraw;
import td.util.ThreadConfined;

import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.Stroke;
import java.awt.geom.Ellipse2D;
import java.awt.geom.Line2D;
import java.awt.geom.Path2D;
import java.util.ArrayList;
import java.util.List;

/**
 * Paints the Keeper's time as sand: streams of it along the lanes, sand drawn back up into what fell and curling round what
 * turned about, sand breaking up where what it calls comes in, what time turns back cast in it, the Keeper wound forward
 * in gold under a spinning clock face, and the place it stood scorched pale after. The frame it stands in and its glass
 * are {@link KeeperGlassArt}'s.
 */
@ThreadConfined(value = ThreadConfined.Owner.EVENT_DISPATCH_THREAD)
final class KeeperArt {

    static final Color SAND = BossLooks.of(EnemyLook.KEEPER).light(false);
    static final Color GRAIN = BeingPainter.mix(BossLooks.of(EnemyLook.KEEPER).lastLight(), Color.WHITE, 0.35);
    /** Sand in its own shade. */
    static final Color DEEP = BeingPainter.mix(SAND, BossLooks.of(EnemyLook.KEEPER).material().dark(), 0.7);
    /** Time run forward, in the full gold of the last light. */
    private static final Color FORWARD = BossLooks.of(EnemyLook.KEEPER).lastLight();
    /** Spreads clods round a spot, so no two fly or climb in line. */
    private static final double GOLDEN = 0.618034;
    /** How high what lies round a spot looks, to a unit across. */
    private static final double FLAT = 0.5;
    private static final int CURL_POINTS = 14;
    private static final int CLODS = 8;
    private static final double CLODS_LAND = 0.6;
    /** How far out clods start that fly up round what comes in, clear of it, as a share of their reach. */
    private static final double CLEAR = 0.35;
    /** The edge of spilt sand, {@link #FLAT} not yet in it: how far it lies in each direction, three tongues run out. */
    private static final double[] SPILT = {0.84, 1.02, 0.96, 0.76, 0.78, 1.0, 1.1, 0.92, 0.74, 0.86, 0.98, 0.94};
    private static final int DIAL_HOURS = 12;
    /** Where along a stream it is thickest, and how far out of its middle its lit side begins. */
    private static final double SWELLS = 0.12;
    private static final double LIT_FROM = 0.15;
    /** A stream along few points is cut in this many steps, so it still swells and thins. */
    private static final int LEAST_STEPS = 14;

    private KeeperArt() {
    }

    static void paintOf(Graphics2D g2, KeeperBossDraw draw, int scale) {
        switch (draw) {
            case TimeTailDraw tail -> paintTail(g2, tail);
            case SandRiseDraw rise -> paintRise(g2, rise);
            case GlassTurnDraw glass -> KeeperGlassArt.paintTurn(g2, glass);
            case TurnAboutDraw curl -> paintCurl(g2, curl);
            case SandBurstDraw burst -> paintBurst(g2, burst);
            case SandHumpsDraw humps -> paintHumps(g2, humps.burst());
            case SandPoolDraw pool -> paintPool(g2, pool);
            case StandScorchDraw scorch -> paintScorch(g2, scorch, scale);
            case TurnedBodyDraw turned -> EnemySprites.paintFlat(g2, turned.body(), toneOf(turned.sand()), turned.strength());
            case StasisPaneDraw pane -> KeeperGlassArt.paintPane(g2, pane);
            case WindDialDraw dial -> paintWindDial(g2, dial, scale);
        }
    }

    private static Color toneOf(TurnedBodyDraw.Sand sand) {
        return switch (sand) {
            case COPY -> DEEP;
            case CAST -> SAND;
            case FORWARD -> FORWARD;
        };
    }

    /** A flat clock face: a faint disc, a bright rim, the hours as short ticks, and two hands spun on round it. */
    private static void paintWindDial(Graphics2D g2, WindDialDraw dial, int scale) {
        double r = dial.reach();
        Glows.paint(g2, dial.x(), dial.y(), r * 1.6, SAND, 0.25 * dial.alpha());
        g2.setColor(EnemyEffects.faded(GRAIN, 0.14 * dial.alpha()));
        g2.fill(new Ellipse2D.Double(dial.x() - r, dial.y() - r, 2 * r, 2 * r));
        Stroke stroke = g2.getStroke();
        g2.setStroke(new BasicStroke(BossShapes.stroke(g2, scale * 0.03f), BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
        g2.setColor(EnemyEffects.faded(GRAIN, 0.85 * dial.alpha()));
        g2.draw(new Ellipse2D.Double(dial.x() - r, dial.y() - r, 2 * r, 2 * r));
        g2.setColor(EnemyEffects.faded(SAND, 0.7 * dial.alpha()));
        for (int i = 0; i < DIAL_HOURS; i++) {
            double angle = 2 * Math.PI * i / DIAL_HOURS;
            double cos = Math.cos(angle);
            double sin = Math.sin(angle);
            g2.draw(new Line2D.Double(dial.x() + cos * r * 0.78, dial.y() + sin * r * 0.78, dial.x() + cos * r * 0.92, dial.y() + sin * r * 0.92));
        }
        double minute = 2 * Math.PI * dial.turned() - Math.PI / 2;
        double hour = 2 * Math.PI * dial.turned() / DIAL_HOURS - Math.PI / 2;
        g2.setColor(EnemyEffects.faded(GRAIN, dial.alpha()));
        g2.draw(new Line2D.Double(dial.x(), dial.y(), dial.x() + Math.cos(minute) * r * 0.8, dial.y() + Math.sin(minute) * r * 0.8));
        g2.setStroke(new BasicStroke(BossShapes.stroke(g2, scale * 0.05f), BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
        g2.draw(new Line2D.Double(dial.x(), dial.y(), dial.x() + Math.cos(hour) * r * 0.5, dial.y() + Math.sin(hour) * r * 0.5));
        g2.setStroke(stroke);
    }

    /** A pale scar of fused sand where it stood. */
    private static void paintScorch(Graphics2D g2, StandScorchDraw scorch, int scale) {
        Glows.paint(g2, scorch.x(), scorch.y(), scorch.reach(), GRAIN, 0.16 * scorch.alpha());
        Stroke stroke = g2.getStroke();
        g2.setStroke(new BasicStroke(BossShapes.stroke(g2, scale * 0.025f)));
        g2.setColor(EnemyEffects.faded(GRAIN, 0.35 * scorch.alpha()));
        double r = scorch.reach() * 0.45;
        g2.draw(new Ellipse2D.Double(scorch.x() - r, scorch.y() - r, 2 * r, 2 * r));
        g2.setStroke(stroke);
    }

    /**
     * A stream of sand round the enemy, from the way it went to the way it goes now, swept {@code share} of the way round,
     * thickest at its head; it runs dry as the turn ends.
     */
    private static void paintCurl(Graphics2D g2, TurnAboutDraw curl) {
        double swept = Math.PI * Easing.inOut(Math.min(1.0, curl.share() * 1.4));
        double left = Math.min(1.0, curl.share() * 6) * (1 - Math.pow(curl.share(), 3));
        double from = curl.heading() + Math.PI;
        List<Vec2> line = new ArrayList<>(CURL_POINTS + 1);
        for (int i = CURL_POINTS; i >= 0; i--) {
            double angle = from + swept * i / CURL_POINTS;
            line.add(new Vec2(curl.x() + curl.radius() * Math.cos(angle), curl.y() + curl.radius() * Math.sin(angle)));
        }
        paintStream(g2, line, curl.radius() * 0.42 * left, curl.alpha());
    }

    private static void paintTail(Graphics2D g2, TimeTailDraw tail) {
        paintStream(g2, tail.line(), tail.width(), tail.alpha());
        Vec2 end = tail.line().getLast();
        double r = tail.width() * 0.95 * tail.grain();
        AuraShapes.fill(g2, DEEP, tail.alpha(), FlatShapes.diamond(end.x(), end.y(), r, r));
        AuraShapes.fill(g2, GRAIN, tail.alpha(), FlatShapes.polygon(new double[] {end.x(), end.y() - r}, new double[] {end.x() + r, end.y()},
                new double[] {end.x() - r, end.y()}));
    }

    /** Sand running along {@code line}, {@code wide} just past its start and thinning to nothing at its end, one side of it lit. */
    private static void paintStream(Graphics2D g2, List<Vec2> line, double wide, double alpha) {
        int steps = Math.max(LEAST_STEPS, line.size() - 1);
        double[][] left = new double[steps + 1][];
        double[][] middle = new double[steps + 1][];
        double[][] right = new double[steps + 1][];
        for (int i = 0; i <= steps; i++) {
            Vec2 at = along(line, (double) i / steps);
            Vec2 before = along(line, (i - 1.0) / steps);
            Vec2 after = along(line, (i + 1.0) / steps);
            double dx = after.x() - before.x();
            double dy = after.y() - before.y();
            double length = Math.max(1e-6, Math.hypot(dx, dy));
            double half = wide / 2 * thickness((double) i / steps) / length;
            left[i] = new double[] {at.x() - dy * half, at.y() + dx * half};
            middle[i] = new double[] {at.x() + dy * half * LIT_FROM, at.y() - dx * half * LIT_FROM};
            right[i] = new double[] {at.x() + dy * half, at.y() - dx * half};
        }
        AuraShapes.fill(g2, SAND, alpha, between(left, right));
        AuraShapes.fill(g2, GRAIN, alpha, between(middle, right));
    }

    /** The place {@code share} of the way through {@code line}'s points. */
    private static Vec2 along(List<Vec2> line, double share) {
        double at = Easing.clamp01(share) * (line.size() - 1);
        int i = Math.min((int) at, line.size() - 2);
        Vec2 from = line.get(i);
        Vec2 to = line.get(i + 1);
        return new Vec2(from.x() + (to.x() - from.x()) * (at - i), from.y() + (to.y() - from.y()) * (at - i));
    }

    /** How thick a stream is {@code along} its way, 0 to 1. */
    private static double thickness(double along) {
        return along < SWELLS ? Math.sqrt(along / SWELLS) : Math.pow((1 - along) / (1 - SWELLS), 0.75);
    }

    private static Path2D.Double between(double[][] one, double[][] other) {
        Path2D.Double band = AuraShapes.path();
        for (double[] at : one) {
            FlatShapes.to(band, at[0], at[1]);
        }
        for (int i = other.length - 1; i >= 0; i--) {
            band.lineTo(other[i][0], other[i][1]);
        }
        band.closePath();
        return band;
    }

    /** Clods fly out of sand breaking up in a low arc and lie, then sink with the pool they lie in. */
    private static void paintBurst(Graphics2D g2, SandBurstDraw burst) {
        double t = burst.share();
        double reach = burst.reach();
        double sunk = 1 - Easing.inOut(0.7, 1, t);
        SolidPieces clods = new SolidPieces();
        double flown = Math.min(1, t / CLODS_LAND);
        double from = burst.place() == Place.ROUND ? CLEAR : 0;
        for (int i = 0; i < CLODS; i++) {
            double turn = i * GOLDEN % 1.0 * EnemyEffects.TAU;
            double far = reach * (from + (0.45 + 0.5 * Noise.of(i + 11) - from) * Easing.out(flown));
            double high = Math.sin(Math.PI * flown) * reach * (0.3 + 0.35 * Noise.of(i + 41));
            double r = reach * (0.035 + 0.06 * Noise.of(i + 51)) * Math.min(1, t * 8) * sunk;
            addClod(clods, burst.x() + Math.cos(turn) * far, burst.y() + Math.sin(turn) * far * FLAT - high, r, turn + 5 * flown, i);
        }
        clods.paint(g2, SAND, DEEP, burst.alpha());
    }

    /** The ground breaking up: sand leaps in a few humps and falls back, highest to the sides where something comes in. */
    private static void paintHumps(Graphics2D g2, SandBurstDraw burst) {
        boolean round = burst.place() == Place.ROUND;
        double leap = Math.sin(Math.PI * Math.sqrt(Math.min(1, burst.share() * 1.7)));
        AuraShapes.fill(g2, DEEP, burst.alpha(), round ? splash(burst, 0.8, 0.46 * leap, 5, 17) : splash(burst, 0.4, 0.6 * leap, 3, 17));
        AuraShapes.fill(g2, SAND, burst.alpha(), round ? splash(burst, 0.68, 0.3 * leap, 4, 44) : splash(burst, 0.32, 0.38 * leap, 2, 44));
    }

    /** Sand thrown up in {@code humps} unlike one another, {@code wide} to each side of the spot and up to {@code high}. */
    private static Path2D.Double splash(SandBurstDraw burst, double wide, double high, int humps, int seed) {
        double reach = burst.reach();
        boolean round = burst.place() == Place.ROUND;
        double leans = round ? 0.9 : 1 + 0.7 * high;
        Path2D.Double sheet = AuraShapes.path();
        sheet.moveTo(burst.x() - wide * reach, burst.y());
        double foot = -1;
        for (int i = 1; i <= humps; i++) {
            double next = i == humps ? 1 : 2 * (i - 0.25 + 0.5 * Noise.of(seed, i)) / humps - 1;
            double top = (foot + next) / 2;
            double peak = high * (0.35 + 1.1 * Noise.of(seed, i + 9)) * (round ? 0.6 + 0.8 * top * top : 1 - 0.4 * top * top);
            double notch = i == humps ? 0 : high * 0.3;
            sheet.quadTo(burst.x() + top * wide * leans * reach, burst.y() - 1.6 * peak * reach, burst.x() + next * wide * reach,
                    burst.y() - notch * reach);
            foot = next;
        }
        sheet.quadTo(burst.x(), burst.y() + Math.min(wide * FLAT, high) * reach, burst.x() - wide * reach, burst.y());
        sheet.closePath();
        return sheet;
    }

    /** Sand climbs it clod by clod out of the pool at its foot, each lost in it as it comes up. */
    private static void paintRise(Graphics2D g2, SandRiseDraw rise) {
        double t = rise.share();
        double reach = rise.reach();
        SolidPieces clods = new SolidPieces();
        for (int i = 0; i < CLODS; i++) {
            double climbed = Easing.clamp01((t - 0.4 * i / CLODS) / 0.6);
            double turn = i * GOLDEN % 1.0 * EnemyEffects.TAU + 3.5 * climbed;
            double out = reach * (0.5 - 0.3 * Easing.inOut(climbed));
            double r = reach * (0.05 + 0.06 * Noise.of(i + 61)) * Math.sin(Math.PI * Math.sqrt(climbed));
            addClod(clods, rise.x() + Math.cos(turn) * out, rise.y() + Math.sin(turn) * out * FLAT - reach * climbed * climbed * (0.6 + 0.4 * Noise.of(i)),
                    r, turn, i);
        }
        clods.paint(g2, SAND, DEEP, rise.alpha());
    }

    private static void addClod(SolidPieces clods, double x, double y, double r, double turn, int seed) {
        if (r > 0) {
            clods.add(r * 0.7, AuraShapes.stone(x, y, r, turn, seed));
        }
    }

    /** Sand spilt flat, its light lying to one side of it, so no even rim shows. */
    private static void paintPool(Graphics2D g2, SandPoolDraw pool) {
        double r = pool.reach();
        AuraShapes.fill(g2, DEEP, pool.alpha(), spill(pool.x(), pool.y(), r, 0));
        AuraShapes.fill(g2, SAND, pool.alpha(), spill(pool.x() - r * 0.1, pool.y() - r * 0.07, r * 0.8, 1));
    }

    /** A spill about {@code r} wide, its edge begun {@code turned} steps round. */
    private static Path2D.Double spill(double x, double y, double r, int turned) {
        int n = SPILT.length;
        double[][] on = new double[n][];
        for (int i = 0; i < n; i++) {
            double angle = i * EnemyEffects.TAU / n;
            double far = r * SPILT[(i + turned) % n];
            on[i] = new double[] {x + Math.cos(angle) * far, y + Math.sin(angle) * far * FLAT};
        }
        Path2D.Double edge = AuraShapes.path();
        edge.moveTo((on[n - 1][0] + on[0][0]) / 2, (on[n - 1][1] + on[0][1]) / 2);
        for (int i = 0; i < n; i++) {
            double[] next = on[(i + 1) % n];
            edge.quadTo(on[i][0], on[i][1], (on[i][0] + next[0]) / 2, (on[i][1] + next[1]) / 2);
        }
        edge.closePath();
        return edge;
    }
}
