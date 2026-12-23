package td.ui.sheet;

import td.ui.control.PaintedIcon;
import td.ui.paint.Hud;
import td.ui.paint.TermIconPainter;
import td.ui.render.SheetLine;

import java.awt.Color;
import java.awt.Font;
import java.awt.FontMetrics;
import java.awt.Graphics2D;
import java.awt.font.FontRenderContext;
import java.awt.geom.Path2D;

/**
 * Writes a stat's row: the mark, the label muted, then at the right edge the value bright or in its trend colour, its
 * unit and meaning dim and small, and the arrow of which way it moved. An idle row is dimmed whole.
 */
final class StatRows {

    private static final Color VALUE_COLOR = Hud.FOREGROUND;
    private static final Color WORSE_COLOR = new Color(255, 120, 120);
    private static final Color LABEL_COLOR = Hud.TEXT_PROSE;
    private static final Color GLOSS_COLOR = Hud.TEXT_GLOSS;
    private static final Color IDLE_COLOR = Hud.TEXT_DISABLED;
    private static final int ARROW_BOX = 9;
    private static final float ARROW_SIZE = 3.2f;

    private final SheetDocumentWriter writer;
    private final SheetMarks marks;

    StatRows(SheetDocumentWriter writer, SheetMarks marks) {
        this.writer = writer;
        this.marks = marks;
    }

    /** The row, without its line's end: two of them share a line where the pane has two columns. */
    void row(SheetLine.Row row) {
        this.write(row, false);
    }

    /** The row, its gloss at a tab stop of its own after the value's; without its line's end. */
    void glossed(SheetLine.Row row) {
        this.write(row, true);
    }

    /** How wide what follows {@code row}'s value is, written by {@link #glossed}. */
    static int glossWidth(SheetLine.Row row, Font small, FontRenderContext drawn) {
        String gloss = glossOf(row);
        return (gloss.isEmpty() ? 0 : (int) Math.ceil(small.getStringBounds(gloss, drawn).getWidth())) + (row.arrow() == SheetLine.Arrow.NONE ? 0 : ARROW_BOX);
    }

    /** How much room {@code row} takes before its gloss, with {@code gap} between its label and its value. */
    static int statedWidth(SheetLine.Row row, FontMetrics text, int gap) {
        return TermIconPainter.MENTION + text.stringWidth(" " + row.label()) + gap + text.stringWidth(row.value());
    }

    private static String glossOf(SheetLine.Row row) {
        return row.unit() + (row.unit().isEmpty() || row.meaning().isEmpty() ? "" : " ") + row.meaning();
    }

    /** The row; {@code inColumn}, a tab stands between its value and whatever follows it. */
    private void write(SheetLine.Row row, boolean inColumn) {
        row.tooltip().map(HoverRun.RowRun::new).ifPresentOrElse(this.writer::hovering, this.writer::hoverEnds);
        this.marks.mark(row.glyph(), row.tone(), row.face());
        boolean idle = row.trend() == SheetLine.Trend.IDLE;
        this.writer.text(" " + row.label(), idle ? IDLE_COLOR : LABEL_COLOR);
        Color valueColor = switch (row.trend()) {
            case NONE, BETTER -> VALUE_COLOR;
            case WORSE -> WORSE_COLOR;
            case IDLE -> IDLE_COLOR;
        };
        if (!row.value().isEmpty()) {
            this.writer.text("\t" + row.value(), valueColor);
        }
        boolean moved = row.arrow() != SheetLine.Arrow.NONE;
        String apart = " ";
        if (inColumn && (moved || !glossOf(row).isEmpty())) {
            this.writer.small("\t", GLOSS_COLOR);
            apart = "";
        }
        if (!row.unit().isEmpty()) {
            this.writer.small(apart + row.unit(), GLOSS_COLOR);
            apart = " ";
        }
        if (moved) {
            boolean up = row.arrow() == SheetLine.Arrow.UP;
            this.writer.icon(new PaintedIcon(ARROW_BOX, ARROW_BOX, g2 -> paintArrow(g2, up, valueColor)));
        }
        if (!row.meaning().isEmpty()) {
            this.writer.small(apart + row.meaning(), GLOSS_COLOR);
        }
        this.writer.hoverEnds();
    }

    private static void paintArrow(Graphics2D g2, boolean up, Color color) {
        Path2D.Float arrow = new Path2D.Float();
        float tip = up ? -ARROW_SIZE : ARROW_SIZE;
        arrow.moveTo(0f, tip);
        arrow.lineTo(ARROW_SIZE, -tip);
        arrow.lineTo(-ARROW_SIZE, -tip);
        arrow.closePath();
        g2.setColor(color);
        g2.fill(arrow);
    }
}
