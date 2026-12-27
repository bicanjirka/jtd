package td.ui.place;

import td.path.Vec2;
import td.ui.paint.BoltShapes;
import td.ui.paint.ColorAlpha;
import td.ui.paint.Easing;
import td.ui.paint.FlatShapes;
import td.ui.paint.Glows;
import td.ui.paint.Noise;
import td.ui.render.BoardDark;
import td.ui.render.PlaceDraw;

import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.geom.Line2D;
import java.util.List;
import java.util.OptionalInt;

/** A ridge in a storm: rain that thickens round by round, and lightning that strikes where it left its marks before. */
final class StormPlace implements Place {

    private static final Color RAIN = new Color(0xB4C6F5);
    private static final Color CLOUD = new Color(0x5F73EB);
    private static final Color AIR = new Color(0x9FB4FF);
    private static final Color BOLT = new Color(0xFFE27A);
    private static final Color BOLT_CORE = new Color(0xFFFBE6);
    /** How many drops fall on a board of so many cells, as the storm begins and once it has gathered. */
    private static final double DROPS_AT_FIRST = 36;
    private static final double DROPS_MORE = 130;
    private static final double DROPS_ON_CELLS = 176;
    /** In seconds: how long a drop's splash lasts. */
    private static final double SPLASH = 0.12;
    private static final Sheet FAR = new Sheet(0.62, 0.5, 0.24, new BasicStroke(0.026f));
    private static final Sheet NEAR = new Sheet(0.46, 0.85, 0.4, new BasicStroke(0.042f));
    /** What is thinner or fainter than this is not worth drawing. */
    private static final double FAINTEST = 0.01;
    private static final double BOLT_SECONDS = 0.55;
    private static final double EMBER_SECONDS = 1.8;
    /** In cells: how far apart a bolt's joints are, one over the other. */
    private static final double JOINT = 0.7;
    private static final int RAYS = 7;

    private final RockRelief relief;
    private final double wide;
    private final double tall;
    private final List<Vec2> stars;

    /** One of the two depths the rain falls in: how long a drop falls, how long its streak is and how it shows. */
    private record Sheet(double seconds, double streak, double alpha, BasicStroke stroke) {
    }

    StormPlace(Site site) {
        this.relief = new RockRelief(site);
        this.wide = site.wide();
        this.tall = site.tall();
        this.stars = site.marks();
    }

    @Override
    public void paintRelief(Graphics2D g) {
        this.relief.paint(g);
    }

    @Override
    public void paintLife(Graphics2D g, PlaceDraw place, BoardDark dark) {
        // The storm's own bosses still it for good as they open the ground.
        if (dark.mood().asked().groundOpened()) {
            return;
        }
        int stretch = StormTimes.stretch(place.seconds());
        double since = StormTimes.since(stretch, place.seconds());
        boolean strikes = StormTimes.strikes(stretch, place.stage().grown());
        double flash = strikes ? StormTimes.flash(since) * place.loudness() : 0;
        if (strikes && since >= 0) {
            this.strike(g, place, stretch, since);
        }
        this.rain(g, place, FAR, 0, flash);
        this.rain(g, place, NEAR, 1, flash);
    }

    private void strike(Graphics2D g, PlaceDraw place, int stretch, double since) {
        double flash = StormTimes.flash(since) * place.loudness();
        OptionalInt struck = StormTimes.starStruck(stretch, place.stage());
        if (struck.isEmpty()) {
            Glows.paint(g, this.wide * StormTimes.acrossSky(stretch), -0.6, 5, CLOUD, flash * 0.5);
        } else {
            Vec2 star = this.stars.get(struck.getAsInt());
            Glows.paint(g, star.x(), star.y(), 4.2, AIR, flash * 0.5);
            embers(g, star, since, place.loudness(), stretch);
            bolt(g, star, since, place.loudness(), stretch);
        }
        double roll = StormTimes.roll(since) * place.loudness();
        Glows.paint(g, this.wide * (0.2 + 0.6 * Noise.of(stretch, 502)), -0.4, 5.5, CLOUD, roll * (0.22 + 0.2 * place.stage().grown()));
    }

    /** The mark it burnt there before glows along its rays. */
    private static void embers(Graphics2D g, Vec2 at, double since, double life, int seed) {
        double ember = Math.pow(1 - Easing.clamp01(since / EMBER_SECONDS), 1.6) * life;
        if (ember < FAINTEST) {
            return;
        }
        g.setColor(ColorAlpha.faded(BOLT, 0.75 * ember));
        for (int i = 0; i < RAYS; i++) {
            double angle = i * 2 * Math.PI / RAYS + (Noise.of(seed, i + 520) - 0.5) * 0.6;
            double reach = (0.35 + 0.5 * Noise.of(seed, i + 530)) * (0.5 + 0.5 * Easing.out(since / 0.12));
            g.fill(FlatShapes.sliver(at.x(), at.y(), at.x() + Math.cos(angle) * reach, at.y() + Math.sin(angle) * reach, 0.07 * ember + 0.02));
        }
    }

    private static void bolt(Graphics2D g, Vec2 at, double since, double life, int seed) {
        double thin = (1 - Easing.inOut(since / BOLT_SECONDS)) * life * life;
        if (thin < FAINTEST) {
            return;
        }
        // From over the edge of the board, however far down it strikes.
        int last = (int) Math.ceil(at.y() / JOINT) + 1;
        double[][] joints = new double[last + 1][];
        for (int i = 0; i <= last; i++) {
            double up = (last - i) * JOINT;
            double aside = i == last ? 0 : (Noise.of(seed * 17, i) - 0.5) * 0.9;
            joints[i] = new double[] {at.x() + up * 0.2 + aside, at.y() - up};
        }
        g.setColor(ColorAlpha.faded(AIR, 0.4 * thin));
        g.fill(BoltShapes.band(joints, down -> (0.2 - 0.09 * down) * thin));
        g.setColor(BOLT);
        g.fill(BoltShapes.band(joints, down -> (0.09 - 0.045 * down) * thin));
        g.setColor(BOLT_CORE);
        g.fill(BoltShapes.band(joints, down -> (0.042 - 0.02 * down) * thin));
    }

    /** The drops of {@code sheet}: every other one of the storm's from {@code first} on, lit by a {@code flash}. */
    private void rain(Graphics2D g, PlaceDraw place, Sheet sheet, int first, double flash) {
        double grown = place.stage().grown();
        double seconds = place.seconds();
        int drops = (int) ((DROPS_AT_FIRST + DROPS_MORE * grown) * this.wide * this.tall / DROPS_ON_CELLS);
        double lean = 0.2 + 0.16 * grown + 0.06 * Math.sin(seconds * 0.35);
        double lasts = sheet.seconds() + SPLASH;
        g.setStroke(sheet.stroke());
        for (int i = first; i < drops; i += 2) {
            // The life of the storm is how many of its drops fall: the last of them comes in and goes by its streak.
            double share = Math.min(1, place.life() * drops - i);
            if (share <= 0) {
                return;
            }
            double turn = seconds / lasts * (0.9 + 0.2 * Noise.of(i, 510)) + Noise.of(i, 511);
            int fall = (int) Math.floor(turn);
            double at = (turn - fall) * lasts / sheet.seconds();
            double x = Noise.of(i * 7 + fall * 131, 512) * (this.wide + 1) - 0.5;
            double y = Noise.of(i * 7 + fall * 131, 513) * (this.tall + 0.5);
            if (at < 1) {
                double up = (1 - at) * 4.4;
                double top = up + sheet.streak() * share * Math.min(1, at * 6);
                g.setColor(ColorAlpha.faded(RAIN, sheet.alpha() + flash * 0.25));
                g.draw(new Line2D.Double(x + up * lean, y - up, x + top * lean, y - top));
            } else if (sheet.equals(NEAR)) {
                // What falls far off is too small to be seen landing.
                splash(g, x, y, (at - 1) * sheet.seconds() / SPLASH);
            }
        }
    }

    private static void splash(Graphics2D g, double x, double y, double way) {
        double out = 0.05 + 0.11 * way;
        double lift = 0.13 * Math.sin(Math.PI * Math.min(1, way + 0.2));
        g.setColor(ColorAlpha.faded(RAIN, 0.45 * (1 - way)));
        g.draw(new Line2D.Double(x - out * 0.5, y - lift * 0.4, x - out, y - lift));
        g.draw(new Line2D.Double(x + out * 0.5, y - lift * 0.4, x + out, y - lift));
    }
}
