package td.ui.enemy;

import td.ui.being.BeingPainter;
import td.ui.paint.Easing;
import td.ui.paint.Glows;
import td.ui.render.BlackoutArmDraw;
import td.ui.render.BlackoutBeamDraw;
import td.ui.render.BlackoutBossDraw;
import td.ui.render.BlackoutLightDraw;
import td.ui.render.BlackoutLostArmDraw;
import td.ui.render.BlackoutPulseDraw;
import td.ui.render.BlackoutShieldDraw;
import td.ui.render.BlackoutTouchDraw;
import td.ui.render.BlackoutWreckDraw;
import td.util.ThreadConfined;

import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.Paint;
import java.awt.RadialGradientPaint;
import java.awt.Stroke;
import java.awt.geom.Line2D;
import java.awt.geom.Path2D;
import java.util.stream.IntStream;

/** Paints what the Blackout has round it: its arms and their lamps, the light they send along the lanes, its wreck. */
@ThreadConfined(value = ThreadConfined.Owner.EVENT_DISPATCH_THREAD)
final class BlackoutArt {

    /** The lamps', in the order the arms signal, and the host's own light. */
    private static final Color[] LIGHTS = IntStream.rangeClosed(0, BlackoutBossDraw.HOST_LIGHT).mapToObj(BlackoutBossDraw::colorOf)
            .map(light -> new Color(light.r(), light.g(), light.b())).toArray(Color[]::new);
    private static final Color IRON = new Color(0x565082);
    private static final Color IRON_LIT = new Color(0x968DC4);
    private static final Color IRON_DARK = new Color(0x2A2640);
    private static final Color GLASS = new Color(0x17131F);
    /** A lantern's radius, in cells. */
    private static final double LAMP = 0.25;
    /** Half as wide a beam is as it is long, and how strong it is on the ground and over what stands there. */
    private static final double BEAM_SPREAD = 0.2;
    private static final double BEAM = 0.62;
    private static final double BEAM_OVER = 0.2;
    private static final float[] BEAM_FADES = {0f, 0.35f, 1f};
    private static final int WRECK_BLOCKS = 5;
    private static final int SIDES = 8;

    private BlackoutArt() {
    }

    static void paintOf(Graphics2D g2, BlackoutBossDraw draw) {
        switch (draw) {
            case BlackoutArmDraw arm -> paint(g2, arm);
            case BlackoutBeamDraw beam -> paint(g2, beam);
            case BlackoutLostArmDraw arm -> paint(g2, arm);
            case BlackoutLightDraw light -> paint(g2, light);
            case BlackoutPulseDraw pulse -> paint(g2, pulse);
            case BlackoutShieldDraw shield -> paint(g2, shield);
            case BlackoutTouchDraw touch -> paint(g2, touch);
            case BlackoutWreckDraw wreck -> paint(g2, wreck);
        }
    }

    private static void paint(Graphics2D g2, BlackoutLightDraw light) {
        Glows.paint(g2, light.x(), light.y(), light.radius(), LIGHTS[light.lamp()], light.strength() * 0.5);
        Glows.paint(g2, light.x(), light.y(), light.radius() * 0.45, LIGHTS[light.lamp()], light.strength() * 0.5);
    }

    /** A flat wedge of light, fading out along its way, a brighter one down its middle. */
    private static void paint(Graphics2D g2, BlackoutBeamDraw beam) {
        double strength = beam.strength() * (beam.overhead() ? BEAM_OVER : BEAM);
        if (strength <= 0.01 || beam.reach() < 2) {
            return;
        }
        Color light = LIGHTS[beam.lamp()];
        Paint paint = g2.getPaint();
        g2.setPaint(new RadialGradientPaint(beam.x(), beam.y(), beam.reach(), BEAM_FADES, new Color[] {
            EnemyEffects.faded(light, strength), EnemyEffects.faded(light, strength * 0.45), EnemyEffects.faded(light, 0)}));
        g2.fill(wedge(beam, BEAM_SPREAD));
        g2.fill(wedge(beam, BEAM_SPREAD * 0.45));
        g2.setPaint(paint);
    }

    private static Path2D.Double wedge(BlackoutBeamDraw beam, double spread) {
        double alongX = Math.cos(beam.radians());
        double alongY = Math.sin(beam.radians());
        double near = beam.reach() * 0.015;
        double far = beam.reach() * spread;
        double endX = beam.x() + alongX * beam.reach();
        double endY = beam.y() + alongY * beam.reach();
        return BossShapes.polygon(new double[] {beam.x() - alongY * near, beam.y() + alongX * near},
                new double[] {beam.x() + alongY * near, beam.y() - alongX * near},
                new double[] {endX + alongY * far, endY - alongX * far}, new double[] {endX - alongY * far, endY + alongX * far});
    }

    private static void paint(Graphics2D g2, BlackoutArmDraw arm) {
        double c = arm.cell();
        double handX = arm.handX();
        double handY = arm.handY();
        bar(g2, arm.x(), arm.y(), arm.elbowX(), arm.elbowY(), 0.3 * c, 0.2 * c, arm.alpha());
        bar(g2, arm.elbowX(), arm.elbowY(), handX, handY, 0.2 * c, 0.13 * c, arm.alpha());
        g2.setColor(EnemyEffects.faded(IRON_LIT, arm.alpha()));
        g2.fill(lens(arm.elbowX(), arm.elbowY(), 0.14 * c, SIDES));
        g2.fill(lens(arm.x(), arm.y(), 0.19 * c, SIDES));
        lantern(g2, arm.lamp(), new double[] {handX, handY, LAMP * c}, arm.lit(), arm.flare(), arm.alpha());
        if (arm.sparks() < 1f) {
            sparks(g2, handX, handY, c, arm.sparks(), LIGHTS[arm.lamp()]);
        }
    }

    /** A tapering bar, its upper edge lit. */
    private static void bar(Graphics2D g2, double x0, double y0, double x1, double y1, double wide0, double wide1, double alpha) {
        bar(g2, x0, y0, x1, y1, wide0, wide1, alpha, IRON);
    }

    private static void bar(Graphics2D g2, double x0, double y0, double x1, double y1, double wide0, double wide1, double alpha,
            Color iron) {
        double length = Math.max(1e-6, Math.hypot(x1 - x0, y1 - y0));
        double nx = -(y1 - y0) / length / 2;
        double ny = (x1 - x0) / length / 2;
        if (ny > 0) {
            nx = -nx;
            ny = -ny;
        }
        double[] upper0 = {x0 + nx * wide0, y0 + ny * wide0};
        double[] upper1 = {x1 + nx * wide1, y1 + ny * wide1};
        double[] middle0 = {x0 + nx * wide0 * 0.4, y0 + ny * wide0 * 0.4};
        double[] middle1 = {x1 + nx * wide1 * 0.4, y1 + ny * wide1 * 0.4};
        g2.setColor(EnemyEffects.faded(iron, alpha));
        g2.fill(BossShapes.polygon(upper0, upper1, new double[] {x1 - nx * wide1, y1 - ny * wide1}, new double[] {x0 - nx * wide0, y0 - ny * wide0}));
        g2.setColor(EnemyEffects.faded(BeingPainter.mix(iron, Color.WHITE, 0.35), alpha));
        g2.fill(BossShapes.polygon(upper0, upper1, middle1, middle0));
    }

    /**
     * A lantern {@code at} its middle and radius: panes between a roof and a foot, its shutters drawn over them as far
     * as it is not lit.
     */
    private static void lantern(Graphics2D g2, int lamp, double[] at, double lit, double flare, double alpha) {
        double x = at[0];
        double y = at[1];
        double r = at[2];
        Color light = LIGHTS[lamp];
        double shines = Math.min(1, 0.45 + 0.55 * lit + flare);
        Glows.paint(g2, x, y, r * (3 + 2.4 * lit + 4 * flare), light, (0.2 + 0.5 * lit + 0.3 * flare) * alpha);
        g2.setColor(EnemyEffects.faded(BeingPainter.mix(GLASS, light, shines), alpha));
        g2.fill(box(x, y, r * 0.86, r * 0.72, -r, r * 1.05));
        g2.setColor(EnemyEffects.faded(BeingPainter.mix(light, Color.WHITE, 0.25 + 0.65 * Math.min(1, lit * lit + flare)), alpha));
        g2.fill(box(x, y, r * 0.44, r * 0.36, -r * (0.35 + 0.55 * lit), r * (0.35 + 0.55 * lit)));
        g2.setColor(EnemyEffects.faded(IRON_DARK, alpha));
        double shut = r * 0.62 * (1 - Math.min(1, lit));
        g2.fill(box(x, y, r * 0.88, r * 0.86, -r, -r + shut));
        g2.fill(box(x, y, r * 0.78, r * 0.74, r - shut, r));
        for (int side = -1; side <= 1; side += 2) {
            g2.fill(BossShapes.polygon(new double[] {x + side * r * 0.95, y - r}, new double[] {x + side * r * 0.72, y - r},
                    new double[] {x + side * r * 0.58, y + r}, new double[] {x + side * r * 0.8, y + r}));
        }
        g2.fill(box(x, y, r * 0.95, r * 1.05, r, r * 1.35));
        g2.setColor(EnemyEffects.faded(IRON_LIT, alpha));
        g2.fill(box(x, y, r * 0.3, r * 1.25, -r * 1.75, -r * 0.95));
        g2.setColor(EnemyEffects.faded(IRON, alpha));
        g2.fill(box(x, y, r * 1.25, r * 1.1, -r * 0.95, -r * 0.75));
    }

    /** A box round ({@code x}, {@code y}) from {@code top} to {@code foot} of it, half as wide there as told. */
    private static Path2D.Double box(double x, double y, double wideTop, double wideFoot, double top, double foot) {
        return BossShapes.polygon(new double[] {x - wideTop, y + top}, new double[] {x + wideTop, y + top},
                new double[] {x + wideFoot, y + foot}, new double[] {x - wideFoot, y + foot});
    }

    private static Path2D.Double lens(double x, double y, double r, int sides) {
        double[][] corners = new double[sides][];
        for (int i = 0; i < sides; i++) {
            double angle = (i + 0.5) * EnemyEffects.TAU / sides;
            corners[i] = new double[] {x + Math.cos(angle) * r, y + Math.sin(angle) * r};
        }
        return BossShapes.polygon(corners);
    }

    private static Path2D.Double diamond(double x, double y, double r) {
        return BossShapes.polygon(new double[] {x, y - r}, new double[] {x + r, y}, new double[] {x, y + r}, new double[] {x - r, y});
    }

    private static void sparks(Graphics2D g2, double x, double y, double cell, double share, Color light) {
        for (int i = 0; i < 9; i++) {
            double angle = -Math.PI / 2 + (BossShapes.noise(i) - 0.5) * 3.6;
            double out = cell * (0.25 + 0.8 * BossShapes.noise(i + 20)) * Easing.out(share);
            double sx = x + Math.cos(angle) * out;
            double sy = y + Math.sin(angle) * out + cell * 1.1 * share * share;
            g2.setColor(EnemyEffects.faded(i % 2 == 0 ? Color.WHITE : light, 1 - share));
            g2.fill(diamond(sx, sy, cell * 0.06 * (1 - share * 0.6)));
        }
    }

    private static void paint(Graphics2D g2, BlackoutLostArmDraw arm) {
        int side = arm.lamp() < BlackoutBossDraw.LAMPS / 2 ? -1 : 1;
        double c = arm.cell();
        double turn = side * (arm.fall() < 1f ? 1.2 + 5 * (1 - arm.fall()) : 1.2) + arm.lamp();
        double dx = Math.cos(turn) * 0.5 * c;
        double dy = Math.sin(turn) * 0.5 * c * 0.7;
        double breath = 0.75 + 0.1 * Math.sin(arm.seconds() * 2 + arm.lamp());
        double x = arm.x();
        double y = arm.y();
        Glows.paint(g2, x + dx, y + dy, c * 1.5, LIGHTS[arm.lamp()], 0.4 * breath);
        bar(g2, x - dx, y - dy, x, y, 0.26 * c, 0.2 * c, 1);
        bar(g2, x, y, x + dx, y + dy, 0.2 * c, 0.13 * c, 1);
        g2.setColor(IRON_LIT);
        g2.fill(lens(x, y, 0.13 * c, SIDES));
        lantern(g2, arm.lamp(), new double[] {x + dx, y + dy, LAMP * c}, 0.7 * breath, 0, 1);
    }

    /** A line of light on the lane, between its own marks' flare. */
    private static void paint(Graphics2D g2, BlackoutPulseDraw pulse) {
        double c = pulse.cell();
        Color light = LIGHTS[pulse.lamp()];
        for (BlackoutPulseDraw.Glint glint : pulse.glints()) {
            if (glint.glows()) {
                Glows.paint(g2, glint.x(), glint.y(), c * 0.9, light, 0.5 * glint.strength());
            }
        }
        Stroke stroke = g2.getStroke();
        Color pale = BeingPainter.mix(light, Color.WHITE, 0.55);
        g2.setStroke(new BasicStroke((float) (c * 0.09), BasicStroke.CAP_BUTT, BasicStroke.JOIN_MITER));
        for (BlackoutPulseDraw.Glint glint : pulse.glints()) {
            g2.setColor(EnemyEffects.faded(pale, 0.8 * glint.strength()));
            g2.draw(new Line2D.Double(glint.x(), glint.y(), glint.x() + glint.dx(), glint.y() + glint.dy()));
        }
        g2.setStroke(stroke);
    }

    /** The shield on it, a pane of its third lamp's light standing behind it. */
    private static void paint(Graphics2D g2, BlackoutShieldDraw shield) {
        double h = shield.height();
        double w = h * 0.42;
        Path2D.Double pane = BossShapes.polygon(new double[] {shield.x() - w, shield.y() - h * 0.86}, new double[] {shield.x(), shield.y() - h},
                new double[] {shield.x() + w, shield.y() - h * 0.86}, new double[] {shield.x() + w, shield.y() - h * 0.4},
                new double[] {shield.x(), shield.y() + h * 0.08}, new double[] {shield.x() - w, shield.y() - h * 0.4});
        Path2D.Double half = BossShapes.polygon(new double[] {shield.x() - w, shield.y() - h * 0.86}, new double[] {shield.x(), shield.y() - h},
                new double[] {shield.x(), shield.y() + h * 0.08}, new double[] {shield.x() - w, shield.y() - h * 0.4});
        Color light = LIGHTS[2];
        g2.setColor(EnemyEffects.faded(light, (0.1 + 0.4 * shield.flash()) * shield.strength()));
        g2.fill(pane);
        g2.fill(half);
        Stroke stroke = g2.getStroke();
        g2.setStroke(new BasicStroke(1.4f));
        g2.setColor(EnemyEffects.faded(light, 0.75 * shield.strength()));
        g2.draw(pane);
        g2.setStroke(stroke);
    }

    private static void paint(Graphics2D g2, BlackoutTouchDraw touch) {
        double c = touch.cell();
        double t = touch.share();
        double y = touch.y() - c * (0.15 + 0.5 * Easing.out(t));
        double fade = 1 - Easing.inOut(0.5, 1, t);
        Color light = LIGHTS[touch.lamp()];
        Glows.paint(g2, touch.x(), touch.y(), c * 0.8, light, 0.5 * (1 - t));
        g2.setColor(EnemyEffects.faded(IRON_DARK, 0.8 * fade));
        g2.fill(lens(touch.x(), y, c * 0.15, 4));
        g2.setColor(EnemyEffects.faded(BeingPainter.mix(Color.WHITE, light, Easing.out(t * 2)), fade));
        g2.fill(lens(touch.x(), y, c * 0.11, 4));
    }

    /** The tower, breaking where its arms were and falling over; its last lamp bursts as it strikes the ground. */
    private static void paint(Graphics2D g2, BlackoutWreckDraw wreck) {
        double c = wreck.cell();
        double t = wreck.fallen();
        double low = Math.PI / 2 - (Math.PI / 2 + 0.12) * t * t;
        double high = low - 0.7 * Math.sin(t * Math.PI) - 0.16 * t;
        double x = wreck.x();
        double y = wreck.y() - 1.1 * c * (1 - 0.8 * t);
        double wide = 0.95;
        for (int i = 0; i < WRECK_BLOCKS; i++) {
            double leans = low + (high - low) * i / (WRECK_BLOCKS - 1);
            double nextX = x + wreck.side() * Math.cos(leans) * 0.55 * c;
            double nextY = y - Math.sin(leans) * 0.55 * c;
            bar(g2, x, y, nextX, nextY, wide * c, (wide - 0.13) * c, 1, i % 2 == 0 ? IRON_DARK : IRON);
            x = nextX;
            y = nextY;
            wide -= 0.14;
        }
        double tipX = x + wreck.side() * Math.cos(high) * 0.3 * c;
        double tipY = y - Math.sin(high) * 0.3 * c;
        int last = BlackoutBossDraw.LAMPS - 1;
        lantern(g2, last, new double[] {tipX, tipY, LAMP * 1.3 * c}, t < 1 ? 0.6 + 0.4 * t : 0, t < 1 ? t * t : 0, 1);
        if (t < 1) {
            return;
        }
        double burst = wreck.burst();
        if (burst < 1) {
            Glows.paint(g2, tipX, tipY, c * (1 + 4 * Easing.out(burst)), LIGHTS[last], 0.9 * (1 - burst) * (1 - burst));
            Glows.paint(g2, tipX, tipY, c * (0.6 + 1.4 * Easing.out(burst)), Color.WHITE, Math.max(0, 0.9 - burst * 3));
            for (int i = 0; i < 14; i++) {
                double angle = EnemyEffects.TAU * (i + BossShapes.noise(i)) / 14;
                double out = c * (0.8 + 2.4 * BossShapes.noise(i + 7)) * Easing.out(burst);
                g2.setColor(EnemyEffects.faded(i % 3 == 0 ? Color.WHITE : LIGHTS[last], 1 - burst));
                g2.fill(BossShapes.sliver(tipX + Math.cos(angle) * out * 0.6, tipY + Math.sin(angle) * out * 0.45,
                        tipX + Math.cos(angle) * out, tipY + Math.sin(angle) * out * 0.75, c * 0.13 * (1 - burst)));
            }
        }
    }
}
