package td.ui.tower;

import td.ui.paint.Easing;
import td.ui.paint.FlatShapes;
import td.ui.render.EffectLook;
import td.ui.render.LoadedMissile;

import java.awt.geom.Path2D;
import java.util.function.DoubleUnaryOperator;

/**
 * What an Aerie's missile leaves along its curve, in cells round it: full just behind it, then a hair of its deep tone,
 * so each of many flying in a row has dark before it and stands alone. It is see-through, so the stone it follows leads.
 */
final class MissileTails {

    /** How much of a tail is bright and full, and how wide the hair behind that is at first, in cells to each side. */
    private static final double FULL = 0.5;
    private static final double HAIR = 0.011;
    /** A tail this long on screen, in cells, has room for all that grows from it. */
    private static final double ROOMY_CELLS = 0.6;
    /**
     * How much of the floor each of a tail's layers hides: where they lie over each other, just behind the missile, it
     * is densest, so the stone stays the one solid thing and a volley does not read as a chain.
     */
    private static final double SHEER = 0.4;

    private final BlastPen pen;
    private final TrailShape way;
    private final double r;
    private final double room;

    private MissileTails(BlastPen pen, TrailShape way, double r) {
        this.pen = pen;
        this.way = way;
        this.r = r;
        this.room = way.room(ROOMY_CELLS);
    }

    /**
     * The tail of a missile of {@code kind}, {@code r} to each side, and the light round a Moonstone, which it
     * flies in.
     */
    static void paint(BlastPen pen, LoadedMissile kind, TrailShape way, double r) {
        if (kind == LoadedMissile.MOONSTONE) {
            pen.glow(0, 0, r * 4, EffectLook.PEARL_GOLD, 0.2);
            pen.glow(0, 0, r * 2.2, EffectLook.PEARL, 0.4);
        }
        if (!way.shows()) {
            return;
        }
        MissileTails tail = new MissileTails(pen, way, r);
        switch (kind) {
            case FROST -> tail.frost();
            case RUBY -> tail.ruby();
            case SHADE -> tail.shade();
            case MOONSTONE -> tail.moonstone();
        }
    }

    /** How wide a whole tail is at {@code t} of it, {@code wide} at its widest. */
    private static double full(double wide, double t) {
        return Math.max(HAIR * (1 - t), wide * Math.pow(Math.max(0, 1 - t / (FULL * 1.2)), 0.9) * Math.min(1, 0.4 + t * 6));
    }

    private static DoubleUnaryOperator taper(double wide) {
        return t -> wide * (1 - t) * Math.min(1, 0.4 + t * 4);
    }

    /** Two shapes of one tone as one, which fills once. */
    private static Path2D.Double both(Path2D.Double one, Path2D.Double other) {
        one.append(other, false);
        return one;
    }

    private void whole(double wide, EffectLook tone) {
        this.pen.fill(this.way.band(1, t -> full(wide, t)), tone, SHEER);
    }

    private void frost() {
        this.needles(0.27, 3.2, 0.37, EffectLook.CRYO_SHEET);
        this.whole(this.r * 0.66, EffectLook.CRYO_EDGE);
        this.pen.fill(this.way.band(FULL, taper(this.r * 0.36)), EffectLook.CRYO_BRIGHT, SHEER);
    }

    /** Three blades in a fan, split right behind the diamond: a long one between two short, broad ones. */
    private void ruby() {
        this.pen.fill(both(this.blade(-1, 1), this.blade(1, 1)), EffectLook.RUBY_DARK, SHEER);
        this.pen.fill(both(this.blade(-1, 0.6), this.blade(1, 0.6)), EffectLook.RUBY_STONE, SHEER);
        this.whole(this.r * 0.62, EffectLook.RUBY_DARK);
        this.pen.fill(this.way.band(FULL, taper(this.r * 0.42)), EffectLook.RUBY_STONE, SHEER);
        this.pen.fill(this.way.band(FULL * 0.6, taper(this.r * 0.24)), EffectLook.RUBY_LIT, SHEER);
    }

    /**
     * One short blade, {@code wide} of its whole width, leaving the way to its {@code side} and beating as it flies.
     */
    private Path2D.Double blade(int side, double wide) {
        double beat = 1 + 0.18 * Math.sin(this.way.laidAt(0) * 5 + side);
        DoubleUnaryOperator out = t -> side * this.r * this.room * (0.25 + 1.7 * beat * t);
        DoubleUnaryOperator half = t -> this.r * 0.5 * wide * Math.sin(Math.PI * Math.pow(Math.min(1, 0.12 + t * 0.88), 0.7));
        return this.way.strand(FULL * 0.95, half, out);
    }

    /**
     * Needles grown off the full half of the tail, one every {@code gap} to either side in turn, leaning {@code out}
     * from it.
     */
    private void needles(double gap, double reach, double out, EffectLook tone) {
        double along = Math.sqrt(1 - out * out);
        Path2D.Double needles = new Path2D.Double(Path2D.WIND_NON_ZERO);
        this.way.each(gap, (k, age, t) -> {
            int side = k % 2 == 0 ? 1 : -1;
            double grown = this.room * Easing.inOut(0.04, 0.22, t) * Easing.inOut(FULL * 1.4, FULL * 0.7, t);
            double length = this.r * reach * grown;
            TrailShape.Place foot = this.way.at(age, 0);
            TrailShape.Place hip = this.way.at(Math.min(1, age + 0.08 * grown), 0);
            needles.append(FlatShapes.polygon(foot.xy(), new double[] {
                foot.x() + (foot.backX() * along - side * foot.backY() * out) * length,
                foot.y() + (foot.backY() * along + side * foot.backX() * out) * length}, hip.xy()), false);
        });
        this.pen.fill(needles, tone, SHEER);
    }

    /**
     * A dark veil edged pale on its lit side, which wavers more the further back it is and comes apart into two
     * wisps.
     */
    private void shade() {
        this.pen.fill(both(this.wisp(0.97, 1, 0.86, 0), this.wisp(0.75, -1, 0.86, 0)), EffectLook.SHADE_RIM, SHEER);
        this.pen.fill(both(this.wisp(1, 1, 0.52, 0.2), this.wisp(0.77, -1, 0.52, 0.2)), EffectLook.SHADE_VEIL, SHEER);
    }

    /**
     * One wisp {@code share} of the tail long and {@code wide}, parting to its {@code side} and drifting {@code off}
     * the light.
     */
    private Path2D.Double wisp(double share, int side, double wide, double off) {
        DoubleUnaryOperator half = t -> this.r * wide * Math.pow((1 - t) * Math.max(0, 1 - t * share), 0.8)
                * Math.min(1, 0.7 + t * 2);
        DoubleUnaryOperator middle = t -> this.r * this.room * (side * 1.3 * Math.pow(t * share, 2.2)
                + 0.9 * t * share * Math.sin(this.way.laidAt(t * share) * 8 + side * 0.5) + off * this.away(t * share) * (1 - t));
        return this.way.strand(share, half, middle);
    }

    /** Which side of the way is turned from the light at {@code t} of the tail, from -1 to 1. */
    private double away(double t) {
        TrailShape.Place at = this.way.at(this.way.ageOf(t), 0);
        return FlatLight.toward(at.backY(), -at.backX());
    }

    /** A blade of white edged in gold, the two closing to one thread. */
    private void moonstone() {
        this.whole(this.r * 0.8, EffectLook.PEARL_GOLD);
        this.pen.fill(this.way.band(FULL * 1.1, taper(this.r * 0.5)), EffectLook.PEARL, SHEER);
    }
}
