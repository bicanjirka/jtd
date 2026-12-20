package td.ui.tower;

import td.ui.being.BeingPainter;
import td.ui.being.BeingPoint;
import td.ui.being.BeingSketch;
import td.ui.render.LoadedShell;

import java.awt.Color;

/**
 * A Mortar's shells before they fly: the colour each kind is known by, the shell as it stands in the crate and is carried,
 * and the top that shows in the barrel it is in.
 */
final class MortarShells {

    /** The radius, in cells, of a shell standing in the crate. */
    static final double WIDE = 0.055;
    /** A standing shell, as shares of its radius: how high its nose is, how high all of it, and the nose's blunt end. */
    static final double NOSE = 1.45;
    static final double WHOLE = NOSE + 1.8;
    private static final double NOSE_END = 0.36;
    /** A Heavy's gold band, as shares of its radius: how far under the nose it ends, how high it is, and how far it stands out. */
    private static final double BAND_HIGH = 0.7;
    private static final double BAND_TO = 0.45;
    private static final double BAND_WIDE = 1.12;

    private static final Color NORMAL = new Color(0x8a90a0);
    private static final Color HEAVY = new Color(0xf2d28a);
    private static final Color NUKE = new Color(0xc8f04a);
    private static final Color NAPALM = new Color(0xff7a2a);
    private static final Color TAR = new Color(0x6a5a80);
    private static final Color CRYO = new Color(0xaae6ff);
    private static final Color FLARE = new Color(0xfffbe0);
    /** A top's drawing, as shares of its radius: a Heavy's larger top, the band across it, a star's points and strokes. */
    private static final double HEAVY_TOP = 1.2;
    private static final double BAND = 0.52;
    private static final double STAR = 0.75;
    private static final double STAR_STROKE = 0.35;
    private static final double FLARE_STAR = 1;
    private static final double FLARE_GLOW = 2.2;
    private static final double FLARE_GLOW_ALPHA = 0.7;
    private static final double NUKE_WIDE = 1.3;
    private static final double[] UP = {0, 0, 1};

    private MortarShells() {
    }

    /** The colour a shell of {@code kind} is known by: in its crate, in the barrel, on the gauge. */
    static Color colourOf(LoadedShell kind) {
        return switch (kind) {
            case NORMAL -> NORMAL;
            case HEAVY -> HEAVY;
            case NUKE -> NUKE;
            case NAPALM -> NAPALM;
            case TAR -> TAR;
            case CRYO -> CRYO;
            case FLARE -> FLARE;
        };
    }

    /**
     * A shell of {@code kind} standing nose up on ({@code x, y, z}), {@code r} round, cut off there but for the topmost
     * {@code showing} of it, in its radii: {@link #WHOLE} is all of it, {@link #NOSE} its nose alone.
     */
    static void standing(BeingSketch b, LoadedShell kind, double x, double y, double z, double r, double showing) {
        Color colour = kind == LoadedShell.HEAVY ? NORMAL : colourOf(kind);
        double shoulder = z + (showing - NOSE) * r;
        double bandTop = shoulder - BAND_TO * r;
        double bare = z;
        if (kind == LoadedShell.HEAVY && bandTop > z) {
            double bandFoot = Math.max(z, bandTop - BAND_HIGH * r);
            if (bandFoot > z) {
                WorkCut.post(b, x, y, z, r, bandFoot, r, WorkCut.SMALL_SIDES, colour);
            }
            WorkCut.post(b, x, y, bandFoot, r * BAND_WIDE, bandTop, r * BAND_WIDE, WorkCut.SMALL_SIDES, HEAVY);
            bare = bandTop;
        }
        if (shoulder > bare) {
            WorkCut.post(b, x, y, bare, r, shoulder, r, WorkCut.SMALL_SIDES, colour);
        }
        double cut = Math.max(0, 1 - showing / NOSE);
        WorkCut.post(b, x, y, Math.max(z, shoulder), r * (1 - (1 - NOSE_END) * cut), z + showing * r, r * NOSE_END,
                WorkCut.SMALL_SIDES, colour);
    }

    /** How much of a shell of {@code kind} still shows, in its radii, once it is in the bore: its cut nose, or nothing for one whose {@link #top} is flat. */
    static double leftShowing(LoadedShell kind) {
        return switch (kind) {
            case NORMAL, NUKE, NAPALM, TAR -> NOSE;
            case HEAVY, CRYO, FLARE -> 0;
        };
    }

    /** How much wider than a Normal shell one of {@code kind} shows in the bore. */
    static double wideOf(LoadedShell kind) {
        return switch (kind) {
            case HEAVY -> HEAVY_TOP;
            case NUKE -> NUKE_WIDE;
            case NORMAL, NAPALM, TAR, CRYO, FLARE -> 1;
        };
    }

    /**
     * The top of a shell of {@code kind} in the bore, {@code r} round at {@code at}, in that kind's own drawing: a
     * Heavy's gold band, a Cryo's white star, a Flare's pale star in its glow, else a cut nose, a Nuke's the widest.
     */
    static void top(BeingSketch m, LoadedShell kind, BeingPoint at, double r) {
        Color colour = colourOf(kind);
        double x = at.x();
        double y = at.y();
        double z = at.z();
        switch (kind) {
            case HEAVY -> {
                double wide = r * wideOf(kind);
                WorkCut.post(m, x, y, z - 0.01, wide, z, wide, WorkCut.GREAT_SIDES, NORMAL);
                m.mark(BeingPainter.mix(colour, Color.WHITE, 0.4), r * BAND, UP, x, y - wide * 0.9, z + 0.004, x,
                        y + wide * 0.9, z + 0.004);
            }
            case CRYO -> {
                m.lamp(x, y, z, r, colour);
                star(m, at, r * STAR, 0, Color.WHITE);
            }
            case FLARE -> {
                m.halo(x, y, z, r * FLARE_GLOW, colour, FLARE_GLOW_ALPHA);
                m.lamp(x, y, z, r * 0.6, colour);
                star(m, at, r * FLARE_STAR, Math.PI / 4, BeingPainter.mix(colour, Color.WHITE, 0.6));
            }
            case NUKE, NORMAL, NAPALM, TAR -> nose(m, at, r * wideOf(kind), colour);
        }
    }

    private static void nose(BeingSketch m, BeingPoint at, double r, Color colour) {
        WorkCut.post(m, at.x(), at.y(), at.z(), r * 1.1, at.z() + r, r * 0.4, WorkCut.SMALL_SIDES, colour);
    }

    /** A four-point star of two crossed strokes over {@code at}, {@code reach} out, turned {@code turn}. */
    private static void star(BeingSketch m, BeingPoint at, double reach, double turn, Color colour) {
        double z = at.z() + 0.004;
        for (int i = 0; i < 2; i++) {
            double cos = reach * Math.cos(turn + Math.PI / 2 * i);
            double sin = reach * Math.sin(turn + Math.PI / 2 * i);
            m.mark(colour, reach * STAR_STROKE, UP, at.x() - cos, at.y() - sin, z, at.x() + cos, at.y() + sin, z);
        }
    }
}
