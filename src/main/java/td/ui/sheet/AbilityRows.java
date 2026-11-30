package td.ui.sheet;

import td.ui.control.PaintedIcon;
import td.ui.paint.Hud;
import td.ui.paint.TermIconPainter;
import td.ui.render.IconFace;
import td.ui.render.SheetLine;
import td.ui.tower.TowerSprites;

import java.awt.AlphaComposite;
import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Font;
import java.awt.Graphics2D;
import java.awt.Stroke;
import java.awt.geom.Line2D;
import java.awt.geom.Rectangle2D;

/** Writes what a tower has loaded: an ability with the bar it charges, and a magazine's shells in their slots. */
final class AbilityRows {

    private static final int BAR_HEIGHT = HealthRows.BAR_HEIGHT;
    private static final Color BAR_BACKGROUND = HealthRows.BAR_BACKGROUND;
    private static final int UNIT_WIDTH = 22;
    private static final int UNIT_GLYPH = 11;
    private static final int FILL_ALPHA = 150;
    private static final float UNIT_GLYPH_ALPHA = 0.45f;
    private static final Color UNIT_MARK = new Color(70, 70, 72);
    /** A magazine's slots: at most this wide each, a gap between, the shell this share of a slot round. */
    private static final int SHELL_SLOT_MAX = 26;
    private static final int SHELL_SLOT_GAP = 4;
    private static final float SLOT_SHELL_SHARE = 0.27f;
    private static final Color SLOT_BACKGROUND = new Color(28, 28, 29);
    /** A volley's sneaked Normal: framed in dashes over no slot, since the magazine doesn't hold it. */
    private static final BasicStroke SNEAKED_SLOT = new BasicStroke(1f, BasicStroke.CAP_BUTT, BasicStroke.JOIN_MITER, 10f,
            new float[]{2f, 2f}, 0f);

    private final SheetDocumentWriter writer;

    AbilityRows(SheetDocumentWriter writer) {
        this.writer = writer;
    }

    /** One embedded icon as wide as the pane, the face and name, the bar at the right edge; the line's end hovers too. */
    void ability(SheetLine.AbilityRow ability) {
        this.writer.hovering(new HoverRun.RowRun(ability.tooltip()));
        Font nameFont = this.writer.font();
        int width = this.writer.width();
        this.writer.icon(new PaintedIcon(width, TermIconPainter.ROW, g2 -> {
            g2.translate(-width / 2.0, -TermIconPainter.ROW / 2.0);
            FaceLine.paint(g2, ability.face(), ability.name(), nameFont, Hud.TEXT_PROSE);
            int barWidth = ability.capacity() * UNIT_WIDTH;
            g2.translate(width - barWidth, (TermIconPainter.ROW - BAR_HEIGHT) / 2.0);
            paintBar(g2, ability, barWidth);
        }));
    }

    /**
     * One embedded icon as wide as its slots, so a scrollbar never pushes it past the pane: a slot per shell in the
     * order they are sent, the next firing's in a bright border and a volley's sneaked Normals framed in dashes over no
     * slot, each shell drawn as it is in the bore. Each slot opens its tooltip.
     */
    void magazine(SheetLine.MagazineRow magazine) {
        int count = Math.max(1, magazine.slots().size());
        int room = this.writer.width() - SheetDocumentWriter.EDGE_MARGIN * 2 - SHELL_SLOT_GAP * (count - 1);
        int slot = Math.max(1, Math.min(SHELL_SLOT_MAX, room / count));
        int rowWidth = count * (slot + SHELL_SLOT_GAP) - SHELL_SLOT_GAP;
        this.writer.hovering(new HoverRun.SlotRowRun(magazine, new SlotRowLayout(slot, SHELL_SLOT_GAP)));
        this.writer.icon(new PaintedIcon(rowWidth, slot, g2 -> {
            g2.translate(-rowWidth / 2.0, -slot / 2.0);
            for (int i = 0; i < magazine.slots().size(); i++) {
                int x = i * (slot + SHELL_SLOT_GAP);
                SheetLine.MagazineSlot shell = magazine.slots().get(i);
                if (shell.fromMagazine()) {
                    g2.setColor(SLOT_BACKGROUND);
                    g2.fill(new Rectangle2D.Float(x, 0, slot, slot));
                }
                Stroke solid = g2.getStroke();
                g2.setStroke(shell.fromMagazine() ? solid : SNEAKED_SLOT);
                g2.setColor(i < magazine.loading() ? Hud.FOREGROUND : Hud.BORDER_IDLE);
                g2.draw(new Rectangle2D.Float(x + 0.5f, 0.5f, slot - 1, slot - 1));
                g2.setStroke(solid);
                TowerSprites.paintShell(g2, shell.shell(), shell.carried(), x + slot / 2f, slot / 2f,
                        slot * SLOT_SHELL_SHARE);
            }
        }));
        this.writer.hoverEnds();
    }

    /**
     * The bar with its top-left corner at the origin: the fill in the ability's colour, the currency's picture faint in
     * each unit's cell, a mark between cells and a brighter one where the cost is in.
     */
    private static void paintBar(Graphics2D g2, SheetLine.AbilityRow ability, int barWidth) {
        g2.setColor(BAR_BACKGROUND);
        g2.fill(new Rectangle2D.Float(0, 0, barWidth, BAR_HEIGHT));
        Color tone = TermIconPainter.ink(ability.face().tone());
        g2.setColor(new Color(tone.getRed(), tone.getGreen(), tone.getBlue(), FILL_ALPHA));
        float filled = Math.clamp(ability.fill() / ability.capacity(), 0f, 1f);
        g2.fill(new Rectangle2D.Float(0, 0, barWidth * filled, BAR_HEIGHT));
        IconFace unit = ability.currency();
        for (int i = 0; i < ability.capacity(); i++) {
            Graphics2D cell = (Graphics2D) g2.create();
            cell.translate(i * UNIT_WIDTH + (UNIT_WIDTH - UNIT_GLYPH) / 2.0, (BAR_HEIGHT - UNIT_GLYPH) / 2.0);
            cell.setComposite(AlphaComposite.getInstance(AlphaComposite.SRC_OVER, UNIT_GLYPH_ALPHA));
            TermIconPainter.paintBareSymbol(cell, unit, UNIT_GLYPH, Hud.FOREGROUND, BAR_BACKGROUND);
            cell.dispose();
        }
        g2.setStroke(new BasicStroke(1f));
        for (int i = 1; i < ability.capacity(); i++) {
            g2.setColor(i == ability.cost() ? Hud.FOREGROUND : UNIT_MARK);
            g2.draw(new Line2D.Float(i * UNIT_WIDTH + 0.5f, 1, i * UNIT_WIDTH + 0.5f, BAR_HEIGHT - 1));
        }
        g2.setColor(Hud.BORDER_IDLE);
        g2.draw(new Rectangle2D.Float(0.5f, 0.5f, barWidth - 1, BAR_HEIGHT - 1));
    }
}
