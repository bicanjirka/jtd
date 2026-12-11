package td.ui.sheet;

import td.ui.control.PaintedIcon;
import td.ui.paint.Hud;
import td.ui.render.SheetLine;

import java.awt.Color;
import java.awt.Graphics2D;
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
        if (!row.unit().isEmpty()) {
            this.writer.small(" " + row.unit(), GLOSS_COLOR);
        }
        if (row.arrow() != SheetLine.Arrow.NONE) {
            boolean up = row.arrow() == SheetLine.Arrow.UP;
            this.writer.icon(new PaintedIcon(ARROW_BOX, ARROW_BOX, g2 -> paintArrow(g2, up, valueColor)));
        }
        if (!row.meaning().isEmpty()) {
            this.writer.small(" " + row.meaning(), GLOSS_COLOR);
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
