package td.ui.paint;

import java.awt.Color;

/**
 * The rule every field on the ground keeps: fainter in its middle, denser in a soft band inside its edge, and a
 * hairline rim on the edge itself, so a patch reads as soft while its thin line still says where it ends. {@code alpha}
 * is the fill's strength at the edge; the rim has its own colour and strength.
 */
public record FieldRule(Color color, int alpha, Color rim, int rimAlpha) {

    /** The fill in a patch's middle, as a share of its strength at the edge. */
    private static final double CENTRE_SHARE = 0.55;
    /** How far in from the edge the fill eases down to its middle, in cells. */
    private static final double BAND_CELLS = 0.22;
    private static final double RIM_CELLS = 0.025;
    private static final double RIM_LEAST = 0.8;
    private static final int RIM_ALPHA = 95;
    /** Looks are told apart this finely by depth; finer shows no smoother an edge. */
    static final int STEPS_PER_PIXEL = 4;

    /** A field of {@code color} at {@code alpha}, its rim in the same colour at the board's usual strength. */
    public static FieldRule of(Color color, int alpha) {
        return new FieldRule(color, alpha, color, RIM_ALPHA);
    }

    public FieldRule withRim(Color rimColor, int rimStrength) {
        return new FieldRule(this.color, this.alpha, rimColor, rimStrength);
    }

    /** The rim's width in board pixels, {@code unit} pixels to a cell. */
    public float rimWidth(int unit) {
        return (float) Math.max(RIM_LEAST, RIM_CELLS * unit);
    }

    /** The fill's colour in a patch's middle. */
    public Color centre() {
        return ColorAlpha.withAlpha(this.color, (int) Math.round(this.alpha * CENTRE_SHARE));
    }

    /**
     * The field's look as the rasteriser reads it, {@code unit} board pixels to a cell and {@code device} pixels of the
     * picture to a board pixel.
     */
    Ramp ramp(int unit, double device) {
        double rimPixels = this.rimWidth(unit) * device;
        double bandPixels = BAND_CELLS * unit * device;
        int middle = (int) Math.ceil((0.5 + Math.max(rimPixels, bandPixels)) * STEPS_PER_PIXEL) + 1;
        int[] colors = new int[middle + 1];
        double[] mixed = new double[4];
        for (int i = 1; i <= middle; i++) {
            double depth = (i - 0.5) / STEPS_PER_PIXEL - 0.5;
            double covered = Math.clamp(depth + 0.5, 0, 1);
            double rimShare = this.rimAlpha / 255.0 * (covered - Math.clamp(depth + 0.5 - rimPixels, 0, 1));
            double toEdge = i == middle ? 0 : Math.clamp(1 - depth / bandPixels, 0, 1);
            double fillShare = this.alpha / 255.0 * (CENTRE_SHARE + (1 - CENTRE_SHARE) * toEdge * toEdge) * covered
                    * (1 - rimShare);
            mixed[0] = rimShare + fillShare;
            mixed[1] = this.rim.getRed() * rimShare + this.color.getRed() * fillShare;
            mixed[2] = this.rim.getGreen() * rimShare + this.color.getGreen() * fillShare;
            mixed[3] = this.rim.getBlue() * rimShare + this.color.getBlue() * fillShare;
            colors[i] = premultiplied(mixed[0], mixed[1], mixed[2], mixed[3]);
        }
        return new Ramp(colors, middle);
    }

    private static int premultiplied(double alpha, double red, double green, double blue) {
        int a = (int) Math.round(alpha * 255);
        return a << 24 | Math.min(a, (int) Math.round(red)) << 16 | Math.min(a, (int) Math.round(green)) << 8
                | Math.min(a, (int) Math.round(blue));
    }

    /**
     * A field's look by how deep a pixel lies, premultiplied: entry 0 is nothing, entry {@code i} up to {@code middle}
     * the colour of a pixel whose centre lies {@code (i - 0.5) / STEPS_PER_PIXEL - 0.5} pixels inside the edge,
     * {@code middle} the patch's middle: a deeper entry is always nearer a disc's heart, so where discs overlap the
     * highest entry is the look.
     */
    record Ramp(int[] colors, int middle) {
    }
}
