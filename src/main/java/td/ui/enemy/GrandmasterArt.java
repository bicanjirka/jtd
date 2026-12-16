package td.ui.enemy;

import td.board.BoardGeometry;
import td.ui.being.BeingPainter;
import td.ui.paint.BossLooks;
import td.ui.paint.Easing;
import td.ui.paint.Noise;
import td.ui.paint.RoleColors;
import td.ui.paint.SceneLight;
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

    static final Color IVORY = new Color(0xF6ECF4);
    static final Color PLUM = new Color(0x4A1A50);
    private static final Color NIGHT = BossLooks.of(EnemyLook.GRANDMASTER).dark();
    /** Steps that spread whatever share of the squares evenly over them. */
    private static final double SPREAD_ACROSS = 0.7549;
    private static final double SPREAD_DOWN = 0.5698;
    /** How wide the squares of its clock lie, in squares. */
    private static final double CLOCK_WIDE = 1.8;

    private GrandmasterArt() {
    }

    static void paintOf(Graphics2D g2, GrandmasterBossDraw draw, int scale, SceneLight light) {
        switch (draw) {
            case GrandmasterBoardDraw board -> paintBoard(g2, board);
            case GrandmasterFieldDraw field -> paintField(g2, field);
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

    /** Whether the square {@code i, j} has taken the colour of what hurt the order. */
    private static boolean isTaken(Ledger ledger, int i, int j) {
        return Noise.of(i * 31 + j * 57) < ledger.filled();
    }

    private static Color taken(Ledger ledger, int i, int j) {
        return tincture(EnemyEffects.frac(i * SPREAD_ACROSS + j * SPREAD_DOWN) < ledger.physical());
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
                if (grown <= 0) {
                    continue;
                }
                boolean isPale = (i + j) % 2 == 0;
                double alpha = isPale ? Math.max(draw.shown() * size, 0.6 * front) : 0.5 * grown;
                double half = cell * grown / 2;
                square.setRect(cx - half, cy - half, half * 2, half * 2);
                g2.setColor(EnemyEffects.faded(isPale ? IVORY : NIGHT, alpha));
                g2.fill(square);
            }
        }
    }

    private static void paintField(Graphics2D g2, GrandmasterFieldDraw draw) {
        double side = draw.board().scale() / 2.0;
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
                    double size = Easing.clamp01((foot.reach() - Math.hypot(cx - foot.x(), cy - foot.y())) / (1.8 * side));
                    if (size <= 0 || !nearest(draw, f, cx, cy)) {
                        continue;
                    }
                    boolean isPale = Math.floorMod(i + j, 2) == 0;
                    double half = side * (0.25 + 0.75 * size) / 2;
                    square.setRect(cx - half, cy - half, half * 2, half * 2);
                    boolean isTaken = isTaken(draw.ledger(), i, j);
                    Color tone = isPale ? IVORY : NIGHT;
                    double shows = isPale ? 0.62 + 0.35 * foot.flare() : 0.72;
                    if (isTaken) {
                        tone = isPale ? taken(draw.ledger(), i, j) : BeingPainter.mix(NIGHT, taken(draw.ledger(), i, j), 0.4);
                        shows = isPale ? 0.95 : 0.85;
                        size = Math.sqrt(size);
                    }
                    g2.setColor(EnemyEffects.faded(tone, shows * size * draw.alpha()));
                    g2.fill(square);
                }
            }
        }
        if (draw.clock() > 0f) {
            paintClock(g2, draw, side);
        }
    }

    /** The squares in a ring round the first foot, lit one after another from its north round. */
    private static void paintClock(Graphics2D g2, GrandmasterFieldDraw draw, double side) {
        GrandmasterFieldDraw.Foot foot = draw.feet().getFirst();
        double ring = foot.reach();
        int reach = (int) Math.ceil(ring / side + CLOCK_WIDE);
        int ci = (int) Math.floor(foot.x() / side);
        int cj = (int) Math.floor(foot.y() / side);
        Color light = light(false);
        Rectangle2D.Double square = new Rectangle2D.Double();
        for (int j = cj - reach; j <= cj + reach; j++) {
            for (int i = ci - reach; i <= ci + reach; i++) {
                double dx = (i + 0.5) * side - foot.x();
                double dy = (j + 0.5) * side - foot.y();
                double in = Easing.clamp01(CLOCK_WIDE - Math.abs(Math.hypot(dx, dy) - ring) / side * 2);
                double round = EnemyEffects.frac(Math.atan2(dx, -dy) / EnemyEffects.TAU);
                double lit = in * Easing.clamp01((draw.clock() - round) * 10);
                if (lit > 0) {
                    double half = side * (0.4 + 0.6 * lit) / 2;
                    square.setRect((i + 0.5) * side - half, (j + 0.5) * side - half, half * 2, half * 2);
                    g2.setColor(EnemyEffects.faded(light, (Math.floorMod(i + j, 2) == 0 ? 0.85 : 0.5) * lit * draw.alpha()));
                    g2.fill(square);
                }
            }
        }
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
