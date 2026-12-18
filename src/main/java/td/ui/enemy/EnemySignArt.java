package td.ui.enemy;

import td.ui.paint.Glows;
import td.ui.paint.MarkerLooks;
import td.ui.paint.SceneLight;
import td.ui.paint.Symbols;
import td.ui.render.BeltSign;
import td.ui.render.EnemyBeltDraw;
import td.ui.render.MarkerLook;
import td.ui.render.RuneSignDraw;
import td.ui.render.SilenceMarkDraw;

import java.awt.Graphics2D;
import java.util.List;

/** Paints the signs of an enemy's statuses that are symbols: its belt, and the Silence mark and a rune's count over its head. */
final class EnemySignArt {

    /** From one sign's centre to the next, in symbol heights. */
    private static final float SIGN_STEP = 1.3f;
    /** How much larger a sign is at the moment it lands, and how far and strong its glow then. */
    private static final float POP_SWELL = 0.6f;
    private static final float POP_GLOW_REACH = 1.2f;
    private static final float POP_GLOW_ALPHA = 0.5f;
    /** What a sign keeps of itself while the selected tower's own come forward. */
    private static final float DIMMED_ALPHA = 0.3f;
    /** The pile beside the row: its first bead's offset in symbol heights, then each turned on round it. */
    private static final float PILE_OFFSET = 0.9f;
    private static final double PILE_TURN = 2.1;
    private static final float PILE_SPREAD = 0.65f;

    private EnemySignArt() {
    }

    /**
     * The belt before an enemy's feet: its row of symbols, or of beads where a crowd is too small for them, then the
     * pile beside it. A sign landing swells and glows for a moment; one stepping back or ending fades.
     */
    static void paintBelt(Graphics2D g2, EnemyBeltDraw belt, int scale, SceneLight light) {
        double zoom = Symbols.zoomOf(g2);
        float h = BeltDetail.symbolHeight(scale, zoom);
        float bead = BeltDetail.beadRadius(scale, zoom) * 2f;
        BeltDetail detail = BeltDetail.at(zoom, belt.uncapped());
        List<BeltSign> signs = belt.signs();
        int row = signs.size() - belt.piled();
        float step = h * SIGN_STEP;
        for (int i = 0; i < row; i++) {
            BeltSign sign = signs.get(i);
            float x = belt.x() + (i - (row - 1) / 2f) * step;
            float alpha = strength(belt, sign);
            float landing = 1f - sign.pop();
            boolean asBead = detail.asBead(sign);
            float size = (asBead ? bead : h) * (1f + POP_SWELL * landing);
            if (landing > 0f) {
                Glows.paint(g2, x, belt.y(), size * POP_GLOW_REACH, MarkerLooks.color(sign.look()),
                        POP_GLOW_ALPHA * landing * alpha);
            }
            if (asBead) {
                Symbols.bead(g2, sign.look(), x, belt.y(), size, alpha);
            } else {
                Symbols.sign(g2, sign.look(), sign.strength(), x, belt.y(), size, alpha);
            }
        }
        float pileX = belt.x() + (row - 1) / 2f * step + h * PILE_OFFSET;
        for (int i = row; i < signs.size(); i++) {
            double angle = (i - row) * PILE_TURN;
            Symbols.bead(g2, signs.get(i).look(), pileX + (float) Math.cos(angle) * bead * PILE_SPREAD,
                    belt.y() + (float) Math.sin(angle) * bead / 2f, bead, strength(belt, signs.get(i)));
        }
    }

    private static float strength(EnemyBeltDraw belt, BeltSign sign) {
        return belt.alpha() * (sign.dimmed() ? DIMMED_ALPHA : 1f) * (1f - sign.fade());
    }

    /** A rune's count over an enemy: a ring of its parts, those its Toll counted filled, raised to its least size. */
    static void paintRuneSign(Graphics2D g2, RuneSignDraw rune) {
        double zoom = Symbols.zoomOf(g2);
        Symbols.runeCount(g2, MarkerLooks.color(MarkerLook.TOLL), rune.mark().parts(), rune.mark().filled(), rune.x(),
                rune.y(), BeltDetail.onScreen(rune.size(), zoom), rune.alpha());
    }

    /** Silence's struck speech bubble, a symbol raised to its least size on screen. */
    static void paintSilenceMark(Graphics2D g2, SilenceMarkDraw silence) {
        double zoom = Symbols.zoomOf(g2);
        Symbols.silenced(g2, MarkerLooks.color(MarkerLook.SILENCED), silence.x(), silence.y(),
                BeltDetail.onScreen(silence.size(), zoom) * silence.swell(), silence.alpha());
    }
}
