package td.ui.enemy;

import td.ui.being.BeingPainter;
import td.ui.paint.Easing;
import td.ui.paint.FlatShapes;
import td.ui.paint.SceneLight;
import td.ui.render.CitadelBossDraw;
import td.ui.render.CitadelFallDraw;
import td.ui.render.CitadelPlanDraw;
import td.ui.render.CitadelTracksDraw;
import td.ui.render.CitadelWallDraw;
import td.ui.render.EnemyLook;
import td.util.ThreadConfined;

import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.Stroke;
import java.awt.geom.Path2D;

/** Paints the Citadel's walls: eight flat panes of pale light standing on the ground round it, a merlon on each. */
@ThreadConfined(value = ThreadConfined.Owner.EVENT_DISPATCH_THREAD)
final class CitadelArt {

    private static final int PANES = 8;
    private static final double PLAN_RADIANS = EnemyEffects.TAU / PANES;
    /** The panes of each half of a wall, the nearest the eye last. */
    private static final int[] BEHIND = {5, 6, 4, 7};
    private static final int[] BEFORE = {0, 3, 1, 2};
    /** The far side of a wall's ring is this much flatter than it is wide. */
    private static final double TILT = 0.8;
    private static final double THICKNESS = 0.13;
    private static final double MERLON_HEIGHT = 0.3;
    private static final double LOW_MERLON_HEIGHT = 0.16;
    private static final double SPIKE_HEIGHT = 0.8;
    /** How far apart in the rising the first pane and the last start. */
    private static final double RISE_SPREAD = 0.65;
    private static final double OVERSHOOT = 0.25;
    private static final double SHARD_REACH = 0.9;
    private static final Color RUIN = new Color(0x8B95A8);
    private static final Color DEEP = new Color(0x39435E);
    private static final Color LAST_DEEP = new Color(0x8A4A14);

    private CitadelArt() {
    }

    static void paintOf(Graphics2D g2, CitadelBossDraw draw, int scale, SceneLight light) {
        switch (draw) {
            case CitadelWallDraw wall -> paintWall(g2, wall);
            case CitadelPlanDraw plan -> paintPlan(g2, plan);
            case CitadelTracksDraw tracks -> CitadelSiegeArt.paintTracks(g2, tracks);
            case CitadelFallDraw fall -> CitadelSiegeArt.paintFall(g2, fall, scale);
        }
    }

    static void paintPlan(Graphics2D g2, CitadelPlanDraw plan) {
        Color light = BossArt.lightOf(EnemyLook.CITADEL, plan.last());
        Stroke stroke = g2.getStroke();
        for (int side = -1; side <= 1; side += 2) {
            Path2D.Double line = new Path2D.Double();
            double reach = plan.drawn() * PANES / 2;
            line.moveTo(plan.x(), plan.y() - plan.radius() * TILT);
            for (int i = 0; i < PANES / 2 && reach > i; i++) {
                double[] from = onPlan(plan, side, i);
                double[] to = onPlan(plan, side, i + 1);
                double share = Math.min(1, reach - i);
                line.lineTo(from[0] + (to[0] - from[0]) * share, from[1] + (to[1] - from[1]) * share);
            }
            g2.setStroke(new BasicStroke(plan.radius() * 0.16f, BasicStroke.CAP_BUTT, BasicStroke.JOIN_MITER));
            g2.setColor(EnemyEffects.faded(light, 0.22 * plan.strength()));
            g2.draw(line);
            g2.setStroke(new BasicStroke(plan.radius() * 0.05f, BasicStroke.CAP_BUTT, BasicStroke.JOIN_MITER));
            g2.setColor(EnemyEffects.faded(light, 0.9 * plan.strength()));
            g2.draw(line);
        }
        g2.setStroke(stroke);
    }

    /** The {@code i}th corner of the plan from its farthest round. */
    private static double[] onPlan(CitadelPlanDraw plan, int side, int i) {
        double turn = i * PLAN_RADIANS;
        return new double[] {plan.x() + side * Math.sin(turn) * plan.radius(), plan.y() - Math.cos(turn) * plan.radius() * TILT};
    }

    static void paintWall(Graphics2D g2, CitadelWallDraw wall) {
        PaneRing ring = new PaneRing(new PaneRing.Ground(wall.x(), wall.y(), wall.radius(), TILT), 0, PANES);
        for (int pane : wall.behind() ? BEHIND : BEFORE) {
            paintPane(g2, wall, ring, pane);
        }
    }

    private static void paintPane(Graphics2D g2, CitadelWallDraw wall, PaneRing ring, int pane) {
        double up = standing(wall, pane, ring.bearing(pane));
        if (up <= 0) {
            return;
        }
        boolean last = wall.kind() == CitadelWallDraw.Kind.LAST_BULWARK;
        boolean ruin = wall.kind() == CitadelWallDraw.Kind.RUIN;
        boolean rampart = wall.kind() == CitadelWallDraw.Kind.RAMPART;
        Color light = ruin || rampart ? RUIN : BossArt.lightOf(EnemyLook.CITADEL, last);
        Color deep = last ? LAST_DEEP : DEEP;
        double gone = wall.fallen();
        double alpha = wall.alpha() * (1 - gone * gone);
        Pane at = new Pane(ring.pane(pane, flight(wall, pane), 0));
        double high = wall.height() * up;

        // Its face toward the eye, outside on the near half and inside on the far one, then its walk, then its merlon.
        double lit = ring.lit(pane);
        Color face = BeingPainter.mix(BeingPainter.mix(deep, light, 0.35 + 0.35 * lit), Color.WHITE, 0.5 * wall.flash());
        double solid = rampart ? 1 : ruin ? 0.85 : wall.behind() ? 0.62 : 0.5 + 0.2 * wall.flash();
        double inner = 1 - THICKNESS;
        double front = wall.behind() ? inner : 1;
        double drop = ruin || wall.left() < 0.5 ? (ruin ? 0.9 : 0.35) * chip(pane, 5) * high : 0;
        g2.setColor(EnemyEffects.faded(face, solid * alpha));
        g2.fill(at.quad(front, 0, 1, 0, 0, high, high - drop));
        g2.setColor(EnemyEffects.faded(BeingPainter.mix(light, Color.WHITE, 0.6 * wall.flash()), (ruin ? 0.8 : 0.92) * alpha));
        g2.fill(at.walk(inner, high, high - drop));
        if (ruin) {
            return;
        }
        double tip = wall.radius() * (last ? SPIKE_HEIGHT : rampart ? LOW_MERLON_HEIGHT : MERLON_HEIGHT) * up;
        g2.setColor(EnemyEffects.faded(BeingPainter.mix(light, Color.WHITE, 0.25 + 0.5 * wall.flash()), 0.95 * alpha));
        g2.fill(last ? at.spike(0.3, 0.7, high, high + tip) : at.quad((1 + inner) / 2, 0.32, 0.68, high, high, high + tip, high + tip));
        g2.setColor(EnemyEffects.faded(BeingPainter.mix(light, deep, 0.35), 0.95 * alpha));
        g2.fill(last ? at.spike(0.5, 0.7, high, high + tip) : at.quad((1 + inner) / 2, 0.5, 0.68, high, high, high + tip, high + tip));
    }

    /** How much of its height a pane stands at: how far it has risen, less what hits have taken off it. */
    private static double standing(CitadelWallDraw wall, int pane, double middle) {
        double late = (1 + Math.sin(middle)) / 2 * RISE_SPREAD;
        double risen = Easing.clamp01((wall.risen() - late) / (1 - RISE_SPREAD));
        double leap = wall.risen() < 1 ? 1 + OVERSHOOT * Math.sin(Math.PI * risen) : 1;
        double left = Math.clamp(0.15 + wall.left() * 1.5 - 0.65 * chip(pane, 1), 0.15, 1);
        return Easing.out(risen) * leap * (wall.left() >= 1 ? 1 : left);
    }

    /** A number from 0 to 1 that only the pane and {@code k} decide. */
    private static double chip(int pane, int k) {
        return (pane * 0.618 + k * 0.37) % 1;
    }

    /** How far the {@code pane}th of {@code wall} has flown off as that fell apart. */
    private static PaneRing.Flight flight(CitadelWallDraw wall, int pane) {
        double gone = wall.fallen();
        double away = Easing.out(gone) * wall.radius() * SHARD_REACH * (0.7 + 0.5 * chip(pane, 2));
        double hop = Math.sin(Math.PI * Math.min(1, gone * 1.15)) * wall.height() * (0.3 + 0.5 * chip(pane, 3));
        return new PaneRing.Flight(away, hop, gone * 1.4 * (chip(pane, 4) - 0.5) * 2, 1 - 0.45 * gone);
    }

    /** The outlines of one side of the wall. */
    private record Pane(PaneRing.Pane on) {

        Path2D.Double quad(double out, double from0, double to1, double low0, double low1, double high0, double high1) {
            return FlatShapes.polygon(this.on.at(out, from0, low0), this.on.at(out, to1, low1), this.on.at(out, to1, high1), this.on.at(out, from0, high0));
        }

        Path2D.Double walk(double inner, double high0, double high1) {
            return FlatShapes.polygon(this.on.at(1, 0, high0), this.on.at(1, 1, high1), this.on.at(inner, 1, high1), this.on.at(inner, 0, high0));
        }

        Path2D.Double spike(double left, double right, double low, double high) {
            return FlatShapes.polygon(this.on.at(0.95, left, low), this.on.at(0.95, right, low), this.on.at(0.95, 0.5, high));
        }
    }
}
