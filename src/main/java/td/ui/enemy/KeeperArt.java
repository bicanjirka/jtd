package td.ui.enemy;

import td.path.Vec2;
import td.ui.being.BeingPainter;
import td.ui.paint.BossLooks;
import td.ui.paint.Easing;
import td.ui.paint.Glows;
import td.ui.render.EnemyLook;
import td.ui.render.GlassTurnDraw;
import td.ui.render.KeeperBossDraw;
import td.ui.render.SandBurstDraw;
import td.ui.render.SandRiseDraw;
import td.ui.render.StandScorchDraw;
import td.ui.render.StasisDialDraw;
import td.ui.render.StasisPaneDraw;
import td.ui.render.TimeTailDraw;
import td.ui.render.TurnAboutDraw;
import td.ui.render.TurnedBodyDraw;
import td.ui.render.WindDialDraw;
import td.util.ThreadConfined;

import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.Shape;
import java.awt.Stroke;
import java.awt.geom.AffineTransform;
import java.awt.geom.Ellipse2D;
import java.awt.geom.Line2D;
import java.awt.geom.Path2D;
import java.util.List;

/**
 * Paints the Keeper's time: threads of sand along the lanes, sand drawn back up into what fell, its glass held up and
 * turned over, the sand curling round those that turned about with it, the sand thrown up where what it calls comes in,
 * what time turns back veiled grey and smeared, itself wound forward in gold under a spinning clock face, and its
 * stand: the pane it is held in and the dial round it while it stands, the place scorched pale after.
 */
@ThreadConfined(value = ThreadConfined.Owner.EVENT_DISPATCH_THREAD)
final class KeeperArt {

    private static final Color SAND = BossLooks.of(EnemyLook.KEEPER).light(false);
    private static final Color GRAIN = BeingPainter.mix(BossLooks.of(EnemyLook.KEEPER).lastLight(), Color.WHITE, 0.35);
    /** Time run forward, in the full gold of the last light. */
    private static final Color FORWARD = BossLooks.of(EnemyLook.KEEPER).lastLight();
    /** Sand gone grey: what is out of time. */
    private static final Color VEIL = BeingPainter.mix(BossLooks.of(EnemyLook.KEEPER).material().lit(), Color.GRAY, 0.6);
    /** The soft band under a thread, as wide as this many threads. */
    private static final float BAND = 3.2f;
    private static final int RISING_GRAINS = 16;
    /** Spreads the grains round the column, so no two climb in line. */
    private static final double GOLDEN = 0.618034;
    /** How wide the sand lies on the ground as it starts to gather, and the column it gathers into, as shares of its reach. */
    private static final double SPREAD = 0.5;
    private static final double COLUMN = 0.16;
    /** How many points a curl is drawn through, and how many grains spill from the glass as it turns. */
    private static final int CURL_POINTS = 14;
    private static final int SPILLED_GRAINS = 9;
    private static final int BURST_GRAINS = 14;
    private static final int DIAL_HOURS = 12;
    /** How many steps a thread thins to nothing in. */
    private static final int TAIL_STEPS = 5;

    private KeeperArt() {
    }

    static void paintOf(Graphics2D g2, KeeperBossDraw draw, int scale) {
        switch (draw) {
            case TimeTailDraw tail -> paintTail(g2, tail);
            case SandRiseDraw rise -> paintRise(g2, rise, scale);
            case GlassTurnDraw glass -> paintGlass(g2, glass, scale);
            case TurnAboutDraw curl -> paintCurl(g2, curl);
            case SandBurstDraw burst -> paintBurst(g2, burst, scale);
            case StasisDialDraw dial -> paintDial(g2, dial, scale);
            case StandScorchDraw scorch -> paintScorch(g2, scorch, scale);
            case TurnedBodyDraw turned -> paintTurned(g2, turned);
            case StasisPaneDraw pane -> paintPane(g2, pane, scale);
            case WindDialDraw dial -> paintWindDial(g2, dial, scale);
        }
    }

    /**
     * Its outline in one flat tone, grey out of time or gold wound forward, and the fainter outlines it came from behind
     * it, the farthest faintest.
     */
    private static void paintTurned(Graphics2D g2, TurnedBodyDraw draw) {
        Color tone = draw.forward() ? FORWARD : VEIL;
        float strength = draw.strength();
        float fades = draw.forward() ? 0.65f : 0.5f;
        for (int i = draw.echoes().size(); i > 0; i--) {
            EnemySprites.paintFlat(g2, draw.echoes().get(i - 1), tone, strength * (float) Math.pow(fades, i));
        }
        EnemySprites.paintFlat(g2, draw.body(), tone, strength);
    }

    /**
     * A tall flat many-sided pane round it, barely filled: its left facets in the sand's pale tone, its right in the
     * grain's, its upper left edge bright where the one light catches it, and the prism's front edge down its middle.
     * As it closes its edges rise one after another round from its top, and its fill and front edge come with the last.
     */
    private static void paintPane(Graphics2D g2, StasisPaneDraw pane, int scale) {
        double x = pane.x();
        double shoulder = (pane.foot() - pane.top()) * 0.2;
        double[] xs = {x, x + pane.reach(), x + pane.reach(), x, x - pane.reach(), x - pane.reach()};
        double[] ys = {pane.top(), pane.top() + shoulder, pane.foot() - shoulder, pane.foot(), pane.foot() - shoulder, pane.top() + shoulder};
        double edges = pane.closed() * xs.length;
        double whole = Math.clamp(edges - (xs.length - 1), 0.0, 1.0);
        if (whole > 0) {
            Path2D.Double outline = new Path2D.Double();
            outline.moveTo(xs[0], ys[0]);
            for (int i = 1; i < xs.length; i++) {
                outline.lineTo(xs[i], ys[i]);
            }
            outline.closePath();
            g2.setColor(EnemyEffects.faded(GRAIN, 0.1 * whole * pane.alpha()));
            g2.fill(outline);
        }
        Stroke stroke = g2.getStroke();
        g2.setStroke(new BasicStroke(BossShapes.stroke(g2, scale * 0.04f), BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
        for (int i = 0; i < xs.length && i < edges; i++) {
            int next = (i + 1) % xs.length;
            double drawn = Math.min(1.0, edges - i);
            boolean lit = i == xs.length - 1;
            g2.setColor(EnemyEffects.faded(i < 3 || lit ? GRAIN : SAND, (lit ? 0.95 : 0.6) * pane.alpha()));
            g2.draw(new Line2D.Double(xs[i], ys[i], xs[i] + (xs[next] - xs[i]) * drawn, ys[i] + (ys[next] - ys[i]) * drawn));
        }
        if (whole > 0) {
            g2.setColor(EnemyEffects.faded(SAND, 0.25 * whole * pane.alpha()));
            g2.draw(new Line2D.Double(x, ys[0], x, ys[3]));
        }
        g2.setStroke(stroke);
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

    /**
     * Brass ticks round it like the hours of a dial, those already lit burning in the last light; as a wave comes the
     * whole dial flares and goes dark again.
     */
    private static void paintDial(Graphics2D g2, StasisDialDraw dial, int scale) {
        double flare = (1 - dial.burst()) * dial.alpha();
        Stroke stroke = g2.getStroke();
        g2.setStroke(new BasicStroke(BossShapes.stroke(g2, scale * 0.02f)));
        g2.setColor(EnemyEffects.faded(SAND, (0.22 + 0.5 * flare) * dial.alpha()));
        double rim = dial.reach() * 0.78;
        g2.draw(new Ellipse2D.Double(dial.x() - rim, dial.y() - rim, 2 * rim, 2 * rim));
        g2.setStroke(new BasicStroke(BossShapes.stroke(g2, scale * 0.05f), BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
        double lit = dial.lit() * dial.ticks();
        for (int i = 0; i < dial.ticks(); i++) {
            double angle = 2 * Math.PI * i / dial.ticks() - Math.PI / 2;
            double cos = Math.cos(angle);
            double sin = Math.sin(angle);
            double on = Math.clamp(lit - i, 0.0, 1.0);
            g2.setColor(on > 0 || flare > 0 ? EnemyEffects.faded(GRAIN, Math.max(on, flare) * dial.alpha())
                    : EnemyEffects.faded(SAND, 0.45 * dial.alpha()));
            g2.draw(new Line2D.Double(dial.x() + cos * rim * 1.08, dial.y() + sin * rim * 1.08, dial.x() + cos * dial.reach(),
                    dial.y() + sin * dial.reach()));
        }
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
     * Grains thrown up and out from the spot in a low arc, each its own way and as far, settling into a ring on the
     * ground; a pool of light under them and a faint ring running out with them, all fading as they settle.
     */
    private static void paintBurst(Graphics2D g2, SandBurstDraw burst, int scale) {
        double fade = (1 - Math.pow(burst.share(), 3)) * burst.alpha();
        double out = Easing.inOut(Math.min(1.0, burst.share() * 1.6));
        double flight = Math.sin(Math.PI * Math.min(1.0, burst.share() * 1.6));
        Glows.paint(g2, burst.x(), burst.y(), burst.reach() * 0.9, SAND, 0.22 * fade);
        Stroke stroke = g2.getStroke();
        double ring = burst.reach() * out;
        g2.setStroke(new BasicStroke(BossShapes.stroke(g2, scale * 0.025f)));
        g2.setColor(EnemyEffects.faded(SAND, 0.35 * fade * (1 - out)));
        g2.draw(new Ellipse2D.Double(burst.x() - ring, burst.y() - ring * 0.5, 2 * ring, ring));
        g2.setStroke(stroke);
        double grain = Math.max(1.0, scale * 0.03);
        for (int i = 0; i < BURST_GRAINS; i++) {
            double turn = (i * GOLDEN % 1.0) * 2 * Math.PI;
            double far = burst.reach() * out * (0.45 + 0.55 * ((i * 0.37) % 1.0));
            double x = burst.x() + Math.cos(turn) * far;
            double y = burst.y() + Math.sin(turn) * far * 0.5 - flight * burst.reach() * (0.25 + 0.2 * ((i * 0.61) % 1.0));
            g2.setColor(EnemyEffects.faded(i % 3 == 0 ? GRAIN : SAND, fade));
            g2.fill(new Ellipse2D.Double(x - grain, y - grain, 2 * grain, 2 * grain));
        }
    }

    /**
     * A pale outline of an hourglass swung end over end about its waist, as strong as it is shown, and a thread of sand
     * spilling straight down from the waist as it goes.
     */
    private static void paintGlass(Graphics2D g2, GlassTurnDraw glass, int scale) {
        double strength = glass.strength() * glass.alpha();
        double reach = glass.reach();
        Path2D.Double outline = new Path2D.Double();
        for (int end = -1; end <= 1; end += 2) {
            outline.moveTo(0, 0);
            outline.curveTo(0.5 * reach, end * 0.15 * reach, 0.5 * reach, end * 0.85 * reach, 0.4 * reach, end * reach);
            outline.lineTo(-0.4 * reach, end * reach);
            outline.curveTo(-0.5 * reach, end * 0.85 * reach, -0.5 * reach, end * 0.15 * reach, 0, 0);
        }
        AffineTransform turned = AffineTransform.getTranslateInstance(glass.x(), glass.y());
        turned.rotate(Math.PI * Easing.inOut(glass.share()));
        Shape shape = turned.createTransformedShape(outline);
        Glows.paint(g2, glass.x(), glass.y(), reach * 1.2, SAND, 0.12 * strength);
        g2.setColor(EnemyEffects.faded(GRAIN, 0.12 * strength));
        g2.fill(shape);
        Stroke stroke = g2.getStroke();
        g2.setStroke(new BasicStroke(BossShapes.stroke(g2, scale * 0.03f), BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
        g2.setColor(EnemyEffects.faded(GRAIN, 0.8 * strength));
        g2.draw(shape);
        g2.setStroke(stroke);
        double grain = Math.max(1.0, scale * 0.03);
        for (int i = 0; i < SPILLED_GRAINS; i++) {
            double fall = (glass.seconds() * 0.9 + i * GOLDEN) % 1.0;
            double y = glass.y() + fall * reach * 0.9;
            g2.setColor(EnemyEffects.faded(i % 3 == 0 ? GRAIN : SAND, strength * (1 - fall)));
            g2.fill(new Ellipse2D.Double(glass.x() - grain, y - grain, 2 * grain, 2 * grain));
        }
    }

    /**
     * A thread of sand round the enemy, from the way it went to the way it goes now, swept {@code share} of the way round
     * with a bright grain at its head; it fades out as the turn ends.
     */
    private static void paintCurl(Graphics2D g2, TurnAboutDraw curl) {
        double swept = Math.PI * Easing.inOut(Math.min(1.0, curl.share() * 1.4));
        double strength = Math.min(1.0, curl.share() * 6) * (1 - Math.pow(curl.share(), 4)) * curl.alpha();
        double from = curl.heading() + Math.PI;
        Path2D.Double line = new Path2D.Double();
        double headX = curl.x() + curl.radius() * Math.cos(from);
        double headY = curl.y() + curl.radius() * Math.sin(from);
        line.moveTo(headX, headY);
        for (int i = 1; i <= CURL_POINTS; i++) {
            double angle = from + swept * i / CURL_POINTS;
            headX = curl.x() + curl.radius() * Math.cos(angle);
            headY = curl.y() + curl.radius() * Math.sin(angle);
            line.lineTo(headX, headY);
        }
        Stroke stroke = g2.getStroke();
        float width = curl.radius() * 0.16f;
        g2.setStroke(new BasicStroke(width * BAND, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
        g2.setColor(EnemyEffects.faded(SAND, 0.12 * strength));
        g2.draw(line);
        g2.setStroke(new BasicStroke(BossShapes.stroke(g2, width), BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
        g2.setColor(EnemyEffects.faded(SAND, 0.75 * strength));
        g2.draw(line);
        g2.setStroke(stroke);
        double r = width * 1.2;
        g2.setColor(EnemyEffects.faded(GRAIN, strength));
        g2.fill(new Ellipse2D.Double(headX - r, headY - r, 2 * r, 2 * r));
    }

    /**
     * A soft band and a thin bright thread over it, both thinning to nothing at the far end in a few steps, and the grain
     * there.
     */
    private static void paintTail(Graphics2D g2, TimeTailDraw tail) {
        List<Vec2> line = tail.line();
        Stroke stroke = g2.getStroke();
        int segments = line.size() - 1;
        int steps = Math.min(TAIL_STEPS, segments);
        Color band = EnemyEffects.faded(SAND, 0.1 * tail.alpha());
        Color thread = EnemyEffects.faded(SAND, 0.7 * tail.alpha());
        Path2D.Double piece = new Path2D.Double();
        for (int step = 0; step < steps; step++) {
            int from = segments * step / steps;
            int to = segments * (step + 1) / steps;
            float thin = 1f - (from + to) / (2f * segments);
            piece.reset();
            piece.moveTo(line.get(from).x(), line.get(from).y());
            for (int i = from + 1; i <= to; i++) {
                piece.lineTo(line.get(i).x(), line.get(i).y());
            }
            g2.setStroke(new BasicStroke(tail.width() * BAND * thin, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
            g2.setColor(band);
            g2.draw(piece);
            g2.setStroke(new BasicStroke(BossShapes.stroke(g2, tail.width() * thin), BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
            g2.setColor(thread);
            g2.draw(piece);
        }
        g2.setStroke(stroke);
        Vec2 end = line.getLast();
        float grain = tail.grain() * tail.alpha();
        if (grain > 0f) {
            Glows.paint(g2, end.x(), end.y(), tail.width() * 4, SAND, 0.3 * grain);
            double r = tail.width() * 1.1;
            g2.setColor(EnemyEffects.faded(GRAIN, grain));
            g2.fill(new Ellipse2D.Double(end.x() - r, end.y() - r, 2 * r, 2 * r));
        }
    }

    /**
     * Grains lying round its foot climb into a column as tall as the body, the lowest first, and fade once it stands;
     * a pool of light under them goes out with them.
     */
    private static void paintRise(Graphics2D g2, SandRiseDraw rise, int scale) {
        float fade = 1f - (float) Math.pow(rise.share(), 3);
        Glows.paint(g2, rise.x(), rise.y(), rise.reach() * 0.6, SAND, 0.2 * fade * rise.alpha());
        double grain = Math.max(1.0, scale * 0.035);
        for (int i = 0; i < RISING_GRAINS; i++) {
            double turn = (i * GOLDEN % 1.0) * 2 * Math.PI;
            double height = (double) i / RISING_GRAINS;
            double climbed = Easing.inOut(Math.clamp(rise.share() * 1.6 - height * 0.6, 0.0, 1.0));
            double spread = rise.reach() * (SPREAD + (COLUMN - SPREAD) * climbed);
            double x = rise.x() + Math.cos(turn + rise.seconds() * 0.7) * spread * 0.5;
            double y = rise.y() + Math.sin(turn) * spread * 0.18 - climbed * height * rise.reach();
            g2.setColor(EnemyEffects.faded(i % 3 == 0 ? GRAIN : SAND, fade * rise.alpha()));
            g2.fill(new Ellipse2D.Double(x - grain, y - grain, 2 * grain, 2 * grain));
        }
    }
}
