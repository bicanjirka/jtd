package td.ui.board;

import td.ui.paint.ColorAlpha;
import td.ui.paint.Hud;
import td.ui.paint.SpellLooks;
import td.ui.paint.Symbols;
import td.ui.render.AimDraw;
import td.ui.render.SpellLook;
import td.util.ThreadConfined;

import java.awt.Color;
import java.awt.Font;
import java.awt.FontMetrics;
import java.awt.Graphics2D;
import java.awt.geom.AffineTransform;
import java.awt.geom.RoundRectangle2D;

/** Paints the name of the unit a spell in hand is aimed at. */
@ThreadConfined(value = ThreadConfined.Owner.EVENT_DISPATCH_THREAD)
final class AimLabelArt {

    private static final Font FONT = Hud.font(Font.BOLD, Hud.CAPTION);
    private static final Color BACK = ColorAlpha.withAlpha(Symbols.EDGE, 215);
    private static final int PAD = 4;
    private static final float ROUND = 6f;

    private AimLabelArt() {
    }

    /** The unit's name on a dark plate after the spell's mark, and in red why it is refused. */
    static void paint(Graphics2D g2, AimDraw.Label label, SpellLook spell) {
        g2.setFont(FONT);
        FontMetrics metrics = g2.getFontMetrics();
        boolean refused = label.refusal().isPresent();
        String why = label.refusal().map(words -> " " + words).orElse("");
        float height = metrics.getAscent() + metrics.getDescent();
        float mark = height;
        float name = metrics.stringWidth(label.name());
        float width = mark + PAD + name + metrics.stringWidth(why) + 2 * PAD;
        float left = Math.clamp(label.x() - width / 2, 0, Math.max(0, label.boardWidth() - width));
        float top = label.y() - height / 2;
        g2.setColor(BACK);
        g2.fill(new RoundRectangle2D.Float(left, top - 1, width, height + 2, ROUND, ROUND));
        AffineTransform place = AffineTransform.getTranslateInstance(left + PAD + mark / 2, top + height / 2);
        place.scale(mark * 0.42, mark * 0.42);
        g2.setColor(refused ? AimInk.BLOCKED : AimInk.hueOf(spell));
        g2.fill(place.createTransformedShape(SpellLooks.mark(spell)));
        float text = left + 2 * PAD + mark;
        float baseline = top + metrics.getAscent();
        g2.setColor(AimInk.WHITE);
        g2.drawString(label.name(), text, baseline);
        g2.setColor(AimInk.BLOCKED);
        g2.drawString(why, text + name, baseline);
    }
}
