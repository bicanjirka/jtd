package td.ui.place;

import td.ui.paint.Easing;
import td.ui.paint.FlatShapes;
import td.ui.paint.Noise;

import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.Shape;
import java.awt.geom.Path2D;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.function.DoubleUnaryOperator;

/**
 * Long ridges of sand from above, lying across the wind: a broad lit slope up to a sharp crest, cut into arcs, and a dark
 * slip face under it. Turned over, their other side is in the light. They sink to the lanes, and something may crawl in the troughs between.
 */
final class Dunes {

    /** Laid in this order over the floor, each farther up to the crest than the one before. */
    static final Color SLOPE = new Color(0x1F2A29);
    static final Color LIT = new Color(0x29322C);
    static final Color BRIGHT = new Color(0x343B30);
    static final Color SHADE_FOOT = new Color(0x111C1E);
    static final Color SHADE = new Color(0x0B1416);
    /** In cells: how far apart the ridges lie, and the steps their lines are worked out in. */
    private static final double APART = 2.05;
    private static final double FINE = 0.09;
    /** How far past the board's sides a ridge's height is known. */
    private static final double ASIDE = 3;
    /** How near a lane may come to a trough something crawls in. */
    private static final double CLEAR_OF_LANE = 0.75;

    private final double wide;
    private final double tall;
    private final LaneGaps lanes;
    /** 1 as the wind laid them, -1 turned over. */
    private final int side;
    private final List<double[]> heights = new ArrayList<>();
    private final List<Tone> tones = new ArrayList<>();

    private record Tone(Shape shape, Color color) {
    }

    /** A stretch of the trough under a {@code ridge} that no lane comes near, from one cell across the board to another. */
    record Trough(int ridge, double from, double to) {

        double length() {
            return this.to - this.from;
        }

        /** How far out of the sand a body in it lies at {@code x}: it goes under a small dune at either end. */
        double bare(double x) {
            return Easing.inOut((Math.min(x - this.from, this.to - x) - 0.1) / 0.4);
        }
    }

    Dunes(Place.Site site) {
        this.wide = site.wide();
        this.tall = site.tall();
        this.lanes = new LaneGaps(site);
        this.side = site.board().turned() ? -1 : 1;
        for (int ridge = 0; ridge < this.ridges(); ridge++) {
            this.heights.add(this.heightsOf(ridge));
        }
        for (int k = 0; k < this.ridges(); k++) {
            this.lay(this.side > 0 ? k : this.ridges() - 1 - k);
        }
    }

    void paint(Graphics2D g) {
        for (Tone tone : this.tones) {
            g.setColor(tone.color());
            g.fill(tone.shape());
        }
    }

    private int ridges() {
        return (int) Math.ceil(this.tall / APART) + 3;
    }

    private void lay(int ridge) {
        this.tones.add(new Tone(this.slope(ridge, 1.18), SLOPE));
        this.tones.add(new Tone(this.slope(ridge, 0.62), LIT));
        this.tones.add(new Tone(this.slope(ridge, 0.2), BRIGHT));
        this.tones.add(new Tone(this.slip(ridge, 0.98), SHADE_FOOT));
        this.tones.add(new Tone(this.slip(ridge, 0.64), SHADE));
    }

    /** The windward side: from the crest to an even line that knows nothing of the arcs, so it lies flat. */
    private Shape slope(int ridge, double share) {
        return this.band(ridge, x -> {
            double crest = this.crest(ridge, x);
            double foot = this.spine(ridge, x) - this.side * (1.12 + 0.1 * Math.sin(x * 1.1 + ridge * 2.3));
            return crest + (foot - crest) * share * this.height(ridge, x);
        });
    }

    private Shape slip(int ridge, double deep) {
        return this.band(ridge, x -> this.crest(ridge, x) + this.side * deep * this.height(ridge, x) * (0.12 + 0.88 * arc(ridge, x)));
    }

    private Shape band(int ridge, DoubleUnaryOperator edge) {
        Path2D.Double band = new Path2D.Double();
        int steps = (int) Math.ceil((this.wide + 1) / FINE);
        for (int i = 0; i <= steps; i++) {
            double x = -0.5 + i * FINE;
            FlatShapes.to(band, x, this.crest(ridge, x));
        }
        for (int i = steps; i >= 0; i--) {
            double x = -0.5 + i * FINE;
            band.lineTo(x, edge.applyAsDouble(x));
        }
        band.closePath();
        return band;
    }

    /** The line a ridge follows, before its crest is cut into arcs. */
    private double spine(int ridge, double x) {
        return (ridge - 0.6) * APART - 0.2 * (x - this.wide / 2) + 0.34 * Math.sin(x * 0.55 + 6.3 * Noise.of(ridge, 702))
                + 0.3 * (Noise.of(ridge, 703) - 0.5);
    }

    private double crest(int ridge, double x) {
        return this.spine(ridge, x) - this.side * 0.62 * arc(ridge, x);
    }

    /** How far into its arc a crest is at {@code x}: nothing at a horn, all in the middle. */
    private static double arc(int ridge, double x) {
        double along = x / (3.1 + 1.5 * Noise.of(ridge, 700)) + Noise.of(ridge, 701) + 0.16 * Math.sin(x * 0.9 + ridge * 2.1);
        double sin = Math.sin(Math.PI * along);
        return Math.sqrt(sin * sin + 0.012);
    }

    /** How high a ridge stands at {@code x}, from 0 to 1. */
    private double height(int ridge, double x) {
        double[] heights = this.heights.get(ridge);
        double at = Math.clamp((x + ASIDE) / FINE, 0, heights.length - 1.001);
        int i = (int) at;
        return heights[i] + (heights[i + 1] - heights[i]) * (at - i);
    }

    /** It sinks gently toward a lane, and a stump between two lanes doesn't rise at all. */
    private double[] heightsOf(int ridge) {
        double[] free = new double[(int) Math.ceil((this.wide + 2 * ASIDE) / FINE) + 1];
        for (int i = 0; i < free.length; i++) {
            free[i] = this.free(ridge, i * FINE - ASIDE);
        }
        int soft = (int) (0.7 / FINE);
        return softened(softened(narrowed(free, (int) (0.6 / FINE)), soft), soft);
    }

    /** How high the lanes let it stand, cut off as sharply as they come. */
    private double free(int ridge, double x) {
        double y = this.crest(ridge, x);
        double off = Math.min(this.lanes.at(x, y), this.lanes.at(x, y + this.side * 0.35) + 0.1);
        return Easing.inOut((off - 0.05) / 0.7) * (0.62 + 0.38 * Math.sin(x * 0.7 + 6.3 * Noise.of(ridge, 704)));
    }

    private static double[] narrowed(double[] line, int reach) {
        double[] least = new double[line.length];
        for (int i = 0; i < line.length; i++) {
            least[i] = line[i];
            for (int j = Math.max(0, i - reach); j <= Math.min(line.length - 1, i + reach); j++) {
                least[i] = Math.min(least[i], line[j]);
            }
        }
        return least;
    }

    private static double[] softened(double[] line, int reach) {
        double[] soft = new double[line.length];
        for (int i = 0; i < line.length; i++) {
            for (int j = i - reach; j <= i + reach; j++) {
                soft[i] += line[Math.clamp(j, 0, line.length - 1)] / (2 * reach + 1);
            }
        }
        return soft;
    }

    /** The longest free stretch under each ridge that has one, the longest first. */
    List<Trough> troughs() {
        List<Trough> longest = new ArrayList<>();
        for (int ridge = 0; ridge < this.ridges(); ridge++) {
            Trough best = new Trough(ridge, 0, 0);
            double from = -ASIDE / 2;
            for (double x = from; x <= this.wide + ASIDE / 2; x += FINE) {
                double y = this.trough(ridge, x);
                if (y < 1 || y > this.tall - 1 || this.lanes.at(x, y) < CLEAR_OF_LANE) {
                    from = x + FINE;
                } else if (x - from > best.length()) {
                    best = new Trough(ridge, from, x);
                }
            }
            longest.add(best);
        }
        return longest.stream().filter(trough -> trough.length() > 0).sorted(Comparator.comparingDouble(Trough::length).reversed()).toList();
    }

    /** The small dunes a body goes under at either end of {@code trough}. */
    List<SmallDune> endsOf(Trough trough) {
        return List.of(this.endAt(trough.ridge(), trough.from(), 1), this.endAt(trough.ridge(), trough.to(), -1));
    }

    private SmallDune endAt(int ridge, double x, int away) {
        return new SmallDune(x, this.crawled(ridge, x), this.side, away, 2 * ridge + away);
    }

    /** Where a body that crawls in the trough under a ridge lies: it winds a little. */
    double crawled(int ridge, double x) {
        return this.trough(ridge, x) + 0.2 * Math.sin(x * 2.1 + ridge);
    }

    /** Where the trough under a ridge runs: an even line at the foot of its slip face. */
    private double trough(int ridge, double x) {
        return this.spine(ridge, x) + this.side * 0.34;
    }
}
