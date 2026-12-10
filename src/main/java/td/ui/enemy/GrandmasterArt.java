package td.ui.enemy;

import td.board.BoardGeometry;
import td.ui.paint.Easing;
import td.ui.paint.RoleColors;
import td.ui.render.EnemyLook;
import td.ui.render.GrandmasterBannerDraw;
import td.ui.render.GrandmasterBoardDraw;
import td.ui.render.GrandmasterBossDraw;
import td.ui.render.GrandmasterFieldDraw;
import td.ui.render.GrandmasterPieceDraw;
import td.ui.render.GrandmasterPlatesDraw;
import td.ui.render.Ledger;
import td.ui.render.Palette;
import td.util.ThreadConfined;

import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.geom.Rectangle2D;

/** Paints the squares the Grandmaster plays on: the board's, the field's round its feet and its banner's. */
@ThreadConfined(value = ThreadConfined.Owner.EVENT_DISPATCH_THREAD)
final class GrandmasterArt {

    static final Color IVORY = new Color(0xF6ECF4);
    static final Color PLUM = new Color(0x4A1A50);
    private static final Color NIGHT = new Color(0x0C0410);
    private static final Color POLE = new Color(0xC9B2CC);
    private static final int COLUMNS = 6;
    private static final int ROWS = 3;
    /** How much of its pole a banner's cloth hangs from. */
    private static final double CLOTH = 0.4;

    private GrandmasterArt() {
    }

    static void paintOf(Graphics2D g2, GrandmasterBossDraw draw) {
        switch (draw) {
            case GrandmasterBoardDraw board -> paintBoard(g2, board);
            case GrandmasterFieldDraw field -> paintField(g2, field);
            case GrandmasterBannerDraw banner -> paintBanner(g2, banner);
            case GrandmasterPlatesDraw plates -> GrandmasterPieceArt.paint(g2, plates);
            case GrandmasterPieceDraw piece -> GrandmasterPieceArt.paint(g2, piece);
        }
    }

    static Color light(boolean last) {
        return BossArt.lightOf(EnemyLook.GRANDMASTER, last);
    }

    static Color tincture(boolean physical) {
        return RoleColors.colorFor(physical ? Palette.DAMAGE_PHYSICAL : Palette.DAMAGE_MAGIC);
    }

    /** The colour of the pale square {@code i, j}, {@code bare} before anything has hurt the order. */
    private static Color pale(Ledger ledger, int i, int j, Color bare) {
        int square = i * 31 + j * 57;
        return BossShapes.noise(square) >= ledger.filled() ? bare : tincture(BossShapes.noise(square + 7) < ledger.physical());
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
                    double turn = 0.6 * (1 - out / far) + 0.4 * BossShapes.noise(i * 13 + j * 37);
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
                    g2.setColor(EnemyEffects.faded(isPale ? pale(draw.ledger(), i, j, IVORY) : NIGHT,
                            (isPale ? 0.62 + 0.35 * foot.flare() : 0.72) * size * draw.alpha()));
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

    private static void paintBanner(Graphics2D g2, GrandmasterBannerDraw banner) {
        double tall = banner.tall();
        double w = tall * 0.02;
        double top = banner.y() - tall;
        g2.setColor(EnemyEffects.faded(POLE, banner.alpha()));
        g2.fill(new Rectangle2D.Double(banner.x() - w, top, w * 2, tall));
        g2.setColor(EnemyEffects.faded(light(true), banner.alpha()));
        double d = tall * 0.055;
        g2.fill(BossShapes.polygon(new double[] {banner.x(), top - d * 2.2}, new double[] {banner.x() + d, top - d * 0.6},
                new double[] {banner.x(), top + d}, new double[] {banner.x() - d, top - d * 0.6}));
        double high = tall * CLOTH / ROWS;
        double wide = high * 1.08 * banner.flown() * banner.side();
        for (int c = 0; c < COLUMNS; c++) {
            for (int r = 0; r < ROWS; r++) {
                // It tears from its free end in.
                if (BossShapes.noise(c * 7 + r * 19 + 3) * 0.6 + 0.4 * (1 - (c + 1.0) / COLUMNS) < banner.torn() * 0.75) {
                    continue;
                }
                boolean isPale = (c + r) % 2 == 0;
                Color tone = isPale ? pale(banner.ledger(), c, r, light(false)) : PLUM;
                g2.setColor(EnemyEffects.faded(tone, banner.alpha()));
                g2.fill(BossShapes.polygon(cloth(banner, c, r, wide, high), cloth(banner, c + 1, r, wide, high),
                        cloth(banner, c + 1, r + 1, wide, high), cloth(banner, c, r + 1, wide, high)));
            }
        }
    }

    private static double[] cloth(GrandmasterBannerDraw banner, int column, int row, double wide, double high) {
        double wave = Math.sin(banner.seconds() * 4.5 - column * 0.75) * high * 0.1 * column * (0.3 + 0.7 * banner.flown());
        double sag = (1 - banner.flown()) * column * high * 0.35;
        return new double[] {banner.x() + column * wide, banner.y() - banner.tall() * 0.98 + row * high + wave + sag};
    }
}
