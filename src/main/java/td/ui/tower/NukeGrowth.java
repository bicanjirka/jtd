package td.ui.tower;

import td.ui.being.BeingPainter;
import td.ui.paint.Easing;
import td.ui.paint.EffectLooks;
import td.ui.render.BlastDraw;
import td.ui.render.EffectLook;

import java.awt.Color;

/**
 * How far a Nuke has come at {@code f} of its life: its measures round its ground point, in pixels, and how hot it is.
 * Its fire runs out over the ground to the blast's true edge and stops there, so the player sees what was hit; then it is
 * drawn back in, tears itself off the ground and climbs, heavily and ever more slowly, to the end. The cloud is as high
 * whatever the blast.
 */
record NukeGrowth(double f, double edge, double cell) {

    /** The grown cloud's size, in cells: its cap's middle over the ground, the cap's half width, the stem's at its foot. */
    private static final double HEIGHT = 3.0;
    private static final double CAP = 0.75;
    private static final double STEM = 0.5;
    /** What a wider blast adds to the cap's half width, as a share of the blast's edge. */
    private static final double CAP_OF_EDGE = 0.2;
    /** How high the ball's middle lies before it goes up, in cells. */
    private static final double LIES = 0.5;
    /** When the fire has run out to the edge. */
    private static final double STOPS = 0.13;
    /** When the fire begins to tear itself off the ground. */
    private static final double LIFTS = 0.05;

    static NukeGrowth of(BlastDraw b) {
        return new NukeGrowth(Easing.clamp01(b.progress()), b.edge(), b.unit());
    }

    /** How far out the blast has run, all the way being its edge. */
    double front() {
        return this.edge * (0.25 + 0.75 * Easing.out(this.f / STOPS));
    }

    /** How far the cloud has climbed, from 0 to 1. */
    double rise() {
        double lifted = Math.max(0, this.f - LIFTS);
        double heavy = lifted * lifted / (lifted + 0.07);
        return 0.86 * (1 - Math.exp(-4.4 * heavy)) + 0.15 * lifted;
    }

    /** How far the fire has cooled to a dull red. */
    double cool() {
        return Easing.inOut(0.22, 0.88, this.f);
    }

    /** How white the first bloom still is. */
    double heat() {
        return 1 - Easing.inOut(0.06, 0.32, this.f);
    }

    /** How far the fire has rolled, from 0 to 1: fast as it goes up, slowly and more slowly after, never standing. */
    double rolled() {
        return 0.6 * (1 - Math.exp(-3.5 * this.f)) / (1 - Math.exp(-3.5)) + 0.4 * this.f;
    }

    /** How far the wind has leaned the cloud over. */
    double lean() {
        return 0.32 * Easing.out(this.f) * this.cell;
    }

    /** The cap's half width once it is grown. */
    double grownCap() {
        return CAP * this.cell + CAP_OF_EDGE * this.edge;
    }

    double capHeight() {
        return (LIES + (HEIGHT - LIES) * this.rise()) * this.cell;
    }

    double capWidth() {
        return (0.72 + 0.28 * this.rise()) * this.grownCap();
    }

    double capThickness() {
        return this.capWidth() * (0.8 - 0.14 * this.rise());
    }

    /** The stem's half width at its foot. */
    double stem() {
        return (0.6 + 0.4 * Easing.out(this.f)) * STEM * this.cell;
    }

    /**
     * A puff's body: fire by its height (red beneath, gold on top), white in the first bloom, dull red as it cools.
     * {@code fresh}, from 0 to 1, is how lately it came out of the fire's heart: the freshest cools last.
     */
    Color tone(double height, double fresh) {
        Color deep = EffectLooks.color(EffectLook.NUKE_FIRE_DEEP);
        Color mid = EffectLooks.color(EffectLook.NUKE_FIRE);
        Color fire = height < 0.4 ? BeingPainter.mix(deep, mid, height / 0.4)
                : BeingPainter.mix(mid, EffectLooks.color(EffectLook.NUKE_FIRE_HOT), (height - 0.4) / 0.5);
        Color dull = BeingPainter.mix(EffectLooks.color(EffectLook.NUKE_COOLED_FOOT),
                EffectLooks.color(EffectLook.NUKE_COOLED_CROWN), height);
        double cooled = Easing.clamp01(this.cool() * (1.35 - 0.6 * fresh));
        return BeingPainter.mix(BeingPainter.mix(fire, EffectLooks.color(EffectLook.NUKE_FIRE_CORE), this.heat() * 0.85),
                dull, cooled);
    }

    /** The shadowed underside of what is {@code body}: deep red, or still fire while the blast is white. */
    Color shade(Color body) {
        return BeingPainter.mix(body, BeingPainter.mix(EffectLooks.color(EffectLook.NUKE_UNDERSIDE),
                EffectLooks.color(EffectLook.NUKE_FIRE), this.heat() * 1.5), 0.45 + 0.2 * this.heat());
    }
}
