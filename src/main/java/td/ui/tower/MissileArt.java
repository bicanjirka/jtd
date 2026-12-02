package td.ui.tower;

import td.ui.paint.EffectLooks;
import td.ui.paint.Glows;
import td.ui.paint.Stamps;
import td.ui.render.EffectLook;
import td.ui.render.LoadedMissile;

import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.geom.AffineTransform;
import java.awt.geom.Ellipse2D;
import java.awt.geom.Path2D;

/**
 * Paints an Aerie's missile, one drawing for the nest and for flight: a small faceted crystal like its spire (Frost,
 * Ruby), or a pale wisp round a dark kernel (Shade). The shapes are authored for a missile one unit long, heading
 * {@code +X}, lit from the side of {@code -Y}.
 */
final class MissileArt {

    /** How far the halo of a missile that waits on a Release reaches, as a share of its length. */
    private static final float HALO = 0.8f;
    /** Kept pictures turn in this many steps a full turn, and their lengths in this many steps a pixel. */
    private static final int HEADINGS = 64;
    private static final float LENGTH_STEPS = 2f;
    private static final Color KERNEL = new Color(0x2a2c38);
    /** A wisp's veils, from the front back: how many, how far apart and how fast they shrink and fade. */
    private static final int VEILS = 4;
    private static final float VEIL_SPACING = 0.2f;
    private static final float VEIL_RADIUS = 0.22f;
    private static final float VEIL_SHRINK = 0.035f;
    private static final float VEIL_ALPHA = 0.6f;
    private static final float VEIL_FADE = 0.12f;

    private MissileArt() {
    }

    static EffectLook lookOf(LoadedMissile kind) {
        return switch (kind) {
            case FROST -> EffectLook.MISSILE;
            case RUBY -> EffectLook.RUBY;
            case SHADE -> EffectLook.SHADE;
        };
    }

    /**
     * A missile {@code length} pixels long at {@code x, y} heading {@code heading} radians, placed as a kept picture per
     * kind, heading step and length; with a halo when {@code bright}.
     */
    static void place(Graphics2D g2, LoadedMissile kind, float x, float y, double heading, float length,
                      boolean bright) {
        int step = Math.floorMod((int) Math.round(heading / (Math.PI * 2) * HEADINGS), HEADINGS);
        float kept = Math.max(1, Math.round(length * LENGTH_STEPS)) / LENGTH_STEPS;
        Stamps.paint(g2, new Look(kind, step, kept, bright), x, y, kept * (bright ? HALO : 0.7f), g -> {
            g.rotate(Math.PI * 2 * step / HEADINGS);
            paint(g, kind, kept, bright);
        });
    }

    private record Look(LoadedMissile kind, int heading, float length, boolean bright) {
    }

    /** A missile {@code length} pixels long at the pen's origin, heading along the pen's {@code +X}; with a halo when {@code bright}. */
    static void paint(Graphics2D g2, LoadedMissile kind, float length, boolean bright) {
        AffineTransform save = g2.getTransform();
        Color colour = EffectLooks.color(lookOf(kind));
        g2.scale(length, length);
        if (bright) {
            Glows.paint(g2, 0, 0, HALO, colour, 0.8);
        }
        switch (kind) {
            case FROST -> crystal(g2, colour, 0.6f, 0.4f, 0.2f);
            case RUBY -> crystal(g2, colour, 0.6f, 0.45f, 0.28f);
            case SHADE -> wisp(g2, colour);
        }
        g2.setTransform(save);
    }

    /**
     * A crystal from its nose {@code nose} ahead to its back {@code back} behind, {@code waist} to each side: four facets,
     * the two on the lit side paler, the front ones nearer the light.
     */
    private static void crystal(Graphics2D g2, Color colour, float nose, float back, float waist) {
        float ridge = waist * 0.15f;
        g2.setColor(mix(colour, Color.BLACK, 0.4f));
        g2.fill(poly(0f, ridge, -back, 0f, 0f, waist));
        g2.setColor(mix(colour, Color.BLACK, 0.2f));
        g2.fill(poly(nose, 0f, 0f, ridge, 0f, waist));
        g2.setColor(mix(colour, Color.WHITE, 0.2f));
        g2.fill(poly(0f, ridge, -back, 0f, 0f, -waist));
        g2.setColor(mix(colour, Color.WHITE, 0.5f));
        g2.fill(poly(nose, 0f, 0f, -waist, 0f, ridge));
    }

    /** A wisp: veils of pale light trailing back, each smaller and fainter, round a dark kernel at its front. */
    private static void wisp(Graphics2D g2, Color colour) {
        Color veil = mix(colour, Color.WHITE, 0.2f);
        for (int i = VEILS - 1; i >= 0; i--) {
            float r = VEIL_RADIUS - VEIL_SHRINK * i;
            float x = VEIL_SPACING - VEIL_SPACING * i;
            g2.setColor(faded(veil, VEIL_ALPHA - VEIL_FADE * i));
            g2.fill(new Ellipse2D.Float(x - r, -r * 0.8f, r * 2, r * 1.6f));
        }
        g2.setColor(KERNEL);
        g2.fill(new Ellipse2D.Float(VEIL_SPACING * 0.6f, -0.08f, 0.16f, 0.16f));
    }

    private static Path2D.Float poly(float... points) {
        Path2D.Float path = new Path2D.Float();
        path.moveTo(points[0], points[1]);
        for (int i = 2; i < points.length; i += 2) {
            path.lineTo(points[i], points[i + 1]);
        }
        path.closePath();
        return path;
    }

    private static Color mix(Color from, Color to, float share) {
        return new Color(Math.round(from.getRed() + (to.getRed() - from.getRed()) * share),
                Math.round(from.getGreen() + (to.getGreen() - from.getGreen()) * share),
                Math.round(from.getBlue() + (to.getBlue() - from.getBlue()) * share));
    }

    private static Color faded(Color colour, double alpha) {
        return new Color(colour.getRed(), colour.getGreen(), colour.getBlue(),
                (int) Math.round(Math.clamp(alpha, 0, 1) * 255));
    }
}
