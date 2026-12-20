package td.ui.enemy;

import td.ui.paint.Glows;
import td.ui.paint.MarkerLooks;
import td.ui.paint.Symbols;
import td.ui.render.BeltSign;
import td.ui.render.EnemyBeltDraw;
import td.ui.render.MarkerLook;
import td.ui.render.RuneSignDraw;
import td.ui.render.SilenceMarkDraw;

import java.awt.Color;
import java.awt.Graphics2D;
import java.util.List;

/** Paints the signs of an enemy's statuses that are symbols: its belt, and the Silence mark and a rune's count over its head. */
final class EnemySignArt {

    /** From one bead's centre to the next, in beads. */
    private static final float BEAD_STEP = 1.15f;
    /** The dot past a row of beads for all the signs it leaves out, in beads. */
    private static final float REST_DOT = 0.5f;
    private static final Color REST = new Color(0xc8ccd2);
    /** How much more room than they take a belt's symbols need to show whole, as they and its beads pass into each other. */
    private static final float ROOM_TO_SPARE = 0.06f;
    /** How much larger a sign is at the moment it lands, and how far and strong its glow then. */
    private static final float POP_SWELL = 0.6f;
    private static final float POP_GLOW_REACH = 1.2f;
    private static final float POP_GLOW_ALPHA = 0.5f;
    /** What a sign keeps of itself while the selected tower's own come forward. */
    private static final float DIMMED_ALPHA = 0.3f;
    /** The pile beside a row of symbols: how far past it its first bead lies, in symbol heights, then each turned on round it. */
    private static final float PILE_OFFSET = 0.25f;
    private static final double PILE_TURN = 2.1;
    private static final float PILE_SPREAD = 0.65f;

    private EnemySignArt() {
    }

    /**
     * The belt before an enemy's feet: a row of symbols where they clear the neighbours' belts, else of beads. The two
     * pass into each other with the room there is, so a belt never blinks as a crowd bunches and spreads. A sign landing
     * swells and glows for a moment; one stepping back or ending fades.
     */
    static void paintBelt(Graphics2D g2, EnemyBeltDraw belt, int scale) {
        double zoom = Symbols.zoomOf(g2);
        float h = BeltDetail.symbolHeight(scale, zoom);
        float symbols = belt.uncapped() ? 1f : Math.clamp((belt.clears() / h - 1f) / ROOM_TO_SPARE, 0f, 1f);
        if (symbols < 1f) {
            paintRow(g2, belt, BeltDetail.BEADS, h, zoom, scale, 1f - symbols);
        }
        if (symbols > 0f) {
            paintRow(g2, belt, BeltDetail.SYMBOLS, h, zoom, scale, symbols);
        }
    }

    private static void paintRow(Graphics2D g2, EnemyBeltDraw belt, BeltDetail detail, float h, double zoom, int scale,
            float shown) {
        float bead = BeltDetail.beadRadius(scale, zoom) * 2f;
        List<BeltSign> signs = belt.signs();
        int row = signs.size() - belt.piled();
        float width = 0f;
        for (int i = 0; i < row; i++) {
            width += detail.asBead(signs.get(i)) ? bead * BEAD_STEP : h * EnemyBeltDraw.SIGN_STEP;
        }
        float left = belt.x() - width / 2f;
        for (int i = 0; i < row; i++) {
            BeltSign sign = signs.get(i);
            boolean asBead = detail.asBead(sign);
            float step = asBead ? bead * BEAD_STEP : h * EnemyBeltDraw.SIGN_STEP;
            float x = left + step / 2f;
            left += step;
            float alpha = strength(belt, sign) * shown;
            float landing = 1f - sign.pop();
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
        if (belt.piled() == 0) {
            return;
        }
        if (detail == BeltDetail.BEADS) {
            Symbols.dot(g2, REST, left + bead * REST_DOT / 2f, belt.y(), bead * REST_DOT, belt.alpha() * shown);
            return;
        }
        for (int i = row; i < signs.size(); i++) {
            double angle = (i - row) * PILE_TURN;
            Symbols.bead(g2, signs.get(i).look(), left + h * PILE_OFFSET + (float) Math.cos(angle) * bead * PILE_SPREAD,
                    belt.y() + (float) Math.sin(angle) * bead / 2f, bead, strength(belt, signs.get(i)) * shown);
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
