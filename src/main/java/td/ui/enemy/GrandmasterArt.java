package td.ui.enemy;

import td.board.BoardGeometry;
import td.ui.being.BeingPainter;
import td.ui.paint.BossLooks;
import td.ui.paint.Easing;
import td.ui.paint.Noise;
import td.ui.paint.RoleColors;
import td.ui.render.EnemyLook;
import td.ui.render.GrandmasterBoardDraw;
import td.ui.render.GrandmasterBossDraw;
import td.ui.render.GrandmasterFieldDraw;
import td.ui.render.GrandmasterPieceDraw;
import td.ui.render.GrandmasterPlatesDraw;
import td.ui.render.GrandmasterShieldDraw;
import td.ui.render.Ledger;
import td.ui.render.Palette;
import td.util.ThreadConfined;

import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.geom.Rectangle2D;

/** Paints the squares the Grandmaster plays on: the board's and the field's round its feet. */
@ThreadConfined(value = ThreadConfined.Owner.EVENT_DISPATCH_THREAD)
final class GrandmasterArt {

    private static final Color NIGHT = BossLooks.of(EnemyLook.GRANDMASTER).dark();
    /** Steps from square to square, of how many, in the order they take a colour: any few side by side hold early and late ones. */
    private static final int TAKES_ACROSS = 7;
    private static final int TAKES_DOWN = 16;
    private static final int TAKES_STEPS = 20;
    /** Over how much of the ledger one square turns, so that several are always on their way and every hit is seen. */
    private static final double TURNS_OVER = 0.2;
    /** The two tones of the squares round it, so see-through that the lane and the reach of a tower under them are read. */
    private static final Tone PALE = new Tone(new Color(0xE8CFF0), 0.4);
    private static final Tone DARK = new Tone(BeingPainter.mix(NIGHT, GrandmasterBeing.PLUM, 0.6), 0.5);
    /** The darker one lifted off the floor, where the finer ones of its last phase do not set it off. */
    private static final Tone DARK_LIFTED = new Tone(BeingPainter.mix(NIGHT, GrandmasterBeing.PLUM, 0.85), 0.62);
    private static final Tone SPENT = new Tone(NIGHT, 0.6);
    /** Those that took the colour of what hurt the order. */
    private static final double TAKEN_PALE = 0.7;
    private static final double TAKEN_DARK = 0.6;
    /** How much more a hit makes the pale ones show, and its later phases those under its feet. */
    private static final double FLARES = 0.3;
    private static final double BRIGHT = 0.42;
    /** In squares: over how many its field fades out, and how far past it the finer ones of its last phase lie. */
    private static final double RIM = 0.25;
    private static final double FINER = 1.4;
    private static final double FINER_SHOWS = 0.34;
    /** The ring of its clock: its two tones, the darker beside the robe's, and how much of them shows. */
    private static final Color CLOCK_PALE = BeingPainter.mix(light(false), GrandmasterBeing.PLUM, 0.12);
    private static final Color CLOCK_DARK = BeingPainter.mix(light(false), GrandmasterBeing.PLUM, 0.5);
    private static final double CLOCK_SHOWS = 0.72;

    /** How dark, and how many squares out, those round its shield lie. */
    private static final double SPENT_DARK = 0.75;
    private static final double SPENT_WIDE = 1.9;
    private static final double FRONT_WHOLE = 40;

    /** A colour and how much of it shows over the ground. */
    private record Tone(Color color, double shows) {

        Tone towards(Tone to, double share) {
            return share <= 0 ? this : new Tone(BeingPainter.mix(this.color, to.color, share), this.shows + (to.shows - this.shows) * share);
        }
    }

    private GrandmasterArt() {
    }

    static void paintOf(Graphics2D g2, GrandmasterBossDraw draw, int scale) {
        switch (draw) {
            case GrandmasterBoardDraw board -> paintBoard(g2, board);
            case GrandmasterFieldDraw field -> paintField(g2, field, scale);
            case GrandmasterPlatesDraw plates -> GrandmasterPieceArt.paint(g2, plates);
            case GrandmasterPieceDraw piece -> GrandmasterPieceArt.paint(g2, piece);
            case GrandmasterShieldDraw shield -> GrandmasterShield.paintPieces(g2, shield);
        }
    }

    static Color light(boolean last) {
        return BossArt.lightOf(EnemyLook.GRANDMASTER, last);
    }

    static Color tincture(boolean physical) {
        return RoleColors.colorFor(physical ? Palette.DAMAGE_PHYSICAL : Palette.DAMAGE_MAGIC);
    }

    /** How far physical damage has turned the square {@code i, j} to its colour at {@code ledger}, 0 to 1. */
    static double physicalOn(Ledger ledger, int i, int j) {
        return turned(ledger.filled() * ledger.physical(), late(i, j));
    }

    /** As {@link #physicalOn}, for magic damage: it takes the squares from the other end of their order, so none passes between the two. */
    static double magicOn(Ledger ledger, int i, int j) {
        return turned(ledger.filled() * (1 - ledger.physical()), 1 - late(i, j));
    }

    /** Where the square {@code i, j} comes in the order they take a colour, 0 to 1. */
    private static double late(int i, int j) {
        return (Math.floorMod(i * TAKES_ACROSS + j * TAKES_DOWN, TAKES_STEPS) + 0.5) / TAKES_STEPS;
    }

    /** How far a square {@code late} in their order has turned once {@code filled} of all have, 0 to 1. */
    private static double turned(double filled, double late) {
        return Easing.clamp01((takingUpTo(filled) - late) / TURNS_OVER);
    }

    /** Up to where in their spread squares are turning, so that those turned and turning come to {@code filled} of all. */
    private static double takingUpTo(double filled) {
        double half = TURNS_OVER / 2;
        if (filled < half) {
            return Math.sqrt(filled * TURNS_OVER * 2);
        }
        return filled > 1 - half ? 1 + TURNS_OVER - Math.sqrt((1 - filled) * TURNS_OVER * 2) : filled + half;
    }

    private static void paintBoard(Graphics2D g2, GrandmasterBoardDraw draw) {
        BoardGeometry board = draw.board();
        int cell = board.scale();
        double far = Math.hypot(board.pixelWidth(), board.pixelHeight());
        Rectangle2D.Double square = new Rectangle2D.Double();
        for (int j = 0; j < board.heightCells(); j++) {
            for (int i = 0; i < board.widthCells(); i++) {
                double cx = (i + 0.5) * cell;
                double cy = (j + 0.5) * cell;
                double out = Math.hypot(cx - draw.x(), cy - draw.y());
                double size = Easing.clamp01((draw.reach() - out) / (2.0 * cell));
                if (draw.gone() > 0) {
                    double turn = 0.6 * (1 - out / far) + 0.4 * Noise.of(i * 13 + j * 37);
                    size *= Easing.clamp01((turn * 1.1 + 0.08 - draw.gone()) * 14);
                }
                double front = 0;
                for (GrandmasterBoardDraw.Front each : draw.fronts()) {
                    double off = Math.abs(Math.hypot(cx - each.x(), cy - each.y()) - each.radius()) / (1.3 * cell);
                    front = Math.max(front, (1 - off) * each.strength());
                }
                double grown = Math.max(size, Math.min(1, front * 1.6));
                // A front lights whole squares, so that those it passes keep the size of the rest.
                double whole = Math.max(size, Math.min(1, front * FRONT_WHOLE));
                if (grown <= 0) {
                    continue;
                }
                boolean isPale = isPale(i, j);
                double alpha = isPale ? Math.max(draw.shown() * size, 0.6 * front) : 0.5 * grown;
                double half = cell * whole / 2;
                square.setRect(cx - half, cy - half, half * 2, half * 2);
                g2.setColor(EnemyEffects.faded(isPale ? GrandmasterBeing.IVORY : NIGHT, alpha));
                g2.fill(square);
            }
        }
    }

    /** Whole squares of the board's own, each once; round them the finer ones of its last phase, and the ring of its clock over all. */
    private static void paintField(Graphics2D g2, GrandmasterFieldDraw draw, int side) {
        Rectangle2D.Double square = new Rectangle2D.Double();
        for (int f = 0; f < draw.feet().size(); f++) {
            GrandmasterFieldDraw.Foot foot = draw.feet().get(f);
            int reach = (int) Math.ceil(foot.reach() / side);
            int ci = (int) Math.floor(foot.x() / side);
            int cj = (int) Math.floor(foot.y() / side);
            for (int j = cj - reach; j <= cj + reach; j++) {
                for (int i = ci - reach; i <= ci + reach; i++) {
                    double cx = (i + 0.5) * side;
                    double cy = (j + 0.5) * side;
                    double out = Math.hypot(cx - foot.x(), cy - foot.y());
                    double shows = within(foot, out, side);
                    if (shows > 0 && nearest(draw, f, cx, cy)) {
                        Tone tone = tone(draw, foot, i, j, 1 - out / foot.reach(), side);
                        square.setRect(i * side, j * side, side, side);
                        g2.setColor(EnemyEffects.faded(tone.color(), shows * tone.shows() * draw.alpha()));
                        g2.fill(square);
                    }
                }
            }
        }
        if (draw.finer() > 0f) {
            paintFiner(g2, draw, side);
        }
        if (draw.clock() > 0f) {
            paintClock(g2, draw, side / 2.0);
        }
    }

    /** How much a square of {@code side} shows whose middle is {@code out} from {@code foot}, 0 to 1. */
    private static double within(GrandmasterFieldDraw.Foot foot, double out, double side) {
        return Easing.clamp01((foot.reach() - out) / (RIM * side));
    }

    /** The square {@code i, j}, {@code lit} by how near the foot it lies: one of two tones, or what hurt the order. */
    private static Tone tone(GrandmasterFieldDraw draw, GrandmasterFieldDraw.Foot foot, int i, int j, double lit, int scale) {
        boolean isPale = isPale(i, j);
        Tone bare = !isPale ? DARK_LIFTED.towards(DARK, draw.finer())
                : new Tone(BeingPainter.mix(PALE.color(), GrandmasterBeing.IVORY, lit), PALE.shows() + lit * (FLARES * foot.flare() + BRIGHT * draw.bright()));
        // What ran up into a shield left the ground round its foot dark, so that the shield stands out from it.
        Tone tone = bare.towards(SPENT, draw.spent() * SPENT_DARK * Easing.clamp01((SPENT_WIDE - (1 - lit) * foot.reach() / scale) * 2));
        double physical = physicalOn(draw.ledger(), i, j);
        double magic = magicOn(draw.ledger(), i, j);
        double share = Math.min(1, physical + magic);
        if (share <= 0) {
            return tone;
        }
        Color taken = tincture(physical > magic);
        // It leaves the outermost squares first, one ring after another, so that few are between two colours at once.
        return tone.towards(isPale ? new Tone(taken, TAKEN_PALE) : new Tone(BeingPainter.mix(NIGHT, taken, 0.62), TAKEN_DARK),
                share * (1 - Easing.clamp01(draw.spent() * 3.5 - 2.5 * lit)));
    }

    /** Pale squares half as large round the first foot's, on the same grid, fewer to be seen the farther out. */
    private static void paintFiner(Graphics2D g2, GrandmasterFieldDraw draw, int side) {
        GrandmasterFieldDraw.Foot foot = draw.feet().getFirst();
        double small = side / 2.0;
        int reach = (int) Math.ceil((foot.reach() / side + FINER) * 2);
        int ci = (int) Math.floor(foot.x() / small);
        int cj = (int) Math.floor(foot.y() / small);
        Rectangle2D.Double square = new Rectangle2D.Double();
        for (int j = cj - reach; j <= cj + reach; j++) {
            for (int i = ci - reach; i <= ci + reach; i++) {
                double whole = Math.hypot((Math.floorDiv(i, 2) + 0.5) * side - foot.x(), (Math.floorDiv(j, 2) + 0.5) * side - foot.y());
                double past = (Math.hypot((i + 0.5) * small - foot.x(), (j + 0.5) * small - foot.y()) - foot.reach()) / side;
                double shows = isPale(i, j) ? Easing.clamp01((FINER - past) / FINER) * (1 - within(foot, whole, side)) : 0;
                if (shows > 0) {
                    square.setRect(i * small, j * small, small, small);
                    g2.setColor(EnemyEffects.faded(PALE.color(), Math.min(1, shows) * FINER_SHOWS * draw.finer() * draw.alpha()));
                    g2.fill(square);
                }
            }
        }
    }

    /**
     * The closed ring of squares of {@code small} at the edge of the first foot's, one wide, lit one after another from its
     * north round: every one within the edge that touches one outside it.
     */
    private static void paintClock(Graphics2D g2, GrandmasterFieldDraw draw, double small) {
        GrandmasterFieldDraw.Foot foot = draw.feet().getFirst();
        int reach = (int) Math.ceil(foot.reach() / small);
        int ci = (int) Math.floor(foot.x() / small);
        int cj = (int) Math.floor(foot.y() / small);
        Rectangle2D.Double square = new Rectangle2D.Double();
        for (int j = cj - reach; j <= cj + reach; j++) {
            for (int i = ci - reach; i <= ci + reach; i++) {
                double dx = (i + 0.5) * small - foot.x();
                double dy = (j + 0.5) * small - foot.y();
                // The one touching it that lies farthest out is a step further from the foot both ways.
                double shows = within(foot, Math.hypot(dx, dy), small)
                        * (1 - within(foot, Math.hypot(Math.abs(dx) + small, Math.abs(dy) + small), small));
                double lit = shows * Easing.clamp01((draw.clock() - EnemyEffects.frac(Math.atan2(dx, -dy) / EnemyEffects.TAU)) * 20);
                if (lit > 0) {
                    square.setRect(i * small, j * small, small, small);
                    g2.setColor(EnemyEffects.faded(isPale(i, j) ? CLOCK_PALE : CLOCK_DARK, CLOCK_SHOWS * lit * draw.alpha()));
                    g2.fill(square);
                }
            }
        }
    }

    private static boolean isPale(int i, int j) {
        return Math.floorMod(i + j, 2) == 0;
    }

    /** Whether no foot but the {@code f}th reaches further past a square, so each square is painted once. */
    private static boolean nearest(GrandmasterFieldDraw draw, int f, double x, double y) {
        double mine = past(draw.feet().get(f), x, y);
        for (int other = 0; other < draw.feet().size(); other++) {
            double past = past(draw.feet().get(other), x, y);
            if (past > mine || past == mine && other < f) {
                return false;
            }
        }
        return true;
    }

    private static double past(GrandmasterFieldDraw.Foot foot, double x, double y) {
        return foot.reach() - Math.hypot(x - foot.x(), y - foot.y());
    }
}
