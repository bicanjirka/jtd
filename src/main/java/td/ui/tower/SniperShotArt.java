package td.ui.tower;

import td.ui.being.BeingPainter;
import td.ui.paint.Easing;
import td.ui.paint.FlatShapes;
import td.ui.render.BulletDraw;
import td.ui.render.BulletRound;
import td.ui.render.LaserDraw;
import td.ui.render.ShotLaneDraw;

import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.Shape;
import java.awt.geom.AffineTransform;
import java.awt.geom.Ellipse2D;
import java.awt.geom.Line2D;
import java.awt.geom.Path2D;
import java.awt.geom.RoundRectangle2D;
import java.util.function.DoubleUnaryOperator;

/**
 * The Sniper's shots in flight, in flat shapes: each round's head and the streak it leaves in the air. A place of the
 * streak thins from the moment the bullet passed it, so the streak closes from the muzzle on and is gone a moment after
 * the bullet has landed.
 */
final class SniperShotArt {

    private static final int STREAK_STEPS = 14;
    /** The white-hot middle of a streak: its share of the streak's life and of its width. */
    private static final double CORE_LIFE = 0.5;
    private static final double CORE_WIDE = 0.4;
    /** A plain shot that crit: its whole streak turns to this light as it lands, and is this many times as wide. */
    private static final Color CRIT = new Color(0xfffdf0);
    private static final double CRIT_WIDE = 2.2;
    /** A streak's width grows from nothing over this much of its way, in cells. */
    private static final double ROOT = 0.35;
    /** A head that struck is gone into the body in this many ticks. */
    private static final double BURIED = 0.7;

    /**
     * A torn streak's edge: how far apart its teeth are along the way, in cells, how far out they reach, of the streak's half
     * width, and the notch between two, of a tooth's reach.
     */
    private static final double TOOTH = 0.3;
    private static final double TORN_WIDE = 3;
    private static final double TORN_IN = 0.35;

    /** A Long Shot's rings: how far apart, how far they keep from the body it strikes, their radius at first and what it gains, how thick, all in cells; how flat. */
    private static final double RING_GAP = 1.4;
    private static final double RING_CLEAR = 0.9;
    private static final double RING_AT_FIRST = 0.12;
    private static final double RING_OPENS = 0.26;
    private static final double RING_THICK = 0.085;
    private static final double RING_SQUASH = 0.36;

    /** The ground a Long Shot struck along: its rim and its field, and how strong, how thick the rim is, in cells, and which share of its time it is open by and closes from. */
    private static final Color LANE = new Color(0x7288f0);
    private static final Color LANE_FIELD = new Color(0x141a3c);
    private static final double LANE_STRENGTH = 0.6;
    private static final double LANE_RIM = 0.03;
    private static final double LANE_OPEN = 0.3;
    private static final double LANE_CLOSES = 0.5;

    private static final double LASER_CELLS = 0.010;
    private static final double LASER_ALPHA = 0.75;
    private static final double LASER_SHIMMER_HZ = 7;
    private static final Color LASER = new Color(255, 60, 60);
    private static final Color PURSUIT_LINE = new Color(255, 176, 48);
    private static final Color LONG_SHOT_LINE = new Color(170, 215, 255);
    private static final Color LASER_DOT = new Color(0xffd0c8);

    private SniperShotArt() {
    }

    /**
     * How a round is drawn: its colour and the light of its middle, its streak's half width and its head's length, in cells.
     */
    private enum Look {
        PLAIN(new Color(0xa6d674), new Color(0xe4f7c4), 0.032, 0.22),
        FOURTH_SHOT(new Color(0xff5a4a), new Color(0xffe2d6), 0.075, 0.36),
        HOLLOW_POINT(new Color(0xff8a3a), new Color(0xffd9a0), 0.055, 0.3),
        SILVER_ROUND(new Color(0xc8d0dc), Color.WHITE, 0.036, 0.42),
        SNAP_SHOT(new Color(0x4fdcf5), new Color(0xe8fcff), 0.045, 0.3),
        LONG_SHOT(new Color(0xb9c8ff), Color.WHITE, 0.1, 0.7);

        private final Color color;
        private final Color light;
        private final double wide;
        private final double head;

        Look(Color color, Color light, double wide, double head) {
            this.color = color;
            this.light = light;
            this.wide = wide;
            this.head = head;
        }
    }

    private static Look lookOf(BulletRound round) {
        return switch (round) {
            case PLAIN -> Look.PLAIN;
            case FOURTH_SHOT -> Look.FOURTH_SHOT;
            case HOLLOW_POINT -> Look.HOLLOW_POINT;
            case SILVER_ROUND -> Look.SILVER_ROUND;
            case SNAP_SHOT -> Look.SNAP_SHOT;
            case LONG_SHOT -> Look.LONG_SHOT;
        };
    }

    /** The colour {@code round} is known by. */
    static Color colorOf(BulletRound round) {
        return lookOf(round).color;
    }

    /** The light in the middle of {@code round}. */
    static Color lightOf(BulletRound round) {
        return lookOf(round).light;
    }

    private static Color shadeOf(Look look) {
        return BeingPainter.mix(look.color, Color.BLACK, 0.38);
    }

    static void bullet(Graphics2D g2, BulletDraw bullet) {
        Look look = lookOf(bullet.round());
        Way way = Way.of(bullet, look.head);
        double life = bullet.round().streakTicks();
        if (way.length < 1e-3 || way.tail(life) >= 1) {
            return;
        }
        BlastPen.round(g2, bullet.fromX(), bullet.fromY(), bullet.cellPixels(), pen -> {
            boolean crit = bullet.critical() && look == Look.PLAIN;
            switch (look) {
                case PLAIN -> pen.fill(way.streak(life, crit ? look.wide * CRIT_WIDE : look.wide), crit ? CRIT : look.color, 1);
                case SILVER_ROUND, SNAP_SHOT, FOURTH_SHOT ->
                        pen.fill(way.streak(life, look.wide), look.color, 1);
                case HOLLOW_POINT -> {
                    pen.fill(way.torn(life, look.wide * TORN_WIDE), shadeOf(look), 1);
                    pen.fill(way.streak(life, look.wide), look.color, 1);
                }
                case LONG_SHOT -> {
                    rings(pen, way, look, life);
                    pen.fill(way.streak(life, look.wide), look.color, 1);
                }
            }
            if (!crit) {
                pen.fill(way.streak(life * CORE_LIFE, look.wide * CORE_WIDE), look.light, 1);
            }
            if (way.covered > 0.02) {
                head(pen, way, look, way.covered);
            }
        });
    }

    /** The head of a round, {@code size} cells long, its tip where the bullet is, split along its middle into a lit and a shaded half. */
    private static void head(BlastPen pen, Way way, Look look, double size) {
        double[] at = way.at(way.head);
        double[] ahead = way.heading(way.head);
        AffineTransform place = new AffineTransform(ahead[0] * size, ahead[1] * size, -ahead[1] * size, ahead[0] * size, at[0], at[1]);
        // The side to the right of the way is the lit one while it leads toward the light.
        double lit = FlatLight.toward(-ahead[1], ahead[0]) > 0 ? 1 : -1;
        pen.fill(place.createTransformedShape(half(look, -lit)), shadeOf(look), 1);
        pen.fill(place.createTransformedShape(half(look, lit)), BeingPainter.mix(look.color, look.light, 0.75), 1);
    }

    /** One half of a head one unit long, its tip at the origin, on the side {@code s} of the way it flies. */
    private static Path2D.Double half(Look look, double s) {
        return switch (look) {
            case PLAIN -> side(s, new double[][] {{0, 0}, {-0.35, 0.16}, {-1, 0}});
            case FOURTH_SHOT -> side(s, new double[][] {{0, 0}, {-0.3, 0.2}, {-0.5, 0.26}, {-0.95, 0.26}, {-0.85, 0}});
            // Burst open: a blunt, hollow front, its petals bent back.
            case HOLLOW_POINT -> side(s, new double[][] {{-0.16, 0}, {0, 0.24}, {-0.14, 0.46}, {-0.5, 0.52}, {-0.32, 0.3}, {-0.95, 0.2}, {-0.95, 0}});
            case SILVER_ROUND -> side(s, new double[][] {{0, 0}, {-0.4, 0.07}, {-0.5, 0.4}, {-0.6, 0.07}, {-1, 0}});
            case SNAP_SHOT -> {
                Path2D.Double heads = side(s, new double[][] {{0, 0}, {-0.42, 0.42}, {-0.68, 0.42}, {-0.26, 0}});
                heads.append(side(s, new double[][] {{-0.48, 0}, {-0.86, 0.38}, {-1.1, 0.38}, {-0.74, 0}}), false);
                yield heads;
            }
            case LONG_SHOT -> side(s, new double[][] {{0, 0}, {-0.45, 0.17}, {-0.62, 0.26}, {-0.6, 0.12}, {-1, 0}});
        };
    }

    private static Path2D.Double side(double s, double[][] corners) {
        double[][] on = new double[corners.length][];
        for (int i = 0; i < corners.length; i++) {
            on[i] = new double[] {corners[i][0], corners[i][1] * s};
        }
        return FlatShapes.polygon(on);
    }

    /** The rings of air a Long Shot leaves across its way, each widening and thinning from when it passed. */
    private static void rings(BlastPen pen, Way way, Look look, double life) {
        for (double far = RING_GAP * 0.7; far < Math.min(way.head * way.length, way.length - RING_CLEAR); far += RING_GAP) {
            double s = far / way.length;
            double gone = way.age(s) / life;
            if (gone >= 1) {
                continue;
            }
            double r = RING_AT_FIRST + RING_OPENS * Easing.out(gone);
            double thick = RING_THICK * Math.pow(1 - gone, 0.8);
            double[] at = way.at(s);
            double[] ahead = way.heading(s);
            Path2D.Double ring = new Path2D.Double(Path2D.WIND_EVEN_ODD);
            double in = r - thick;
            ring.append(new Ellipse2D.Double(-r * RING_SQUASH, -r, r * RING_SQUASH * 2, r * 2), false);
            ring.append(new Ellipse2D.Double(-in * RING_SQUASH, -in, in * RING_SQUASH * 2, in * 2), false);
            AffineTransform place = new AffineTransform(ahead[0], ahead[1], -ahead[1], ahead[0], at[0], at[1]);
            pen.fill(place.createTransformedShape(ring), look.color, 1);
        }
    }

    /** The way a bullet takes, in cells round where it was fired from; a share of it runs 0 to 1. */
    private static final class Way {

        private final double toX;
        private final double toY;
        private final double bowX;
        private final double bowY;
        private final double length;
        private final double age;
        private final double flight;
        private final double head;
        /** How much of the way behind the bullet its head hides, in cells. */
        private final double covered;

        private Way(double toX, double toY, double bow, double age, double flight, double headLength) {
            this.toX = toX;
            this.toY = toY;
            this.bowX = toX / 2 - toY * bow;
            this.bowY = toY / 2 + toX * bow;
            this.length = Math.hypot(toX, toY);
            this.age = age;
            this.flight = flight;
            this.head = Math.clamp(age / flight, 0, 1);
            this.covered = headLength * (1 - Easing.clamp01((age - flight) / BURIED)) * Math.min(1, this.head * this.length / headLength);
        }

        static Way of(BulletDraw b, double headLength) {
            return new Way((b.toX() - b.fromX()) / b.cellPixels(), (b.toY() - b.fromY()) / b.cellPixels(), b.bow(), b.age(),
                    b.flight(), headLength);
        }

        double[] at(double s) {
            double rest = 2 * (1 - s) * s;
            return new double[] {rest * this.bowX + s * s * this.toX, rest * this.bowY + s * s * this.toY};
        }

        double[] heading(double s) {
            double dx = 2 * (1 - 2 * s) * this.bowX + 2 * s * this.toX;
            double dy = 2 * (1 - 2 * s) * this.bowY + 2 * s * this.toY;
            double d = Math.max(1e-9, Math.hypot(dx, dy));
            return new double[] {dx / d, dy / d};
        }

        /** How many ticks ago the bullet passed {@code s}. */
        double age(double s) {
            return this.age - s * this.flight;
        }

        /** Where a streak ends whose every place lasts {@code life} ticks. */
        double tail(double life) {
            return Math.clamp((this.age - life) / this.flight, 0, 1);
        }

        /** How wide a streak is at {@code s}, of its full width. */
        private double left(double s, double life) {
            double gone = Easing.clamp01(this.age(s) / life);
            // It closes to a point under the head, which is in front of it.
            double behind = this.covered <= 0 ? 1 : Easing.clamp01((this.head - s) * this.length / this.covered);
            return Math.pow(1 - gone, 0.8) * Easing.clamp01(s * this.length / ROOT) * behind;
        }

        Path2D.Double streak(double life, double wide) {
            return this.streak(life, wide, _ -> 0);
        }

        /** A streak that runs {@code aside} of the way, by the share of it. */
        private Path2D.Double streak(double life, double wide, DoubleUnaryOperator aside) {
            double tail = this.tail(life);
            double[][] back = new double[STREAK_STEPS + 1][];
            Path2D.Double p = new Path2D.Double();
            for (int i = 0; i <= STREAK_STEPS; i++) {
                double s = tail + (this.head - tail) * i / STREAK_STEPS;
                double w = wide * this.left(s, life);
                double off = aside.applyAsDouble(s);
                double[] at = this.at(s);
                double[] ahead = this.heading(s);
                FlatShapes.to(p, at[0] - ahead[1] * (off + w), at[1] + ahead[0] * (off + w));
                back[i] = new double[] {at[0] - ahead[1] * (off - w), at[1] + ahead[0] * (off - w)};
            }
            for (int i = STREAK_STEPS; i >= 0; i--) {
                p.lineTo(back[i][0], back[i][1]);
            }
            p.closePath();
            return p;
        }

        /** A streak with a torn edge: teeth that stay where the bullet cut them, set off side by side. */
        Path2D.Double torn(double life, double wide) {
            double tail = this.tail(life);
            int first = (int) Math.ceil(tail * this.length / TOOTH);
            int last = (int) Math.floor((this.head * this.length - this.covered) / TOOTH);
            Path2D.Double p = new Path2D.Double();
            FlatShapes.to(p, this.at(tail)[0], this.at(tail)[1]);
            for (int i = first; i <= last; i++) {
                this.corner(p, i, wide * (i % 2 == 0 ? 1 : TORN_IN), life);
            }
            double[] under = this.at(this.head);
            p.lineTo(under[0], under[1]);
            for (int i = last; i >= first; i--) {
                this.corner(p, i, -wide * (i % 2 == 0 ? TORN_IN : 1), life);
            }
            p.closePath();
            return p;
        }

        private void corner(Path2D.Double p, int tooth, double aside, double life) {
            double s = tooth * TOOTH / this.length;
            double off = aside * this.left(s, life);
            double[] at = this.at(s);
            double[] ahead = this.heading(s);
            p.lineTo(at[0] - ahead[1] * off, at[1] + ahead[0] * off);
        }
    }

    /**
     * The ground a shot struck along: a dark field at its true width under a rim, which opens along the line as the shot
     * flew and closes on it from both sides.
     */
    static void lane(Graphics2D g2, ShotLaneDraw lane) {
        double half = lane.wide() * (1 - Easing.inOut(LANE_CLOSES, 1, lane.progress()));
        double along = Math.atan2(lane.toY() - lane.fromY(), lane.toX() - lane.fromX());
        double length = Math.hypot(lane.toX() - lane.fromX(), lane.toY() - lane.fromY()) * Easing.out(lane.progress() / LANE_OPEN);
        if (half <= 0 || length <= 0) {
            return;
        }
        BlastPen.round(g2, lane.fromX(), lane.fromY(), 1, pen -> {
            double rim = Math.max(1 / pen.g().getTransform().getScaleX(), LANE_RIM * lane.cellPixels());
            pen.g().rotate(along);
            double in = Math.max(0, half - rim / 2);
            Shape field = new RoundRectangle2D.Double(0, -in, length + in, 2 * in, 2 * in, 2 * in);
            pen.fill(field, LANE_FIELD, LANE_STRENGTH);
            pen.g().setColor(LANE);
            pen.g().setStroke(new BasicStroke((float) rim));
            pen.g().draw(field);
        });
    }

    private static BasicStroke round(double width) {
        return new BasicStroke((float) width, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND);
    }

    /**
     * A hairline from the lens to the enemy over a faint halo that shimmers, and a dot where it lands: red where it
     * hunts, amber where it pursues, pale blue where a Long Shot aims.
     */
    static void laser(Graphics2D g2, LaserDraw laser) {
        Color tone = switch (laser.sight()) {
            case HUNT -> LASER;
            case PURSUIT -> PURSUIT_LINE;
            case LONG_SHOT -> LONG_SHOT_LINE;
        };
        double scale = laser.cellPixels();
        double shimmer = 0.85 + 0.15 * Math.sin(2 * Math.PI * LASER_SHIMMER_HZ * laser.seconds());
        Line2D.Double line = new Line2D.Double(laser.fromX(), laser.fromY(), laser.toX(), laser.toY());
        g2.setStroke(round(LASER_CELLS * scale * 4));
        g2.setColor(TowerLifeArt.faded(tone, 0.14 * shimmer));
        g2.draw(line);
        g2.setStroke(round(Math.max(0.6, LASER_CELLS * scale)));
        g2.setColor(TowerLifeArt.faded(BeingPainter.mix(tone, Color.WHITE, 0.3), LASER_ALPHA * shimmer));
        g2.draw(line);
        TowerLifeArt.glow(g2, laser.toX(), laser.toY(), scale * 0.09, tone, 0.7 * shimmer);
        double dot = scale * 0.018;
        g2.setColor(TowerLifeArt.faded(LASER_DOT, 0.95));
        g2.fill(new Ellipse2D.Double(laser.toX() - dot, laser.toY() - dot, dot * 2, dot * 2));
    }
}
