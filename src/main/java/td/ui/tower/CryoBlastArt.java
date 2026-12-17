package td.ui.tower;

import td.ui.being.BeingPainter;
import td.ui.paint.Easing;
import td.ui.paint.FlatShapes;
import td.ui.render.EffectLook;

import java.awt.geom.Path2D;

/**
 * A sudden freeze: spikes of ice of every length shoot out over the ground, the longest to the edge, brightest over the core,
 * and crystals jut up among them and glint. Then the ice cracks across and breaks up, and its pieces melt into the frost it
 * leaves.
 */
final class CryoBlastArt {

    private static final int SPIKES = 13;
    private static final int CRYSTALS = 7;
    private static final int SPLINTERS = 10;

    private static final Beat ICE_SHOOTS = new Beat(0, 0.1);
    private static final Beat FLASHES = new Beat(0, 0.14);
    private static final Beat CRYSTALS_JUT = new Beat(0.02, 0.14);
    private static final double CRYSTALS_SINK = 0.2;
    private static final double SINK_FOR = 0.26;
    private static final Beat ICE_CRACKS = new Beat(0.2, 0.9);
    private static final double PIECES_MELT = 0.36;
    private static final double PIECES_MELT_FOR = 0.24;
    private static final Beat SHEET_GOES = new Beat(0.66, 0.98);

    private final ShellBlast b;

    private CryoBlastArt(ShellBlast b) {
        this.b = b;
    }

    static void ground(ShellBlast blast) {
        blast.lying(SHEET_GOES.left(blast.f()), b -> new CryoBlastArt(b).lying());
    }

    static void standing(ShellBlast b) {
        b.pen().glow(0, -0.2, b.edge() * 1.2, EffectLook.CRYO_BRIGHT, 0.5 * FLASHES.left(b.f()));
        CryoBlastArt art = new CryoBlastArt(b);
        art.crystals(true);
        art.crystal(CRYSTALS, b.between(-0.15, 0.15, 48), b.between(-0.1, 0.1, 49), b.between(-0.2, 0.2, 47), b.between(1.1, 1.5, 46), 0.27);
        art.crystals(false);
        art.splinters();
    }

    private void lying() {
        double out = 0.25 + 0.75 * ICE_SHOOTS.thrown(this.b.f());
        this.b.struck(this.b.edge() * out, EffectLook.CRYO_SHADE, 0.8, EffectLook.CRYO_FIELD, 0.85);
        this.b.pen().ring(this.b.edge() * out, 0.04, BlastPen.color(EffectLook.CRYO_ICE), 0.8);
        // The short spikes lie over the long ones.
        for (int row = 0; row < 2; row++) {
            for (int i = 0; i < SPIKES; i++) {
                if (this.reachesEdge(i) == (row == 0)) {
                    this.spike(i, out);
                }
            }
        }
    }

    private boolean reachesEdge(int i) {
        return i % 3 == 0;
    }

    /** One spike, split down its ridge into a lit and a shaded half and across near the core's edge, where its tones change. */
    private void spike(int i, double out) {
        double angle = (i + 0.95 * (this.b.chance(i) - 0.5)) * Math.PI * 2 / SPIKES + this.b.chance(5) * 6;
        double tip = (this.reachesEdge(i) ? this.b.edge() * (0.96 + 0.04 * this.b.f())
                : this.b.core() * (0.6 + 0.4 * this.b.chance(i + 15)) + (this.b.edge() - this.b.core()) * 0.6 * this.b.chance(i + 20)) * out;
        double half = Math.PI / SPIKES * (0.45 + 1.1 * this.b.chance(i + 30));
        double waist = this.b.core() * (0.35 + 0.3 * this.b.chance(i + 35)) * out;
        double cut = Math.min(this.b.core() * (0.72 + 0.28 * this.b.chance(i + 45)) * out, tip);
        double wide = Math.tan(half) * waist * Easing.clamp01((tip - cut) / (tip - waist));
        double far = cut + (tip - cut) * (0.35 + 0.25 * this.b.chance(i + 40));
        double narrow = wide * (tip - far) / Math.max(1e-6, tip - cut);
        double flash = FLASHES.left(this.b.f());
        for (int side = -1; side <= 1; side += 2) {
            double across = angle + side * Math.PI / 2;
            boolean lit = Math.cos(across) + Math.sin(across) < 0;
            double[] foot = {0, 0};
            double[] flank = BlastShapes.beside(angle, waist, side * Math.tan(half) * waist);
            double[] cutSide = BlastShapes.beside(angle, cut, side * wide);
            double[] farSide = BlastShapes.beside(angle, far, side * narrow);
            this.piece(i * 6 + side, flash, lit ? EffectLook.CRYO_SHEET : EffectLook.CRYO_ICE, foot, flank, cutSide, BlastShapes.at(angle, cut));
            if (tip > cut) {
                EffectLook tone = lit ? EffectLook.CRYO_EDGE : EffectLook.CRYO_FIELD;
                this.piece(i * 6 + side + 2, flash * 0.5, tone, BlastShapes.at(angle, cut), cutSide, farSide, BlastShapes.at(angle, far));
                this.piece(i * 6 + side + 4, flash * 0.5, tone, BlastShapes.at(angle, far), farSide, BlastShapes.at(angle, tip));
            }
        }
    }

    /** One piece of the ice: as the ice cracks it comes loose, slides off a little way, turning, and melts away to nothing. */
    private void piece(int i, double flash, EffectLook tone, double[]... corners) {
        double loose = ICE_CRACKS.thrown(this.b.f());
        double x = 0;
        double y = 0;
        for (double[] corner : corners) {
            x += corner[0] / corners.length;
            y += corner[1] / corners.length;
        }
        double turn = 1.5 * loose * (this.b.chance(i + 320) - 0.5);
        double melted = Easing.inOut((this.b.f() - PIECES_MELT - 0.34 * this.b.chance(i + 300)) / PIECES_MELT_FOR);
        double size = (1 - 0.14 * loose) * (1 - melted);
        double slide = loose * (0.04 + 0.2 * this.b.chance(i + 340));
        double out = Math.max(1e-6, Math.hypot(x, y));
        double cos = Math.cos(turn) * size;
        double sin = Math.sin(turn) * size;
        double[][] moved = new double[corners.length][];
        for (int c = 0; c < corners.length; c++) {
            double dx = corners[c][0] - x;
            double dy = corners[c][1] - y;
            moved[c] = new double[] {x * (1 + slide / out) + dx * cos - dy * sin, y * (1 + slide / out) + dx * sin + dy * cos};
        }
        this.b.pen().fill(FlatShapes.polygon(moved), BeingPainter.mix(BlastPen.color(tone), BlastPen.color(EffectLook.CRYO_BRIGHT), flash), 1);
    }

    private void crystals(boolean behind) {
        for (int i = 0; i < CRYSTALS; i++) {
            double angle = (i + this.b.between(0, 0.8, i + 40)) * Math.PI * 2 / CRYSTALS;
            if (Math.sin(angle) < 0 == behind) {
                double[] at = BlastShapes.at(angle, this.b.core() * this.b.between(0.5, 0.95, i + 50));
                this.crystal(i, at[0], at[1], Math.cos(angle) * 0.4, this.b.between(0.4, 1.1, i + 60), this.b.between(0.11, 0.22, i + 65));
            }
        }
    }

    /** One crystal jutting up, {@code lean} over; it soon goes down again where it stood, each in its own time. */
    private void crystal(int i, double x, double y, double lean, double tall, double wide) {
        double sunk = Easing.inOut((this.b.f() - CRYSTALS_SINK - this.b.between(0, 0.14, i + 55)) / SINK_FOR);
        double up = CRYSTALS_JUT.thrown(this.b.f() - 0.012 * (i % 4)) * (1 + 0.3 * this.b.f()) * (1 - sunk);
        FlatPieces.crystal(this.b.pen(), x, y, lean, tall * up, wide * Math.sqrt(up));
    }

    /** Splinters of ice thrown up by the freeze, glinting as they fall. */
    private void splinters() {
        Path2D.Double all = new Path2D.Double(Path2D.WIND_NON_ZERO);
        for (int i = 0; i < SPLINTERS; i++) {
            double k = Easing.clamp01(this.b.f() / (0.35 + 0.25 * this.b.chance(i + 70)));
            if (k < 1) {
                double angle = (i + this.b.chance(i + 80)) * Math.PI * 2 / SPLINTERS;
                double[] at = BlastShapes.thrown(angle, this.b.edge() * (0.5 + 0.45 * this.b.chance(i + 90)), 0.8, k);
                double r = 0.1 * (1 - k * k);
                all.append(FlatShapes.diamond(at[0], at[1], r * (0.25 + 0.75 * Math.abs(Math.cos(k * 9 + i))), r * 1.5), false);
            }
        }
        this.b.pen().fill(all, EffectLook.CRYO_BRIGHT, 1);
    }
}
