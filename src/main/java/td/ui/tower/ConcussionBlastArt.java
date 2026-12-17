package td.ui.tower;

import td.ui.being.BeingPainter;
import td.ui.paint.Easing;
import td.ui.paint.FlatShapes;
import td.ui.render.EffectLook;

import java.awt.Color;
import java.awt.geom.Ellipse2D;
import java.awt.geom.Path2D;
import java.util.List;

/**
 * A Heavy of pressure, not fire: a solid disc of dust that opens into one broad wave, its crest bright, and lies down short
 * of the edge it ran to. Behind it the ground is pressed flat, its core broken, and a few torn-up stones lie about.
 */
final class ConcussionBlastArt {

    private static final int LOBES = 9;
    private static final double GOLDEN_ANGLE = 2.39996;
    /** How far out the wave begins, as a share of the edge. */
    private static final double BEGINS = 0.3;
    /** How broad the wave's dust is as it sets out and as it lies, as shares of the edge. */
    private static final double BROAD = 0.46;
    private static final double LIES = 0.27;
    /** How broad the bright crest is in cells, and how much broader as it sets out. */
    private static final double CREST = 0.17;
    private static final double YOUNG_CREST = 0.22;
    /** The stones' half widths in cells. */
    private static final double[] STONES = {0.25, 0.16, 0.19, 0.11, 0.08};
    private static final int CORNERS = 6;

    private static final Beat WAVE_RUNS = new Beat(0, 0.5);
    private static final Beat OPENS = new Beat(0.04, 0.18);
    private static final Beat CREST_GOES = new Beat(0.36, 0.72);
    private static final Beat GROUND_BARES = new Beat(0.08, 0.3);
    private static final Beat CORE_BREAKS = new Beat(0.1, 0.34);
    private static final Beat GLOWS = new Beat(0, 0.2);
    private static final Beat STONES_SINK = new Beat(0.68, 0.96);
    private static final Beat GROUND_GOES = new Beat(0.66, 1);

    private final ShellBlast b;

    private ConcussionBlastArt(ShellBlast b) {
        this.b = b;
    }

    static void ground(ShellBlast blast) {
        blast.lying(GROUND_GOES.left(blast.f()), b -> new ConcussionBlastArt(b).lying());
    }

    static void standing(ShellBlast b) {
        b.pen().glow(0, 0, b.edge(), EffectLook.CONCUSSION_CREST, 0.35 * GLOWS.left(b.f()));
        ConcussionBlastArt art = new ConcussionBlastArt(b);
        for (int i = 0; i < STONES.length; i++) {
            art.stone(i);
        }
    }

    private double front() {
        return this.b.edge() * (BEGINS + (1 - BEGINS) * WAVE_RUNS.thrown(this.b.f()));
    }

    private void lying() {
        double core = Math.min(this.b.core(), this.front());
        this.b.pen().disc(this.front(), EffectLook.CONCUSSION_GROUND, 0.75);
        this.plates(core);
        this.wave();
    }

    /** The wave from its back to its front: dust in lobes, the same in the light, and the hard crest. */
    private void wave() {
        double f = this.b.f();
        double front = this.front();
        double run = WAVE_RUNS.thrown(f);
        double broad = this.b.edge() * (BROAD + (LIES - BROAD) * run);
        this.dust(front, broad, 0.15, 0, this.opened(BlastPen.color(EffectLook.CONCUSSION_BACK)));
        this.dust(front, broad * 0.6, 0.11, 1,
                this.opened(tone(EffectLook.CONCUSSION_DUST, EffectLook.CONCUSSION_BACK, 0.55 * CREST_GOES.gone(f))));
        double crest = (CREST + YOUNG_CREST * (1 - run)) * CREST_GOES.left(f);
        if (crest > 0) {
            this.dust(front, crest, 0.3 * crest, 2, this.opened(BlastPen.color(EffectLook.CONCUSSION_CREST)));
        }
    }

    /** {@code color} once the wave has opened: the whole of it is one bright disc at first, and darkens behind the crest all at once. */
    private Color opened(Color color) {
        return BeingPainter.mix(tone(EffectLook.CONCUSSION_DUST, EffectLook.CONCUSSION_CREST, 0.6), color, OPENS.gone(this.b.f()));
    }

    /** A band of dust from {@code front} back, {@code broad} at most, its back in lobes; a whole disc while that is no wider. */
    private void dust(double front, double broad, double lobe, int kind, Color color) {
        Path2D.Double band = new Path2D.Double(BlastPen.circle(0, 0, front));
        double back = front - broad;
        if (back > 0) {
            double bulge = Math.min(lobe, back * 0.15);
            BlastShapes.ring(band, BlastShapes.heap(back - bulge * 0.6, bulge, 1, LOBES * (kind + 1), this.b.f() * 6,
                    Math.floorMod(this.b.seed(), 9) + kind));
        }
        this.b.pen().fill(band, color, 1);
    }

    /** The core's broken ground, each plate with an edge that catches the light. */
    private void plates(double core) {
        double gap = 0.085 * this.b.core() * CORE_BREAKS.thrown(this.b.f());
        double bare = GROUND_BARES.gone(this.b.f());
        this.b.pen().fill(BlastPen.circle(0, 0, core), this.opened(BlastPen.color(EffectLook.CONCUSSION_CRACK)), 1);
        List<Path2D.Double> plates = BrokenGround.plates(this.b, core, gap);
        for (int i = 0; i < plates.size(); i++) {
            Color flat = BeingPainter.mix(BlastPen.color(EffectLook.CONCUSSION_PIT), BlastPen.color(EffectLook.CONCUSSION_GROUND), 0.3 * (i % 3));
            this.b.pen().fill(plates.get(i), this.opened(BlastPen.color(EffectLook.CONCUSSION_BACK)), 1);
            this.b.pen().g().translate(gap * 0.35, gap * 0.35);
            this.b.pen().fill(plates.get(i), this.opened(BeingPainter.mix(BlastPen.color(EffectLook.CONCUSSION_BACK), flat, bare)), 1);
            this.b.pen().g().translate(-gap * 0.35, -gap * 0.35);
        }
    }

    /** A stone torn up by the wave as it passes, tumbling after it in two hops, and left lying where it stops. */
    private void stone(int i) {
        double angle = this.b.chance(40) * 6 + i * GOLDEN_ANGLE + this.b.between(-0.5, 0.5, i + 41);
        double lay = this.b.edge() * this.b.between(0.2, 0.4, i + 50);
        double stops = this.b.edge() * this.b.between(0.5, 0.9, i + 55);
        double k = Easing.out((this.b.f() - 0.1) / this.b.between(0.4, 0.6, i + 60));
        double r = STONES[i] * Easing.inOut(k * 4) * STONES_SINK.left(this.b.f());
        double[] on = BlastShapes.at(angle, lay + (stops - lay) * k);
        double lift = 0.45 * Math.abs(Math.sin(k * Math.PI * 2)) * (1 - k);
        double turn = k * 4 + i * 2;
        this.b.pen().fill(new Ellipse2D.Double(on[0] - r, on[1] + r * 0.2, r * 2.2, r * 0.8), EffectLook.CONCUSSION_CRACK, 0.5);
        this.chip(i, on[0], on[1] - lift, r, turn, EffectLook.CONCUSSION_BACK);
        this.chip(i, on[0] - r * 0.14, on[1] - lift - r * 0.2, r * 0.74, turn, EffectLook.CONCUSSION_DUST);
        this.chip(i, on[0] - r * 0.22, on[1] - lift - r * 0.36, r * 0.42, turn, EffectLook.CONCUSSION_CREST);
    }

    /** An uneven chip of stone, no side like the next. */
    private void chip(int i, double x, double y, double r, double turn, EffectLook tone) {
        double[][] corners = new double[CORNERS][];
        for (int c = 0; c < CORNERS; c++) {
            int own = i * CORNERS + c;
            double[] at = BlastShapes.at(turn + (c + this.b.between(-0.3, 0.3, own + 100)) * Math.PI * 2 / CORNERS,
                    r * this.b.between(0.7, 1.15, own + 140));
            corners[c] = new double[] {x + at[0], y + at[1] * 0.82};
        }
        this.b.pen().fill(FlatShapes.polygon(corners), tone, 1);
    }

    private static Color tone(EffectLook from, EffectLook to, double share) {
        return BeingPainter.mix(BlastPen.color(from), BlastPen.color(to), share);
    }
}
