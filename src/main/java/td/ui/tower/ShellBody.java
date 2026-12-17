package td.ui.tower;

import td.ui.being.BeingPainter;
import td.ui.paint.Easing;
import td.ui.paint.FlatShapes;
import td.ui.render.ShellAim;

import java.awt.Color;
import java.awt.geom.Path2D;
import java.util.ArrayList;
import java.util.List;

/**
 * A shell turned on a lathe, painted along the pen's +x as it stands to the eye: {@code length} is half its whole
 * length and {@code round} half its width, in cells. Every tone of it is a disc swept along its axis, so it
 * foreshortens from a side view to a clean disc seen end on, the bands on it to rings, and nothing on it can be seen
 * to turn over.
 */
record ShellBody(BlastPen pen, double length, double round, ShellAim aim) {

    /** The lit tone is this much smaller than the shell and shifted as far to the light; the gloss is a streak. */
    private static final double LIT_SHIFT = 0.32;
    private static final double LIT_SHIFT_END_ON = 0.2;
    private static final double GLOSS_SHIFT = 0.58;
    private static final double GLOSS_FROM = -0.8;
    private static final double GLOSS_TO = 0.78;
    /** A part shorter than this in half lengths is left without a gloss, which would read as a dot. */
    private static final double SHORT = 0.3;
    /** Seen almost end on, each part before another is this much smaller, so the one behind it shows as a ring. */
    private static final double RING = 0.12;
    private static final double END_ON = 0.8;
    /** Seen end on, fins are this much narrower, so none stands out past the shell. */
    private static final double FOLDED = 0.35;
    /** Pointing less than this to the eye, a disc on the shell is a line. */
    private static final double FLAT = 0.04;
    /** About this many discs stand along a part. */
    private static final int DISCS = 8;
    /** A quarter of a circle as one curve bends this far. */
    private static final double BEND = 0.5523;

    /** A shell's shade, body and light, and how much of its width the light takes. */
    record Tones(Color shade, Color body, Color light, double gloss) {

        /** One colour round a shell of these tones, without a gloss. */
        Tones band(Color color) {
            return new Tones(BeingPainter.mix(color, this.shade, 0.55), color, color, 0);
        }
    }

    /**
     * A part of a shell, {@code from} and {@code to} along it in half lengths. Its outline is half of it from tail to
     * nose: how far along, then how wide, in half lengths and half widths.
     */
    record Part(double[][] outline, double from, double to, Tones tones) {

        /** This part with {@code bands} laid round it, cut where they begin and end, from tail to nose. */
        List<Part> banded(List<Part> bands) {
            List<Part> parts = new ArrayList<>(bands.size() * 2 + 1);
            double at = this.from;
            for (Part band : bands) {
                parts.add(new Part(this.outline, at, band.from, this.tones));
                parts.add(band);
                at = band.to;
            }
            parts.add(new Part(this.outline, at, this.to, this.tones));
            return parts;
        }

        private double half(double x) {
            int i = 0;
            while (i < this.outline.length - 2 && this.outline[i + 1][0] < x) {
                i++;
            }
            double[] a = this.outline[i];
            double[] b = this.outline[i + 1];
            return a[1] + (b[1] - a[1]) * (x - a[0]) / (b[0] - a[0]);
        }

        private List<double[]> sections(double start, double end) {
            List<double[]> sections = new ArrayList<>(this.outline.length + 2);
            sections.add(new double[] {start, this.half(start)});
            for (double[] at : this.outline) {
                if (at[0] > start && at[0] < end) {
                    sections.add(at);
                }
            }
            sections.add(new double[] {end, this.half(end)});
            return sections;
        }
    }

    /** Paints {@code parts}, given from tail to nose, the one nearest the eye last. */
    void paint(List<Part> parts) {
        List<Part> order = this.aim.toward() < 0 ? parts.reversed() : parts;
        double endOn = Easing.inOut(END_ON, 1, Math.abs(this.aim.toward()));
        double shift = LIT_SHIFT + (LIT_SHIFT_END_ON - LIT_SHIFT) * endOn;
        double cos = Math.cos(this.aim.heading());
        double sin = Math.sin(this.aim.heading());
        double ahead = FlatLight.toward(cos, sin) * Math.abs(this.aim.toward());
        double across = FlatLight.toward(-sin, cos);
        double lit = 1 - shift * Math.min(1, Math.hypot(ahead, across));
        for (int i = 0; i < order.size(); i++) {
            Part part = order.get(i);
            double size = this.round * (1 - RING * endOn * i);
            List<double[]> whole = part.sections(part.from, part.to);
            this.sweep(whole, size, new double[] {1, 0, 0}, part.tones.shade);
            this.sweep(whole, size, new double[] {lit, ahead * shift, across * shift}, part.tones.body);
            double from = Math.max(GLOSS_FROM, part.from);
            double to = Math.min(GLOSS_TO, part.to);
            if (to - from > SHORT && part.tones.gloss > 0) {
                double[] streak = {part.tones.gloss, ahead * GLOSS_SHIFT, across * GLOSS_SHIFT};
                this.sweep(part.sections(from, to), size, streak, part.tones.light);
            }
        }
    }

    /**
     * One tone of a part: a disc as large as {@code spot} says first, and as far ahead and across as it says next, all
     * in shares of the shell's own width {@code wide} there, swept along its {@code sections}.
     */
    private void sweep(List<double[]> sections, double wide, double[] spot, Color color) {
        double deep = Math.abs(this.aim.toward());
        int n = sections.size();
        int apart = Math.max(1, n / DISCS);
        double[][] far = new double[n][];
        Path2D.Double side = new Path2D.Double(Path2D.WIND_NON_ZERO);
        Path2D.Double discs = new Path2D.Double(Path2D.WIND_NON_ZERO);
        for (int i = 0; i < n; i++) {
            double r = sections.get(i)[1] * wide;
            double x = sections.get(i)[0] * this.length * this.aim.seen() + r * spot[1];
            double y = r * spot[2];
            FlatShapes.to(side, x, y - r * spot[0]);
            far[i] = new double[] {x, y + r * spot[0]};
            if (deep > FLAT && (i % apart == 0 || i == n - 1)) {
                disc(discs, x, y, r * spot[0] * deep, r * spot[0]);
            }
        }
        for (int i = n - 1; i >= 0; i--) {
            side.lineTo(far[i][0], far[i][1]);
        }
        side.closePath();
        this.pen.fill(side, color, 1);
        // Apart from the side: seen end on that folds over itself, and one path of both would cancel out.
        this.pen.fill(discs, color, 1);
    }

    private static void disc(Path2D.Double p, double x, double y, double rx, double ry) {
        p.moveTo(x, y - ry);
        p.curveTo(x + rx * BEND, y - ry, x + rx, y - ry * BEND, x + rx, y);
        p.curveTo(x + rx, y + ry * BEND, x + rx * BEND, y + ry, x, y + ry);
        p.curveTo(x - rx * BEND, y + ry, x - rx, y + ry * BEND, x - rx, y);
        p.curveTo(x - rx, y - ry * BEND, x - rx * BEND, y - ry, x, y - ry);
        p.closePath();
    }

    /**
     * Two fins from {@code root} back to {@code end}, {@code wide} out, and the one seen edge on between them,
     * {@code stem} wide: all of it behind the shell when that is seen end on.
     */
    void fins(Tones tones, double[] reach, double wide, double stem) {
        double x = reach[0] * this.length * this.aim.seen();
        double back = reach[1] * this.length * this.aim.seen();
        double step = this.length * this.aim.seen();
        double out = this.round * wide * (1 - FOLDED * Easing.inOut(0.6, 1, Math.abs(this.aim.toward())));
        double across = FlatLight.toward(-Math.sin(this.aim.heading()), Math.cos(this.aim.heading()));
        for (int side = -1; side <= 1; side += 2) {
            this.pen.fill(FlatShapes.polygon(new double[] {x, side * this.round * 0.5},
                    new double[] {back + 0.3 * step, side * out}, new double[] {back, side * out},
                    new double[] {back + 0.16 * step, 0}, new double[] {x, 0}), side * across > 0 ? tones.body : tones.shade, 1);
        }
        double half = this.round * stem / 2;
        this.pen.fill(FlatShapes.polygon(new double[] {x, -half}, new double[] {back, -half}, new double[] {back, half},
                new double[] {x, half}), tones.light, 1);
    }
}
