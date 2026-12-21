package td.ui.tower;

import td.ui.paint.EffectLooks;
import td.ui.paint.Stamps;
import td.ui.render.EffectLook;
import td.ui.render.ShadowDraw;

import java.awt.AlphaComposite;
import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Composite;
import java.awt.Graphics2D;
import java.awt.LinearGradientPaint;
import java.awt.Shape;
import java.awt.geom.Line2D;
import java.awt.geom.Path2D;

/** The shadow a Sundial's stone casts on the ground, and the moon's opposite it. */
final class ObeliskGroundArt {

    /**
     * The Sundial: the band of sun-lit ground and the shadow in it, as half-widths in cells at the stone's foot and at
     * the shadow's tip, each one flat shape fading only along its length.
     */
    private static final double SUNDIAL_LIGHT_ROOT = 0.22;
    private static final double SUNDIAL_LIGHT_TIP = 0.42;
    private static final double SUNDIAL_SHADE_ROOT = 0.13;
    private static final double SUNDIAL_SHADE_TIP = 0.09;
    private static final Color SUNDIAL_DARK = new Color(0x0d0a16);
    private static final float SUNDIAL_DARK_ALPHA = 0.85f;
    private static final float SUNDIAL_LIGHT_ALPHA = 0.5f;
    private static final float SUNDIAL_LIGHT_TIP_ALPHA = 0.08f;
    private static final float SUNDIAL_EDGE_ALPHA = 0.2f;
    private static final double SUNDIAL_EDGE_CELLS = 0.02;
    /** The moon's light is cold, and its shadow in it fainter than the sun's. */
    private static final Color MOON_LIGHT = new Color(0x8fb4ff);
    private static final float MOON_LIGHT_SHARE = 0.85f;
    private static final float MOON_DARK_SHARE = 0.55f;

    private ObeliskGroundArt() {
    }

    /**
     * The Sundial as a real shadow. The floors are near black, so a shadow alone would not show: the low sun lights a
     * band of the ground along the shadow's line, and the stone's shadow lies down the middle of it, as wide as the
     * stone at its foot and narrowing toward its top, both flat and fading along their length. The leading side, where
     * the hit lands, carries a faint lit line.
     * <p>
     * It is one kept picture per reach, turned to its heading: its soft layers filled anew for every shadow
     * every frame cost more than the rest of the board together. Every stone's shadow points the same way, and every
     * moon's the opposite way, so each picture is turned once a paint for them all; on a day Yesterday turns the sun
     * back, the stones it turns are turned alike apart from the rest, from the same pictures.
     */
    static void sundial(Graphics2D g2, ShadowDraw shadow) {
        float yesterday = shadow.yesterday();
        if (yesterday < 1f) {
            sundial(g2, shadow, shadow.alpha() * (1f - yesterday), false);
        }
        if (yesterday > 0f) {
            sundial(g2, shadow, shadow.alpha() * yesterday, true);
        }
    }

    /** {@code shadow} at {@code strength}, in its own light or, {@code backward}, in Yesterday's. */
    private static void sundial(Graphics2D g2, ShadowDraw shadow, float strength, boolean backward) {
        if (strength <= 0f) {
            return;
        }
        double scale = shadow.cellPixels();
        double reach = shadow.reach();
        double half = scale * SUNDIAL_LIGHT_TIP;
        Composite composite = g2.getComposite();
        if (strength < 1f) {
            g2.setComposite(AlphaComposite.getInstance(AlphaComposite.SRC_OVER, strength));
        }
        boolean moon = shadow.moon();
        SundialLook look = new SundialLook(shadow.reach(), shadow.cellPixels(), moon, backward);
        Stamps.paintTurnedAlike(g2, look, look, shadow.originX(), shadow.originY(), shadow.headingRadians(),
                -scale * SUNDIAL_LIGHT_ROOT, -half, reach + half, half, g -> cast(g, reach, scale, moon, backward));
        g2.setComposite(composite);
    }

    /**
     * What names a kept shadow: how far it reaches, a cell's pixels, whether it is the moon's, and whether Yesterday
     * turns it back, which also points it apart from the rest.
     */
    private record SundialLook(float reach, float cellPixels, boolean moon, boolean backward) {
    }

    /**
     * The shadow at its full strength, cast along +x from the pen's origin, in the sun's light or the moon's, or in
     * Yesterday's while it turns back.
     */
    private static void cast(Graphics2D g2, double reach, double scale, boolean moon, boolean backward) {
        Color veil = backward ? EffectLooks.color(EffectLook.YESTERDAY)
                : moon ? MOON_LIGHT : EffectLooks.color(EffectLook.SUNDIAL);
        float share = moon ? MOON_LIGHT_SHARE : 1f;
        float end = (float) Math.max(1, reach);
        g2.setPaint(new LinearGradientPaint(0f, 0f, end, 0f, new float[] {0f, 1f}, new Color[] {
            TowerLifeArt.faded(veil, SUNDIAL_LIGHT_ALPHA * share), TowerLifeArt.faded(veil, SUNDIAL_LIGHT_TIP_ALPHA * share)}));
        g2.fill(wedge(reach, scale * SUNDIAL_LIGHT_ROOT, scale * SUNDIAL_LIGHT_TIP));
        double dark = SUNDIAL_DARK_ALPHA * (moon ? MOON_DARK_SHARE : 1);
        g2.setPaint(new LinearGradientPaint(0f, 0f, end, 0f, new float[] {0f, 0.6f, 1f}, new Color[] {
            TowerLifeArt.faded(SUNDIAL_DARK, dark), TowerLifeArt.faded(SUNDIAL_DARK, dark * 0.7),
            TowerLifeArt.faded(SUNDIAL_DARK, 0)}));
        g2.fill(wedge(reach, scale * SUNDIAL_SHADE_ROOT, scale * SUNDIAL_SHADE_TIP));
        Color edge = new Color((veil.getRed() + 510) / 3, (veil.getGreen() + 510) / 3, (veil.getBlue() + 510) / 3);
        g2.setPaint(new LinearGradientPaint(0f, 0f, end, 0f, new float[] {0f, 1f}, new Color[] {
            TowerLifeArt.faded(edge, SUNDIAL_EDGE_ALPHA), TowerLifeArt.faded(edge, 0)}));
        g2.setStroke(new BasicStroke((float) (SUNDIAL_EDGE_CELLS * scale), BasicStroke.CAP_ROUND,
                BasicStroke.JOIN_ROUND));
        g2.draw(new Line2D.Double(scale * 0.12, -scale * SUNDIAL_SHADE_ROOT, reach, -scale * SUNDIAL_SHADE_TIP));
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
}
