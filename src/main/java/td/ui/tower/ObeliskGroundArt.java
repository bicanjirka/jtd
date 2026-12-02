package td.ui.tower;

import td.ui.paint.EffectLooks;
import td.ui.paint.MarkerLooks;
import td.ui.paint.Stamps;
import td.ui.render.EffectLook;
import td.ui.render.MarkerLook;
import td.ui.render.ShadowDraw;
import td.ui.render.WardOutlineDraw;
import td.ui.render.ZoneArcDraw;
import td.ui.render.ZoneDraw;

import java.awt.AlphaComposite;
import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Composite;
import java.awt.Graphics2D;
import java.awt.LinearGradientPaint;
import java.awt.RenderingHints;
import java.awt.Shape;
import java.awt.geom.Arc2D;
import java.awt.geom.Ellipse2D;
import java.awt.geom.Line2D;
import java.awt.geom.Path2D;
import java.util.List;

/** What an Obelisk lays on the ground: the Sundial's shadow and the Ward's rune line round its fields. */
final class ObeliskGroundArt {

    /**
     * The Sundial: the band of sun-lit ground and the shadow in it, as half-widths in cells at the stone's foot and at
     * the shadow's tip. Each soft edge is drawn as this many nested layers.
     */
    private static final double SUNDIAL_LIGHT_ROOT = 0.26;
    private static final double SUNDIAL_LIGHT_TIP = 0.56;
    private static final double SUNDIAL_UMBRA_ROOT = 0.10;
    private static final double SUNDIAL_UMBRA_TIP = 0.04;
    private static final double SUNDIAL_PENUMBRA_ROOT = 0.13;
    private static final double SUNDIAL_PENUMBRA_TIP = 0.34;
    private static final int SUNDIAL_SOFT_STEPS = 6;
    private static final Color SUNDIAL_DARK = new Color(0x050309);
    private static final float SUNDIAL_DARK_ALPHA = 0.92f;
    private static final float SUNDIAL_LIGHT_ALPHA = 0.62f;
    private static final float SUNDIAL_LIGHT_TIP_ALPHA = 0.12f;
    private static final float SUNDIAL_EDGE_ALPHA = 0.45f;
    private static final double SUNDIAL_EDGE_CELLS = 0.02;
    private static final float WARD_STROKE_CELLS = 0.035f;
    private static final float WARD_HALO_CELLS = 0.15f;
    private static final float WARD_HALO_ALPHA = 0.14f;
    private static final float WARD_LINE_ALPHA = 0.85f;
    private static final float WARD_RUNE_APART_CELLS = 1.6f;
    private static final float WARD_RUNE_CELLS = 0.09f;
    private static final float WARD_RUNE_ALPHA = 0.9f;

    private ObeliskGroundArt() {
    }

    /**
     * The Sundial as a real shadow. The floors are near black, so a shadow alone would not show: the low sun lights a
     * band of the ground along the shadow's line, and the stone's shadow lies dark down the middle of it, sharp and as
     * wide as the stone at its foot, narrowing toward the stone's top while its blurred edge widens and pales with
     * distance. The leading side, where the hit lands, carries a faint lit line.
     * <p>
     * It is one kept picture per reach and field, turned to its heading: its soft layers filled anew for every shadow
     * every frame cost more than the rest of the board together.
     */
    static void sundial(Graphics2D g2, ShadowDraw shadow) {
        float strength = strengthAt(shadow.alpha());
        if (strength <= 0f) {
            return;
        }
        double scale = shadow.cellPixels();
        double reach = shadow.reach();
        float umbra = shadow.inFieldUmbra() ? shadow.fieldRadius() : 0f;
        double half = scale * SUNDIAL_LIGHT_TIP;
        Composite composite = g2.getComposite();
        if (strength < 1f) {
            g2.setComposite(AlphaComposite.getInstance(AlphaComposite.SRC_OVER, strength));
        }
        Stamps.paintTurned(g2, new SundialLook(shadow.reach(), shadow.cellPixels(), umbra), shadow.originX(),
                shadow.originY(), shadow.headingRadians(), -scale * SUNDIAL_LIGHT_ROOT, -half, reach + half, half,
                g -> cast(g, reach, scale, umbra));
        g2.setComposite(composite);
    }

    /** What names a kept shadow: how far it reaches, a cell's pixels, and the field it darkens its band in, if any. */
    private record SundialLook(float reach, float cellPixels, float umbraRadius) {
    }

    /**
     * How strong the whole shadow shows at {@code alpha} of its layers' strength: the layers of a soft edge lie over
     * one another, so a fading shadow keeps more of its strength than its layers do.
     */
    private static float strengthAt(double alpha) {
        double layer = SUNDIAL_LIGHT_ALPHA * 2 / SUNDIAL_SOFT_STEPS;
        return (float) Math.clamp((1 - Math.pow(1 - layer * alpha, SUNDIAL_SOFT_STEPS))
                / (1 - Math.pow(1 - layer, SUNDIAL_SOFT_STEPS)), 0, 1);
    }

    /** The shadow at its full strength, cast along +x from the pen's origin; darker lit inside {@code umbraRadius}. */
    private static void cast(Graphics2D g2, double reach, double scale, float umbraRadius) {
        Color veil = EffectLooks.color(EffectLook.SUNDIAL);
        lightBand(g2, reach, scale, veil);
        if (umbraRadius > 0f) {
            Shape clip = g2.getClip();
            g2.clip(new Ellipse2D.Float(-umbraRadius, -umbraRadius, umbraRadius * 2, umbraRadius * 2));
            lightBand(g2, reach, scale, EffectLooks.color(EffectLook.SUNDIAL_UMBRA));
            g2.setClip(clip);
        }
        float end = (float) Math.max(1, reach);
        double layer = 2.0 / SUNDIAL_SOFT_STEPS;
        for (int i = 0; i < SUNDIAL_SOFT_STEPS; i++) {
            double t = (double) i / (SUNDIAL_SOFT_STEPS - 1);
            Shape shade = wedge(reach, scale * (SUNDIAL_UMBRA_ROOT + (SUNDIAL_PENUMBRA_ROOT - SUNDIAL_UMBRA_ROOT) * t),
                    scale * (SUNDIAL_UMBRA_TIP + (SUNDIAL_PENUMBRA_TIP - SUNDIAL_UMBRA_TIP) * t));
            g2.setPaint(new LinearGradientPaint(0f, 0f, end, 0f, new float[] {0f, 0.55f, 1f}, new Color[] {
                TowerLifeArt.faded(SUNDIAL_DARK, SUNDIAL_DARK_ALPHA * layer),
                TowerLifeArt.faded(SUNDIAL_DARK, SUNDIAL_DARK_ALPHA * 0.75 * layer),
                TowerLifeArt.faded(SUNDIAL_DARK, SUNDIAL_DARK_ALPHA * 0.30 * layer)}));
            g2.fill(shade);
        }
        Color edge = new Color((veil.getRed() + 510) / 3, (veil.getGreen() + 510) / 3, (veil.getBlue() + 510) / 3);
        g2.setPaint(new LinearGradientPaint(0f, 0f, end, 0f, new float[] {0f, 1f}, new Color[] {
            TowerLifeArt.faded(edge, SUNDIAL_EDGE_ALPHA), TowerLifeArt.faded(edge, 0)}));
        g2.setStroke(new BasicStroke((float) (SUNDIAL_EDGE_CELLS * scale), BasicStroke.CAP_ROUND,
                BasicStroke.JOIN_ROUND));
        double rim = (SUNDIAL_UMBRA_ROOT + SUNDIAL_PENUMBRA_ROOT) / 2 * scale;
        double rimTip = (SUNDIAL_UMBRA_TIP + SUNDIAL_PENUMBRA_TIP) / 2 * scale;
        g2.draw(new Line2D.Double(scale * 0.12, -rim, reach, -rimTip));
    }

    /** The band of sun-lit ground along the shadow's line, soft at its edges, fading toward its end. */
    private static void lightBand(Graphics2D g2, double reach, double scale, Color light) {
        float end = (float) Math.max(1, reach);
        for (int i = 0; i < SUNDIAL_SOFT_STEPS; i++) {
            double t = (double) i / (SUNDIAL_SOFT_STEPS - 1);
            Shape band = wedge(reach, scale * SUNDIAL_LIGHT_ROOT * (1 - 0.45 * t),
                    scale * SUNDIAL_LIGHT_TIP * (1 - 0.45 * t));
            double a = 2.0 / SUNDIAL_SOFT_STEPS;
            g2.setPaint(new LinearGradientPaint(0f, 0f, end, 0f, new float[] {0f, 1f}, new Color[] {
                TowerLifeArt.faded(light, SUNDIAL_LIGHT_ALPHA * a),
                TowerLifeArt.faded(light, SUNDIAL_LIGHT_TIP_ALPHA * a)}));
            g2.fill(band);
        }
    }

    /** A wedge along +x from 0 to {@code reach}, {@code root} either side at its foot and {@code tip} at its end. */
    private static Shape wedge(double reach, double root, double tip) {
        Path2D.Double p = new Path2D.Double();
        p.moveTo(0, -root);
        p.lineTo(reach, -tip);
        p.quadTo(reach + tip * 0.6, 0, reach, tip);
        p.lineTo(0, root);
        p.quadTo(-root * 0.6, 0, 0, -root);
        p.closePath();
        return p;
    }

    /**
     * The Ward's rune line in Silence's colour, round every warded field at once: a hairline over a faint halo, with
     * runes glowing along it. The wards stand from frame to frame, so the line is one kept picture of them all, traced
     * and stroked again only when a ward comes, goes or changes.
     */
    static void wardOutline(Graphics2D g2, WardOutlineDraw ward) {
        float left = Float.MAX_VALUE;
        float top = Float.MAX_VALUE;
        float right = -Float.MAX_VALUE;
        float bottom = -Float.MAX_VALUE;
        for (ZoneDraw disc : ward.wards()) {
            left = Math.min(left, disc.centerX() - disc.radius());
            top = Math.min(top, disc.centerY() - disc.radius());
            right = Math.max(right, disc.centerX() + disc.radius());
            bottom = Math.max(bottom, disc.centerY() + disc.radius());
        }
        float room = (WARD_HALO_CELLS + WARD_RUNE_CELLS) * ward.unit();
        float x = Math.round((left + right) / 2);
        float y = Math.round((top + bottom) / 2);
        Stamps.paint(g2, ward, x, y, left - x - room, top - y - room, right - x + room, bottom - y + room, g -> {
            g.translate(-x, -y);
            // Stroked as the board strokes, so the kept line lies on the pixels a live one would.
            g.setRenderingHint(RenderingHints.KEY_STROKE_CONTROL, RenderingHints.VALUE_STROKE_DEFAULT);
            runeLine(g, ZoneOutlineTracer.trace(ward.wards()), ward.unit());
        });
    }

    /** The rune line along {@code arcs}, the stretches of the wards' rims that no other ward covers. */
    private static void runeLine(Graphics2D g2, List<ZoneArcDraw> arcs, float unit) {
        Color silence = MarkerLooks.color(MarkerLook.SILENCED);
        Path2D edge = new Path2D.Float(Path2D.WIND_NON_ZERO);
        for (ZoneArcDraw arc : arcs) {
            float r = arc.radius();
            edge.append(new Arc2D.Float(arc.centerX() - r, arc.centerY() - r, r * 2, r * 2,
                    (float) -Math.toDegrees(arc.startRadians()), (float) -Math.toDegrees(arc.sweepRadians()), Arc2D.OPEN), false);
        }
        g2.setStroke(new BasicStroke(WARD_HALO_CELLS * unit, BasicStroke.CAP_BUTT, BasicStroke.JOIN_ROUND));
        g2.setColor(TowerLifeArt.faded(silence, WARD_HALO_ALPHA));
        g2.draw(edge);
        g2.setStroke(new BasicStroke(Math.max(1f, WARD_STROKE_CELLS * unit), BasicStroke.CAP_ROUND,
                BasicStroke.JOIN_ROUND));
        g2.setColor(TowerLifeArt.faded(silence, WARD_LINE_ALPHA));
        g2.draw(edge);
        float apart = WARD_RUNE_APART_CELLS * unit;
        for (ZoneArcDraw arc : arcs) {
            int runes = (int) (Math.abs(arc.sweepRadians()) * arc.radius() / apart);
            for (int i = 0; i < runes; i++) {
                double angle = arc.startRadians() + arc.sweepRadians() * (i + 0.5) / runes;
                TowerLifeArt.glow(g2, arc.centerX() + Math.cos(angle) * arc.radius(),
                        arc.centerY() + Math.sin(angle) * arc.radius(), WARD_RUNE_CELLS * unit, silence,
                        WARD_RUNE_ALPHA);
            }
        }
    }
}
