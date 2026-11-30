package td.ui.sheet;

import td.term.TermNumbers;
import td.ui.control.PaintedIcon;
import td.ui.paint.Hud;
import td.ui.paint.MarkerLooks;
import td.ui.paint.RoleColors;
import td.ui.paint.TermIconPainter;
import td.ui.render.MarkerLook;
import td.ui.render.Palette;
import td.ui.render.SheetLine;

import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Font;
import java.awt.FontMetrics;
import java.awt.Graphics2D;
import java.awt.geom.Rectangle2D;

/**
 * Writes an enemy's health: a bar that fills what its tallies or its fate leave, with health written across it, the
 * shields as a strip under it, and each tally as its face and its number.
 */
final class HealthRows {

    /** A sheet's bars are one height on one ground, whatever they count. */
    static final int BAR_HEIGHT = 14;
    static final Color BAR_BACKGROUND = new Color(28, 28, 29);
    private static final Color BAR_FILL = new Color(113, 113, 115);
    private static final Color BAR_FILL_GONE = new Color(70, 70, 71);
    private static final Color GONE_COLOR = new Color(255, 120, 120);
    private static final Font BAR_FONT = Hud.font(Font.PLAIN, Hud.CAPTION);
    private static final int BAR_VALUE_GAP = 8;
    private static final int STRIP_HEIGHT = 10;
    private static final int STRIP_GAP = 2;
    private static final Font STRIP_FONT = Hud.font(Font.PLAIN, Hud.MICRO);
    private static final Color SHIELD_ANY = MarkerLooks.color(MarkerLook.SHIELD).darker().darker();
    private static final Color SHIELD_PHYSICAL = RoleColors.colorFor(Palette.DAMAGE_PHYSICAL).darker().darker();
    private static final Color SHIELD_MAGIC = RoleColors.colorFor(Palette.DAMAGE_MAGIC).darker().darker();

    private final SheetDocumentWriter writer;
    private final SheetMarks marks;

    HealthRows(SheetDocumentWriter writer, SheetMarks marks) {
        this.writer = writer;
        this.marks = marks;
    }

    void bar(SheetLine.HealthBar bar) {
        int rightWidth = bar.fate().map(this.writer::widthOf).orElseGet(() -> bar.tallies().stream()
                .mapToInt(tally -> TermIconPainter.MENTION + this.writer.widthOf(" " + tally.value() + " "))
                .sum());
        int barWidth = this.writer.width() - rightWidth - BAR_VALUE_GAP;
        float fraction = bar.maxHealth() > 0 ? Math.clamp((float) bar.health() / bar.maxHealth(), 0f, 1f) : 0f;
        String health = TermNumbers.whole(bar.health()) + " / " + TermNumbers.whole(bar.maxHealth()) + " hp";
        boolean gone = bar.fate().isPresent();
        SheetLine.Shields shields = bar.shields();
        if (gone || shields.total() <= 0f) {
            this.writer.icon(new PaintedIcon(barWidth, BAR_HEIGHT, g2 -> paintBar(g2, barWidth, fraction, health, gone)));
        } else {
            int height = BAR_HEIGHT + STRIP_GAP + STRIP_HEIGHT;
            this.writer.icon(new PaintedIcon(barWidth, height, g2 -> {
                g2.translate(0, -(STRIP_GAP + STRIP_HEIGHT) / 2f);
                paintBar(g2, barWidth, fraction, health, false);
                g2.translate(0, (BAR_HEIGHT + 2 * STRIP_GAP + STRIP_HEIGHT) / 2f);
                paintShieldStrip(g2, barWidth, shields, bar.maxHealth());
            }));
        }
        this.writer.text("\t");
        bar.fate().ifPresent(fate -> this.writer.text(fate, GONE_COLOR));
        if (gone) {
            return;
        }
        for (int i = 0; i < bar.tallies().size(); i++) {
            SheetLine.Tally tally = bar.tallies().get(i);
            this.marks.face(tally.face());
            this.writer.text(" " + tally.value() + (i < bar.tallies().size() - 1 ? " " : ""), Hud.FOREGROUND);
        }
    }

    /**
     * The shields as a strip as wide as the bar: what they hold against full health, those that take every type first,
     * then those limited to physical, then to magic, each in its own colour, with the total written across it.
     */
    private static void paintShieldStrip(Graphics2D g2, int barWidth, SheetLine.Shields shields, int maxHealth) {
        float left = -barWidth / 2f;
        float top = -STRIP_HEIGHT / 2f;
        g2.setColor(BAR_BACKGROUND);
        g2.fill(new Rectangle2D.Float(left, top, barWidth, STRIP_HEIGHT));
        float scale = maxHealth > 0 ? barWidth / Math.max((float) maxHealth, shields.total()) : 0f;
        float x = left;
        float[] parts = {shields.any(), shields.physicalOnly(), shields.magicOnly()};
        Color[] colors = {SHIELD_ANY, SHIELD_PHYSICAL, SHIELD_MAGIC};
        for (int i = 0; i < parts.length; i++) {
            g2.setColor(colors[i]);
            g2.fill(new Rectangle2D.Float(x, top, parts[i] * scale, STRIP_HEIGHT));
            x += parts[i] * scale;
        }
        g2.setColor(Hud.BORDER_IDLE);
        g2.setStroke(new BasicStroke(1f));
        g2.draw(new Rectangle2D.Float(left + 0.5f, top + 0.5f, barWidth - 1, STRIP_HEIGHT - 1));
        g2.setFont(STRIP_FONT);
        FontMetrics stripMetrics = g2.getFontMetrics();
        String text = TermNumbers.whole(Math.round(shields.total())) + " shield";
        g2.setColor(Hud.FOREGROUND);
        g2.drawString(text, -stripMetrics.stringWidth(text) / 2f,
                (stripMetrics.getAscent() - stripMetrics.getDescent()) / 2f);
    }

    private static void paintBar(Graphics2D g2, int barWidth, float fraction, String text, boolean gone) {
        float left = -barWidth / 2f;
        float top = -BAR_HEIGHT / 2f;
        g2.setColor(BAR_BACKGROUND);
        g2.fill(new Rectangle2D.Float(left, top, barWidth, BAR_HEIGHT));
        g2.setColor(gone ? BAR_FILL_GONE : BAR_FILL);
        g2.fill(new Rectangle2D.Float(left, top, barWidth * fraction, BAR_HEIGHT));
        g2.setColor(Hud.BORDER_IDLE);
        g2.setStroke(new BasicStroke(1f));
        g2.draw(new Rectangle2D.Float(left + 0.5f, top + 0.5f, barWidth - 1, BAR_HEIGHT - 1));
        g2.setFont(BAR_FONT);
        FontMetrics barMetrics = g2.getFontMetrics();
        g2.setColor(gone ? Hud.TEXT_PROSE : Hud.FOREGROUND);
        g2.drawString(text, -barMetrics.stringWidth(text) / 2f, (barMetrics.getAscent() - barMetrics.getDescent()) / 2f);
    }
}
