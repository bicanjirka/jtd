package td.ui.place;

import td.ui.paint.ColorAlpha;
import td.ui.paint.Easing;
import td.ui.paint.FlatShapes;
import td.ui.paint.Glows;
import td.ui.paint.Noise;
import td.ui.paint.RiftLights;
import td.ui.paint.Stamps;
import td.ui.paint.SweepReach;
import td.ui.paint.Tones;
import td.ui.render.BoardDark;
import td.ui.render.PlaceDraw;

import java.awt.AlphaComposite;
import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Composite;
import java.awt.Graphics2D;
import java.awt.geom.Path2D;
import java.awt.geom.Rectangle2D;

/**
 * A rift under a broken crust. Energy moves beneath it and lights the plates it passes, side by side, and the gaps between
 * them; the tear breathes. Before the ground is opened the energy runs out from the tear and lifts shards; after it, cold,
 * it is drawn back in, and thin wisps with it.
 */
final class RiftPlace implements Place {

    private static final Color LIGHT = new Color(0x8A72B8);
    private static final Color RIM = new Color(0x4A3A70);
    private static final Color COLD_RIM = new Color(0x3F7A5C);
    private static final Color SUNK_RIM = new Color(0x0A0810);
    private static final Color VOID = new Color(0x07040D);
    private static final Color SHARD = new Color(0x4A366A);
    private static final Color WISP = new Color(0xA6D2B6);
    private static final BasicStroke RIM_STROKE = new BasicStroke(0.1f, BasicStroke.CAP_BUTT, BasicStroke.JOIN_MITER, 3f);
    /** A light fainter than this is not seen. */
    private static final double FAINTEST = 0.012;
    /** How see-through the light on a plate is at its strongest. */
    private static final double PLATE_LIGHT = 0.22;
    private static final double GAP_LIGHT = 0.65;
    /** How strongly a ground that spreads lights the plates its front passes, and the gaps, and how far to each side, in cells. */
    private static final double FRONT_PLATE = 0.4;
    private static final double FRONT_GAP = 0.95;
    private static final double FRONT_WIDE = 1.7;
    private static final int SHARDS = 26;
    private static final int WISPS = 3;
    private static final int WISP_JOINTS = 14;
    private static final int TEAR_CORNERS = 22;

    private final Crust crust;
    private final double wide;
    private final double tall;
    private final boolean opened;
    private final double grown;
    private final Color light;

    /** The look of a lit plate's kept picture: a plate lies round the same middle in every stage of its ground. */
    private record PlateLight(double x, double y, Color light) {
    }

    RiftPlace(Site site) {
        this.crust = new Crust(site);
        this.wide = site.wide();
        this.tall = site.tall();
        this.opened = site.stage().opened();
        this.grown = site.stage().grown();
        this.light = this.opened ? RiftLights.HAUNTED : LIGHT;
    }

    @Override
    public void paintRelief(Graphics2D g) {
        this.crust.paint(g);
    }

    @Override
    public void paintLife(Graphics2D g, PlaceDraw place, BoardDark dark) {
        double breath = 0.5 + 0.5 * Math.sin(place.seconds() * 1.25);
        if (place.life() > 0) {
            double strength = place.life() * (this.opened ? 0.85 : 0.35 + 0.675 * this.grown);
            Glows.paint(g, this.crust.tear().x(), this.crust.tear().y(), this.opened ? 3.6 : 2.6, this.light, strength * (0.13 + 0.1 * breath));
            this.energy(g, place, strength);
            if (this.opened) {
                this.wisps(g, place);
            } else {
                this.shards(g, place);
            }
        }
        if (this.opened && place.spread() > 0 && place.spread() < 1) {
            this.front(g, SweepReach.front(place.spread(), Math.hypot(this.wide, this.tall) / 2));
        }
        this.tear(g, place, breath, dark.share());
    }

    /** The light that runs under the crust where this ground, spreading from its middle, has come {@code out} cells far. */
    private void front(Graphics2D g, double out) {
        Composite composite = g.getComposite();
        for (Crust.Plate plate : this.crust.plates()) {
            this.lightPlate(g, plate, FRONT_PLATE * this.passed(plate.x(), plate.y(), out));
        }
        g.setComposite(composite);
        for (Crust.Gap gap : this.crust.gaps()) {
            double lit = FRONT_GAP * this.passed(gap.x(), gap.y(), out);
            if (lit > FAINTEST) {
                g.setColor(ColorAlpha.faded(this.light, lit));
                g.fill(gap.shape());
            }
        }
    }

    /** How near the front {@code out} cells far is to {@code x, y}, 1 on it to 0. */
    private double passed(double x, double y, double out) {
        double off = Math.hypot(x - this.wide / 2, y - this.tall / 2) - out;
        // It comes up fast ahead and goes out slowly behind.
        return Easing.inOut(1 - Math.abs(off) / (off > 0 ? FRONT_WIDE : 2 * FRONT_WIDE));
    }

    private void energy(Graphics2D g, PlaceDraw place, double strength) {
        Composite composite = g.getComposite();
        for (Crust.Plate plate : this.crust.plates()) {
            this.lightPlate(g, plate, this.beneath(place.seconds(), plate.x(), plate.y()) * place.life() * PLATE_LIGHT);
        }
        g.setComposite(composite);
        for (Crust.Gap gap : this.crust.gaps()) {
            double pulse = this.pulse(place.seconds(), gap.out()) * strength * 0.7;
            double lit = Math.max(pulse, this.beneath(place.seconds(), gap.x(), gap.y()) * place.life() * GAP_LIGHT);
            if (lit > FAINTEST) {
                g.setColor(ColorAlpha.faded(this.light, lit));
                g.fill(gap.shape());
            }
        }
    }

    /** A plate is broad, so its light is a kept picture, which is laid in little more than half the time a fill takes. */
    private void lightPlate(Graphics2D g, Crust.Plate plate, double strength) {
        if (strength <= FAINTEST) {
            return;
        }
        Rectangle2D box = plate.shape().getBounds2D();
        g.setComposite(AlphaComposite.getInstance(AlphaComposite.SRC_OVER, (float) strength));
        Stamps.paint(g, new PlateLight(plate.x(), plate.y(), this.light), (float) plate.x(), (float) plate.y(), box.getMinX() - plate.x(), box.getMinY() - plate.y(),
                box.getMaxX() - plate.x(), box.getMaxY() - plate.y(), kept -> {
                    kept.translate(-plate.x(), -plate.y());
                    kept.setColor(this.light);
                    kept.fill(plate.shape());
                });
    }

    /** The light that runs through the gaps between the tear and {@code out} cells from it. */
    private double pulse(double seconds, double out) {
        double phase = wrapped(this.opened ? seconds / 4.6 + out / 9 : seconds / 4.6 - out / 9);
        return Math.pow(Math.max(0, 1 - Math.abs(phase - 0.5) / 0.2), 1.5) * Math.clamp(1.15 - out / 5.5, 0, 1);
    }

    /** How strongly the energy lights the crust from beneath at {@code x, y}. */
    private double beneath(double seconds, double x, double y) {
        double out = Math.hypot(this.wide * RiftTimes.across(seconds) - x, this.tall * RiftTimes.down(seconds) - y);
        double reached = Easing.inOut((3.1 - out) / 1.9);
        return reached > 0 ? reached * RiftTimes.beat(seconds, out) : 0;
    }

    /** Splinters of the crust that rise from it, turn and sink again. */
    private void shards(Graphics2D g, PlaceDraw place) {
        Color lit = Tones.toward(SHARD, this.light, 0.6f);
        for (int i = 0; i < SHARDS; i++) {
            double at = wrapped(place.seconds() / 6.5 + Noise.of(i, 590));
            double size = (0.05 + 0.09 * Noise.of(i, 593)) * Math.sin(Math.PI * at) * place.life();
            if (size < 0.012) {
                continue;
            }
            double angle = Noise.of(i, 591) * 2 * Math.PI + place.seconds() * 0.05;
            double out = 0.8 + 5.4 * Noise.of(i, 592);
            double x = this.crust.tear().x() + Math.cos(angle) * out;
            double y = this.crust.tear().y() + Math.sin(angle) * out * 0.9 - at * 0.9;
            double turn = place.seconds() * 0.7 + i;
            double[][] corners = new double[4][];
            for (int k = 0; k < corners.length; k++) {
                double way = turn + k * Math.PI / 2;
                corners[k] = new double[] {x + Math.cos(way) * size * (k % 2 == 0 ? 1.2 : 0.75), y + Math.sin(way) * size};
            }
            g.setColor(SHARD);
            g.fill(FlatShapes.polygon(corners));
            g.setColor(lit);
            g.fill(FlatShapes.polygon(corners[0], corners[1], new double[] {x, y}));
        }
    }

    /** What the tear draws in: thin, headless, wound round it and gone. */
    private void wisps(Graphics2D g, PlaceDraw place) {
        for (int i = 0; i < WISPS; i++) {
            double turn = place.seconds() / 12 + (double) i / WISPS;
            int round = (int) Math.floor(turn);
            double at = turn - round;
            double shown = Math.min(1, 1.5 * Math.sin(Math.PI * at)) * place.life();
            double[][] spine = new double[WISP_JOINTS][];
            for (int k = 0; k < WISP_JOINTS; k++) {
                double back = 1 - at + k * 0.014;
                double angle = 2 * Math.PI * Noise.of(i + WISPS * round, 601) + back * 2.6;
                double out = 0.9 + 5.2 * back + 0.16 * Math.min(1, k / 5.0) * Math.sin(place.seconds() * 2.2 - k * 0.7 + i);
                spine[k] = new double[] {this.crust.tear().x() + Math.cos(angle) * out, this.crust.tear().y() + Math.sin(angle) * out * 0.9};
            }
            g.setColor(ColorAlpha.faded(WISP, 0.34 * shown));
            g.fill(ribbon(spine, 0.085 * shown));
        }
    }

    /** A soft streak along {@code spine}, thickest behind its head and pointed at both ends. */
    private static Path2D.Double ribbon(double[][] spine, double half) {
        int last = spine.length - 1;
        Path2D.Double ribbon = new Path2D.Double();
        for (int k = 0; k <= 2 * last + 1; k++) {
            int i = k <= last ? k : 2 * last + 1 - k;
            double[] before = spine[Math.max(0, i - 1)];
            double[] after = spine[Math.min(last, i + 1)];
            double dx = after[0] - before[0];
            double dy = after[1] - before[1];
            double wide = half * (k <= last ? 1 : -1) * Math.sin(Math.PI * Math.pow((double) i / last, 0.6)) / Math.max(1e-6, Math.hypot(dx, dy));
            FlatShapes.to(ribbon, spine[i][0] - dy * wide, spine[i][1] + dx * wide);
        }
        ribbon.closePath();
        return ribbon;
    }

    /**
     * The tear itself, a long uneven rent. Before the ground is opened it opens only between waves, after it it stands
     * open for good; its rim sinks where a boss's fight is {@code dark}.
     */
    private void tear(Graphics2D g, PlaceDraw place, double breath, float dark) {
        double open = this.opened ? (0.9 + 0.06 * breath * place.life()) * place.torn()
                : (0.3 + 0.525 * this.grown + 0.04 * breath) * place.life();
        if (open <= 0.02) {
            return;
        }
        double[][] edge = new double[TEAR_CORNERS][];
        for (int i = 0; i < TEAR_CORNERS; i++) {
            double angle = 2 * Math.PI * (i + 0.6 * (Noise.of(i, 611) - 0.5)) / TEAR_CORNERS;
            double along = Math.cos(angle) * (1.1 + 0.25 * Noise.of(i, 612)) * Math.min(1, open * 1.5);
            double across = Math.sin(angle) * Math.abs(Math.sin(angle)) * 0.5 * (0.72 + 0.5 * Noise.of(i, 610)) * open;
            edge[i] = new double[] {this.crust.tear().x() + along * 0.88 + across * 0.47, this.crust.tear().y() - along * 0.47 + across * 0.88};
        }
        Path2D.Double rent = FlatShapes.polygon(edge);
        Color rim = Tones.toward(this.opened ? COLD_RIM : RIM, this.light, (float) (place.life() * (0.45 + 0.3 * breath)));
        g.setStroke(RIM_STROKE);
        g.setColor(Tones.toward(rim, SUNK_RIM, 0.7f * dark));
        g.draw(rent);
        g.setColor(VOID);
        g.fill(rent);
    }

    private static double wrapped(double value) {
        return value - Math.floor(value);
    }
}
