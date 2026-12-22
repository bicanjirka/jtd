package td.ui.tower;

import td.ui.paint.Easing;
import td.ui.paint.StillPictures;
import td.ui.render.EffectLook;
import td.ui.render.IceFrontDraw;
import td.util.ThreadConfined;

import java.awt.Graphics2D;
import java.awt.geom.Path2D;
import java.awt.geom.Rectangle2D;
import java.util.function.BiConsumer;

/**
 * A nova of ruby ice going out over the ground as one swell, which swallows what it passes: a body goes under in it and
 * comes out behind it in the ice it left. Its foot is the true reach. From there a dark face rises to a crest that breaks
 * forward in teeth of light, and its back runs down into long streaks trailing in toward the tower, ruby and here and
 * there the Shade's pale green, over a torn band of the Shade's dark on the ground. It leaves the tower flat, a star, all
 * teeth, which closes to a ring and swells up as it grows.
 * <p>
 * A streak keeps its bearing, more growing in between as the front grows long, so nothing crawls round. In cells round
 * the tower.
 */
@ThreadConfined(value = ThreadConfined.Owner.EVENT_DISPATCH_THREAD)
final class IceFrontArt {

    /** The bearings a streak or a tooth may stand at, and as many of them as show from the first. */
    private static final int PLACES = 1024;
    private static final int FIRST = 18;
    /** A streak or a tooth grows in over this share of the front's growth since it began to show. */
    private static final double GROWS_IN = 0.25;

    /** The swell: how high its crest stands over the ground, and how far behind the reach; it swells up between two radii. */
    private static final double CREST_HIGH = 0.62;
    private static final double CREST_BEHIND = 0.4;
    private static final double SWELLS_FROM = 0.6;
    private static final double SWELLS_BY = 2.8;
    /** The light along its foot, where it strikes, and the splashes that stand up its face from there. */
    private static final double FOOT = 0.06;
    private static final double SPLASH_APART = 0.27;
    private static final double SPLASH_HIGH = 0.85;
    private static final double SPLASH_HALF = 0.13;
    private static final double SPLASHES_SEEN = -0.6;

    private static final double TOOTH_APART = 0.3;
    private static final double TOOTH_LONG = 0.55;
    private static final double TOOTH_HALF = 0.19;
    /** A tooth is thrown up from the crest by this share of its length as well as forward. */
    private static final double TOOTH_UP = 0.35;
    /** While the front is a star its teeth are longer by this much, less and less until it is so far out. */
    private static final double STAR_LONG = 0.6;
    private static final double STAR_UNTIL = 2.4;
    private static final double STAR_SEEN = 0.85;

    private static final double STREAK_APART = 0.33;
    private static final double STREAK_LONG = 2.3;
    private static final double STREAK_HALF = 0.21;
    /** A streak's tip lies aside of its root by up to this share of its length. */
    private static final double STREAK_LEAN = 0.16;
    /** This share of the streaks burns in the Shade's light over the ruby. */
    private static final double SHADE_SHARE = 0.15;
    /** The tones from the longest streaks in. A Shade's streak has two. */
    private static final Tone DEEP = new Tone(EffectLook.RUBY_DARK, 1, 1, 0.95);
    private static final Tone STONE = new Tone(EffectLook.RUBY_STONE, 0.68, 0.72, 0.5);
    private static final Tone LIT = new Tone(EffectLook.RUBY_LIT, 0.36, 0.36, 0.05);
    private static final Tone PALE_DEEP = new Tone(EffectLook.SHADE_STONE, 1.2, 0.7, 0);
    private static final Tone PALE = new Tone(EffectLook.SHADE_RIM, 0.75, 0.5, 0);
    /** The light on the teeth lies within a tooth of the ruby this much larger. */
    private static final double TOOTH_EDGED = 1.4;

    private static final Tone DARK = new Tone(EffectLook.SHADE_DARK, 1.35, 1.9, 1.1);
    private static final double DARK_SEEN = 0.6;
    /** How much of the dark band shows, from its inner edge out. */
    private static final double DARK_SEEN_PAST = 0.4;
    /** The dark shows past this share of the streaks, the Shade's among them. */
    private static final double DARK_SHARE = 0.55;

    /** The light on the ground before the front: glows this large, this far apart along it. */
    private static final double GLOW_WIDE = 0.75;
    private static final double GLOW_APART = 0.6;
    private static final double GLOW_SEEN = 0.4;

    /** Nothing of the front lies farther than this past its reach: its light on the ground, or its teeth up the board. */
    private static final double REACHES_PAST = 1.5;

    /** The front is painted in sectors about this long, so that what is off the board costs nothing. */
    private static final double SECTOR = 3;
    private static final int LEAST_SECTORS = 8;
    private static final double ARC_STEP = 0.2;
    /** One sector laps over the next by this many cells where its tone is solid, so that no seam shows. */
    private static final double LAP = 0.03;

    private final BlastPen pen;
    private final double r;
    /** How much of what the front drags behind it is there. */
    private final double tail;
    private final Rectangle2D board;
    /** How far the front has swelled up, 0..1, and how far it still is a star. */
    private final double swell;
    private final double star;
    /** The circle the crest runs along, and how high over it. */
    private final double crest;
    private final double high;
    private final int sectors;

    /** A tone of the streaks: how long and wide they are in it, and how far down the back it lies solid. */
    private record Tone(EffectLook look, double tall, double wide, double band) {
    }

    private IceFrontArt(BlastPen pen, double r, double tail, Rectangle2D board) {
        this.pen = pen;
        this.r = r;
        this.tail = tail;
        this.board = board;
        this.swell = Easing.inOut(SWELLS_FROM, SWELLS_BY, r);
        this.star = 1 - Easing.inOut(r / STAR_UNTIL);
        this.high = CREST_HIGH * this.swell;
        this.crest = r - Math.min(r * 0.65, CREST_BEHIND + STAR_LONG * this.star);
        this.sectors = Math.max(LEAST_SECTORS, (int) Math.ceil(2 * Math.PI * r / SECTOR));
    }

    static void paint(Graphics2D g2, IceFrontDraw front) {
        if (front.radius() <= 0) {
            return;
        }
        double out = front.radius() + REACHES_PAST * front.unit();
        Rectangle2D all = new Rectangle2D.Double(front.centerX() - out, front.centerY() - out, out * 2, out * 2);
        Rectangle2D board = g2.getClip() == null ? all : all.createIntersection(g2.getClip().getBounds2D());
        if (!board.isEmpty()) {
            StillPictures.paint(g2, front, () -> board, g -> paint(g, front, board));
        }
    }

    private static void paint(Graphics2D g2, IceFrontDraw front, Rectangle2D board) {
        double unit = front.unit();
        Rectangle2D seen = new Rectangle2D.Double((board.getX() - front.centerX()) / unit, (board.getY() - front.centerY()) / unit,
                board.getWidth() / unit, board.getHeight() / unit);
        BlastPen.round(g2, front.centerX(), front.centerY(), unit, pen -> {
            IceFrontArt art = new IceFrontArt(pen, front.radius() / unit, front.tail(), seen);
            switch (front.layer()) {
                case GROUND -> art.ground();
                case WAVE -> art.wave();
            }
        });
    }

    /** What lies on the ground: the light before the front, and the dark it drags behind it. */
    private void ground() {
        this.glow();
        double inner = this.crest - DARK.band() * this.tail * this.swell;
        this.layer(DARK.look(), DARK_SEEN, (shape, sector) -> {
            // The back hides the rest of the band, and a see-through tone costs by its area.
            this.strip(shape, sector, Math.min(this.crest, inner + DARK_SEEN_PAST * this.swell), 0, inner, 0, 0);
            this.streaks(shape, sector, DARK, inner + 0.2 * this.swell, 0, DARK_SHARE);
        });
    }

    /**
     * The swell: its face, lit along its foot, its back in its tones, and the crest breaking over both. Each tone is one
     * fill of all that lies in it, since every fill of the front costs by its whole length.
     */
    private void wave() {
        double foot = this.crest + (this.r - this.crest) * this.swell;
        this.layer(EffectLook.RUBY_DARK, 1, (shape, sector) -> {
            this.strip(shape, sector, foot, 0, this.crest, this.high, LAP);
            this.back(shape, sector, DEEP);
        });
        this.layer(PALE_DEEP.look(), 1, (shape, sector) -> this.streaks(shape, sector, PALE_DEEP, this.crest, this.high, SHADE_SHARE));
        this.layer(EffectLook.RUBY_STONE, 1, (shape, sector) -> {
            this.strip(shape, sector, foot, 0, foot - FOOT * this.swell, 0, LAP);
            this.splashes(shape, sector, foot);
            this.teeth(shape, sector, TOOTH_EDGED);
            this.back(shape, sector, STONE);
        });
        this.layer(PALE.look(), 1, (shape, sector) -> this.streaks(shape, sector, PALE, this.crest, this.high, SHADE_SHARE));
        this.layer(EffectLook.RUBY_LIT, 1, (shape, sector) -> {
            this.back(shape, sector, LIT);
            this.teeth(shape, sector, 1);
        });
    }

    /** The swell's back in {@code tone}: solid down from the crest, then streaks. */
    private void back(Path2D.Double shape, int sector, Tone tone) {
        double solid = tone.band() * this.swell * this.tail;
        double left = 1 - tone.band();
        this.strip(shape, sector, this.crest, this.high, this.crest - solid, this.high * left, LAP);
        this.streaks(shape, sector, tone, this.crest - solid * 0.5, this.high * (1 + left) / 2, 1);
    }

    private void glow() {
        int glows = (int) Math.ceil(2 * Math.PI * this.r / GLOW_APART);
        for (int i = 0; i < glows; i++) {
            double[] at = BlastShapes.at(i * 2 * Math.PI / glows, this.r);
            if (this.board.intersects(at[0] - GLOW_WIDE, at[1] - GLOW_WIDE, GLOW_WIDE * 2, GLOW_WIDE * 2)) {
                this.pen.glow(at[0], at[1], GLOW_WIDE, EffectLook.RUBY_STONE, GLOW_SEEN * (1 - this.star));
            }
        }
        this.pen.glow(0, 0, this.r + GLOW_WIDE, EffectLook.RUBY_STONE, STAR_SEEN * this.star);
    }

    /** One tone over the whole front, a shape a sector, but for those off the board. */
    private void layer(EffectLook look, double seen, BiConsumer<Path2D.Double, Integer> drawing) {
        for (int sector = 0; sector < this.sectors; sector++) {
            if (this.shows(sector)) {
                Path2D.Double shape = new Path2D.Double(Path2D.WIND_NON_ZERO);
                drawing.accept(shape, sector);
                this.pen.fill(shape, look, seen);
            }
        }
    }

    /** Whether any of {@code sector} may lie on the board, from its teeth in to the longest streak's tip. */
    private boolean shows(int sector) {
        double deep = STREAK_LONG * DARK.tall() / 2;
        double[] at = BlastShapes.at((sector + 0.5) * 2 * Math.PI / this.sectors, Math.max(0, this.r - deep));
        double near = deep + SECTOR;
        return at[0] > this.board.getMinX() - near && at[0] < this.board.getMaxX() + near
                && at[1] > this.board.getMinY() - near && at[1] < this.board.getMaxY() + near;
    }

    /**
     * {@code sector}'s stretch, {@code lap} cells longer than it, of what spans two circles: one {@code from} cells out and
     * {@code fromHigh} over the ground, and one {@code to} out and {@code toHigh} over it.
     */
    private void strip(Path2D.Double shape, int sector, double from, double fromHigh, double to, double toHigh, double lap) {
        double across = 2 * Math.PI / this.sectors;
        int steps = Math.max(4, (int) Math.ceil(this.r * across / ARC_STEP));
        double beyond = lap / Math.max(lap, this.r);
        for (int k = 0; k < steps; k++) {
            double a = (sector + k / (double) steps) * across;
            double b = (sector + (k + 1) / (double) steps) * across + beyond;
            add(shape, raised(a, from, fromHigh), raised(b, from, fromHigh), raised(b, Math.max(0, to), toHigh),
                    raised(a, Math.max(0, to), toHigh));
        }
    }

    /** {@code share} of the streaks of {@code sector} in {@code tone}, from {@code root} out, {@code rootHigh} up, down to the ground. */
    private void streaks(Path2D.Double shape, int sector, Tone tone, double root, double rootHigh, double share) {
        double shown = this.shown(STREAK_APART);
        double room = this.room(STREAK_APART);
        for (int c = this.firstPlace(sector); c < this.firstPlace(sector + 1); c++) {
            double h = TowerLifeArt.hash(31, c);
            if (h >= shown || TowerLifeArt.hash(47, c) >= share) {
                continue;
            }
            double angle = angle(c);
            double grown = grown(h, shown);
            double breath = 0.85 + 0.15 * Math.sin(this.r * 4 + h * 40);
            double far = STREAK_LONG * (0.15 + 0.35 * TowerLifeArt.hash(37, c) + 0.5 * this.flare(angle)) * grown * breath
                    * tone.tall() * this.tail;
            double half = STREAK_HALF * (0.6 + 0.8 * TowerLifeArt.hash(41, c)) * grown * tone.wide() * room;
            double aside = (TowerLifeArt.hash(43, c) - 0.5) * 2 * STREAK_LEAN * far;
            double out = Math.max(0, root - far);
            // Down the back as steeply as the back lies: a short one ends on it, over the ground.
            double tipHigh = Math.max(0, rootHigh - far * CREST_HIGH);
            add(shape, up(BlastShapes.beside(angle, root, -half), rootHigh), up(BlastShapes.beside(angle, root, half), rootHigh),
                    up(BlastShapes.beside(angle, out, aside), tipHigh));
        }
    }

    /** The splashes up the swell's face from its foot, {@code foot} cells out, each a share of the way to its crest. */
    private void splashes(Path2D.Double shape, int sector, double foot) {
        double shown = this.shown(SPLASH_APART);
        for (int c = this.firstPlace(sector); c < this.firstPlace(sector + 1); c++) {
            double h = TowerLifeArt.hash(71, c);
            // Where the back hides the face there is nothing to see of them.
            if (h >= shown || Math.sin(angle(c)) < SPLASHES_SEEN) {
                continue;
            }
            double angle = angle(c);
            double grown = grown(h, shown) * this.swell;
            double up = SPLASH_HIGH * grown * (0.25 + 0.75 * TowerLifeArt.hash(73, c)) * (0.8 + 0.2 * Math.sin(this.r * 5 + h * 50));
            double half = SPLASH_HALF * (0.6 + 0.8 * TowerLifeArt.hash(79, c)) * grown;
            double aside = (TowerLifeArt.hash(83, c) - 0.5) * 0.2;
            add(shape, BlastShapes.beside(angle, foot, -half), BlastShapes.beside(angle, foot, half),
                    up(BlastShapes.beside(angle, foot + (this.crest - foot) * up, aside), this.high * up));
        }
    }

    /** The teeth the crest breaks into, thrown forward and up, {@code large} times their size. */
    private void teeth(Path2D.Double shape, int sector, double large) {
        double shown = this.shown(TOOTH_APART);
        double room = this.room(TOOTH_APART);
        double longest = TOOTH_LONG * this.swell + (this.r - this.crest) * (1 - this.swell);
        for (int c = this.firstPlace(sector); c < this.firstPlace(sector + 1); c++) {
            double h = TowerLifeArt.hash(53, c);
            if (h >= shown) {
                continue;
            }
            double angle = angle(c);
            double grown = grown(h, shown);
            double far = longest * grown * (0.25 + 0.4 * TowerLifeArt.hash(59, c) + 0.35 * this.flare(angle)) * Math.sqrt(large);
            double half = TOOTH_HALF * (0.6 + 0.6 * TowerLifeArt.hash(61, c)) * grown * large * room;
            double aside = (TowerLifeArt.hash(67, c) - 0.5) * 0.2;
            double back = 0.12 * this.swell * large;
            add(shape, up(BlastShapes.beside(angle, this.crest - back, 0), this.high), up(BlastShapes.beside(angle, this.crest, half), this.high),
                    up(BlastShapes.beside(angle, this.crest + far, aside), this.high + far * TOOTH_UP * this.swell),
                    up(BlastShapes.beside(angle, this.crest, -half), this.high));
        }
    }

    /** How long the streaks and teeth are at {@code angle}, 0..1: a few slow waves round the front that never line up. */
    private double flare(double angle) {
        double waves = 0.5 + 0.2 * Math.sin(angle * 5 + 1.3) + 0.17 * Math.sin(angle * 11 + 4.1 + this.r * 0.35)
                + 0.13 * Math.sin(angle * 23 + 2.2 - this.r * 0.5);
        return Math.clamp(waves, 0, 1);
    }

    private static double angle(int place) {
        return (place + 0.5) * 2 * Math.PI / PLACES;
    }

    private int firstPlace(int sector) {
        return (int) ((long) sector * PLACES / this.sectors);
    }

    /** What share of the places shows at this radius for one every {@code apart} cells of the front. */
    private double shown(double apart) {
        return Math.min(1, Math.max(FIRST, 2 * Math.PI * this.r / apart) / PLACES);
    }

    /** How wide each of the first few may be, 1 at most: while the front is short they would crowd into a disc. */
    private double room(double apart) {
        return Math.min(1, 2 * Math.PI * this.crest / (FIRST * apart) + 0.12);
    }

    private static double grown(double h, double shown) {
        return Math.min(1, (shown - h) / (shown * GROWS_IN));
    }

    /** Where what stands {@code high} over the ground {@code out} cells from the tower at {@code angle} is seen. */
    private static double[] raised(double angle, double out, double high) {
        return up(BlastShapes.at(angle, out), high);
    }

    private static double[] up(double[] at, double high) {
        return new double[] {at[0], at[1] - high};
    }

    /** Adds the piece with these corners, turned the same way round as every other: two turned apart would cut each other out. */
    private static void add(Path2D.Double shape, double[]... corners) {
        double area = 0;
        for (int i = 0; i < corners.length; i++) {
            double[] a = corners[i];
            double[] b = corners[(i + 1) % corners.length];
            area += a[0] * b[1] - b[0] * a[1];
        }
        for (int i = 0; i < corners.length; i++) {
            double[] at = corners[area < 0 ? corners.length - 1 - i : i];
            if (i == 0) {
                shape.moveTo(at[0], at[1]);
            } else {
                shape.lineTo(at[0], at[1]);
            }
        }
        shape.closePath();
    }
}
