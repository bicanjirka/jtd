package td.ui.being;

import td.ui.paint.EffectLooks;
import td.ui.paint.SceneLight;
import td.ui.paint.Stamps;
import td.ui.render.EffectLook;
import td.util.ThreadConfined;

import java.awt.AlphaComposite;
import java.awt.Color;
import java.awt.Composite;
import java.awt.Graphics2D;
import java.awt.geom.Rectangle2D;
import java.util.ArrayList;
import java.util.List;

/**
 * What effects are built from where they stand on the board: small painted masses in the beings' own hand, each kept
 * as a picture per motif, tone step, size step, pose and light, and placed whole. How strong one shows is the
 * composite's, never part of the picture, so a fading puff walks no new pictures; its colour walks a ramp of
 * {@link EffectLooks#TONE_STEPS} tones.
 */
@ThreadConfined(value = ThreadConfined.Owner.EVENT_DISPATCH_THREAD)
public final class BeingStamps {

    /**
     * What stands: a puff (soft masses, a paler one on top), a tongue of flame, a small fire of a few tongues, a flash,
     * a bead of light, a chip of stone, a thin sliver and a faceted shard. Each motif's size is the one measure that
     * names it: a puff's, a flash's, a bead's or a chip's radius, a tongue's or a shard's height, a fire's size, a
     * sliver's length.
     */
    public enum Motif {
        PUFF,
        TONGUE,
        FIRE,
        FLASH,
        BEAD,
        CHIP,
        SLIVER,
        SHARD
    }

    /** How many poses a motif is kept in: a lean with the wind for what streams, a turn for what has a bearing. */
    public static final int POSES = 5;

    /** Sizes are kept in steps of this many to a doubling, so a small bead keeps its size as well as a large puff. */
    private static final double SIZE_STEPS_PER_DOUBLING = 8;
    /** The radius the reach of each motif is measured at; any will do, large enough that its outlines are smooth. */
    private static final double MEASURED_AT = 100;
    private static final double NO_SHADOW = 0.001;
    private static final long SEED = 17;
    private static final double LEAN_PER_POSE = 0.35;
    /** How far each inner tone of a tongue stands nearer the eye than the one round it, so it is painted over it. */
    private static final double TONGUE_LAYER = 0.05;
    private static final double SHARD_FACETS_FROM = 0.3;
    private static final double SHARD_WAIST = 0.16;
    private static final double SHARD_LEAN = 0.3;
    private static final float FAINTEST = 0.01f;

    /** Each motif's frame in each pose, in shares of its size: the middle of its picture and how far it reaches. */
    private static final Frame[][] FRAMES = frames();

    private record Frame(double centreX, double centreY, double reach) {
    }

    /** {@code steps} holds the tone step, the size step, the pose and the cell's scale, a byte each but the scale. */
    private record Look(Motif motif, EffectLook tone, long steps, SceneLight light) {

        static Look of(Motif motif, EffectLook tone, int toneStep, int sizeStep, int pose, int scale, SceneLight light) {
            return new Look(motif, tone, toneStep | (sizeStep & 0xff) << 8 | pose << 16 | (long) scale << 24, light);
        }
    }

    private BeingStamps() {
    }

    /** {@link #paint(Graphics2D, Motif, EffectLook, int, float, float, float, int, SceneLight, float, int)} in its middle pose. */
    public static void paint(Graphics2D g2, Motif motif, EffectLook tone, int toneStep, float x, float y, float sizeCells,
            int scale, SceneLight light, float alpha) {
        paint(g2, motif, tone, toneStep, x, y, sizeCells, scale, light, alpha, POSES / 2);
    }

    /**
     * Places {@code motif} on its ground point {@code x, y} in board pixels, {@code sizeCells} of a cell of {@code scale}
     * pixels, in step {@code toneStep} of {@code tone}'s ramp, under {@code light}, at {@code alpha} of its strength (set
     * here, not multiplied), in {@code pose} of {@link #POSES}.
     */
    public static void paint(Graphics2D g2, Motif motif, EffectLook tone, int toneStep, float x, float y, float sizeCells,
            int scale, SceneLight light, float alpha, int pose) {
        if (alpha <= FAINTEST || sizeCells <= 0f) {
            return;
        }
        int sizeStep = (int) Math.round(Math.log(sizeCells) / Math.log(2) * SIZE_STEPS_PER_DOUBLING);
        int step = Math.clamp(toneStep, 0, EffectLooks.TONE_STEPS - 1);
        int kept = Math.clamp(pose, 0, POSES - 1);
        double size = keptSize(sizeStep);
        double radius = size * scale;
        Frame frame = FRAMES[motif.ordinal()][kept];
        double centreX = frame.centreX() * radius;
        double centreY = frame.centreY() * radius;
        Composite composite = g2.getComposite();
        if (alpha < 1f) {
            g2.setComposite(AlphaComposite.getInstance(AlphaComposite.SRC_OVER, alpha));
        }
        Stamps.paint(g2, Look.of(motif, tone, step, sizeStep, kept, scale, light), (float) (x + centreX),
                (float) (y + centreY), frame.reach() * radius, g -> {
                    g.translate(-centreX, -centreY);
                    BeingPainter.paint(g, being(motif, EffectLooks.tone(tone, step), EffectLooks.tone(tone,
                            step + EffectLooks.TONE_STEPS / 2), kept, size), 0, radius, light, SEED + kept);
                });
        g2.setComposite(composite);
    }

    /** Which pose leans with {@code wind} (-1 fully west, 1 fully east). */
    public static int leaning(float wind) {
        return Math.clamp(Math.round((Math.clamp(wind, -1f, 1f) + 1f) / 2f * (POSES - 1)), 0, POSES - 1);
    }

    private static double keptSize(int sizeStep) {
        return Math.pow(2, sizeStep / SIZE_STEPS_PER_DOUBLING);
    }

    private static Frame[][] frames() {
        Frame[][] frames = new Frame[Motif.values().length][POSES];
        for (Motif motif : Motif.values()) {
            for (int pose = 0; pose < POSES; pose++) {
                Rectangle2D box = box(being(motif, Color.GRAY, Color.DARK_GRAY, pose, SHARD_FACETS_FROM * 2));
                box.add(box(being(motif, Color.GRAY, Color.DARK_GRAY, pose, SHARD_FACETS_FROM / 2)));
                frames[motif.ordinal()][pose] = new Frame(box.getCenterX() / MEASURED_AT, box.getCenterY() / MEASURED_AT,
                        Math.max(box.getWidth(), box.getHeight()) / 2 / MEASURED_AT);
            }
        }
        return frames;
    }

    private static Rectangle2D box(Being being) {
        return BeingPainter.bounds(being, BeingPainter.silhouette(being, 0, MEASURED_AT, SEED), 0, MEASURED_AT);
    }

    /** {@code motif} one size across in {@code color}, {@code deeper} where it has a deeper tone, in {@code pose}. */
    private static Being being(Motif motif, Color color, Color deeper, int pose, double sizeCells) {
        List<BeingPart> parts = new ArrayList<>();
        double lean = (pose - POSES / 2) * LEAN_PER_POSE;
        switch (motif) {
            case PUFF -> puff(parts, pose % 2 == 0 ? 1 : -1, color);
            case TONGUE -> tongue(parts, 0, 0, 1, 0.32, lean, deeper, color, BeingPainter.mix(color, Color.WHITE, 0.75));
            case FIRE -> fire(parts, lean / 2, pose, deeper, color);
            case FLASH -> {
                parts.add(ball(0, 0, 0, 0.4, BeingPainter.mix(color, Color.WHITE, 0.7), BeingPart.Material.LAMP));
                parts.add(new BeingPart.Halo(at(0, 0, 0), 1.6, color, 0.8));
            }
            case BEAD -> {
                parts.add(ball(0, 0, 0, 1, BeingPainter.mix(color, Color.WHITE, 0.35), BeingPart.Material.LAMP));
                parts.add(new BeingPart.Halo(at(0, 0, 0), 3.2, color, 0.55));
            }
            case CHIP -> parts.add(ball(0, 0, 0.6, 1, color, BeingPart.Material.STONE));
            case SLIVER -> {
                double bearing = Math.PI * pose / POSES;
                double dx = Math.cos(bearing) / 2;
                double dy = Math.sin(bearing) / 2;
                parts.add(BeingPart.Limb.soft(at(-dx, -dy, 0), 0.14, at(dx, dy, 0.1), 0.03, color));
            }
            case SHARD -> shard(parts, SHARD_WAIST, SHARD_LEAN, Math.PI * 2 * pose / POSES, color,
                    sizeCells > SHARD_FACETS_FROM ? 2 : 1);
        }
        return new Being(parts, 0, NO_SHADOW);
    }

    /** Three soft masses and a paler one on top, {@code side} mirroring them. */
    private static void puff(List<BeingPart> parts, int side, Color color) {
        parts.add(ball(-0.42 * side, 0.12, 0.15, 0.6, BeingPainter.mix(color, Color.BLACK, 0.18), BeingPart.Material.SOFT));
        parts.add(ball(0.44 * side, 0.08, 0.2, 0.56, color, BeingPart.Material.SOFT));
        parts.add(ball(0.02 * side, -0.08, 0.5, 0.7, color, BeingPart.Material.SOFT));
        parts.add(ball(-0.16 * side, -0.12, 0.86, 0.42, BeingPainter.mix(color, Color.WHITE, 0.22), BeingPart.Material.SOFT));
    }

    /** One tongue from {@code x, y} up {@code h}, leaning {@code lean} of its height east: three tones round a core. */
    private static void tongue(List<BeingPart> parts, double x, double y, double h, double r, double lean, Color outer,
            Color mid, Color core) {
        double reach = lean * h;
        parts.add(flow(x, y, r * 0.4, r, x + reach, y, h, r * 0.06, outer));
        parts.add(flow(x + reach * 0.08, y + TONGUE_LAYER, r * 0.35, r * 0.66, x + reach * 0.72, y + TONGUE_LAYER, h * 0.72, r * 0.05, mid));
        parts.add(flow(x + reach * 0.1, y + TONGUE_LAYER * 2, r * 0.3, r * 0.36, x + reach * 0.42, y + TONGUE_LAYER * 2, h * 0.42, r * 0.05, core));
    }

    /** A few tongues of different heights round a hot core, flickered by {@code pose}, and a soft halo. */
    private static void fire(List<BeingPart> parts, double wind, int pose, Color outer, Color mid) {
        double[][] tongues = {{0, 0, 1}, {-0.38, 0.05, 0.62}, {0.36, 0.04, 0.7}, {-0.12, 0.1, 0.5}};
        Color core = BeingPainter.mix(mid, Color.WHITE, 0.75);
        for (int i = 0; i < tongues.length; i++) {
            double sway = 0.12 * Math.sin(pose * 5 + i * 1.7);
            double h = tongues[i][2] * (0.9 + 0.1 * Math.sin(pose * 7 + i));
            tongue(parts, tongues[i][0] * 0.42, tongues[i][1], h, 0.22 * (0.7 + 0.3 * tongues[i][2]), wind + sway, outer, mid,
                    core);
        }
        parts.add(new BeingPart.Halo(at(0, 0, 0.35), 0.9, mid, 0.35));
    }

    /**
     * A crystal one high, {@code r} wide at its waist, leaning {@code lean} of its height toward {@code bearing}: a dark
     * core and facets lit toward the eye, or one flat facet and no core where it is too small for more.
     */
    private static void shard(List<BeingPart> parts, double r, double lean, double bearing, Color color, int facets) {
        double tipX = Math.cos(bearing) * lean;
        double tipY = Math.sin(bearing) * lean;
        double midX = tipX / 2;
        double midY = tipY / 2;
        BeingPoint up = at(tipX / 2, tipY / 2, 0.5);
        if (facets == 1) {
            parts.add(plate(midX, midY + r * 0.3, at(r, 0, 0), up, BeingPainter.mix(color, Color.WHITE, 0.22),
                    BeingPainter.mix(color, Color.BLACK, 0.3)));
            return;
        }
        parts.add(BeingPart.Limb.soft(at(0, 0, 0), r * 0.62, at(tipX, tipY, 0.92), r * 0.08,
                BeingPainter.mix(color, Color.BLACK, 0.18)));
        for (int i = 0; i < facets; i++) {
            double a = Math.toRadians(50 + 80 * i);
            parts.add(plate(midX + Math.sin(a) * r * 0.12, midY + 0.02 * (2 - i), at(Math.cos(a) * r, Math.sin(a) * r * 0.55, 0),
                    up, BeingPainter.mix(color, Color.WHITE, 0.34 - 0.13 * i), BeingPainter.mix(color, Color.BLACK, 0.3 + 0.08 * i)));
        }
    }

    private static BeingPoint at(double x, double y, double z) {
        return new BeingPoint(x, y, z);
    }

    private static BeingPart ball(double x, double y, double z, double r, Color color, BeingPart.Material material) {
        return BeingPart.Ball.of(at(x, y, z), r, color, material);
    }

    /** A bar of light that tapers. */
    private static BeingPart flow(double x0, double y0, double z0, double r0, double x1, double y1, double z1, double r1,
            Color color) {
        return BeingPart.Limb.soft(at(x0, y0, z0), r0, at(x1, y1, z1), r1, color).as(BeingPart.Material.LAMP);
    }

    /** A diamond facet round {@code x, y} at half the crystal's height. */
    private static BeingPart plate(double x, double y, BeingPoint across, BeingPoint up, Color front, Color back) {
        return BeingPart.Plate.of(at(x, y, 0.5), across, up, front, back).withSquareness(2);
    }
}
