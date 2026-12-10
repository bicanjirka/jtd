package td.ui.sheet;

import td.ui.control.PaintedIcon;
import td.ui.paint.Hud;
import td.util.ThreadConfined;

import javax.swing.text.AttributeSet;
import javax.swing.text.BadLocationException;
import javax.swing.text.DefaultStyledDocument;
import javax.swing.text.SimpleAttributeSet;
import javax.swing.text.StyleConstants;
import javax.swing.text.StyledDocument;
import javax.swing.text.TabSet;
import javax.swing.text.TabStop;

import java.awt.Color;
import java.awt.Font;
import java.awt.FontMetrics;
import java.awt.geom.Line2D;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

/**
 * A sheet's styled document as it is written: runs of text in the pane's font, embedded icons, the hover each run
 * opens, and the tab stops values align on.
 */
@ThreadConfined(value = ThreadConfined.Owner.ENCLOSING)
final class SheetDocumentWriter {

    /** A value ending exactly at the pane's edge wraps on rounding, so the column stops short. */
    static final int EDGE_MARGIN = 4;
    private static final int SMALL_FONT_SIZE = Hud.CAPTION;
    private static final int THIN_FONT_SIZE = 4;
    private static final int RULE_HEIGHT = 7;
    private static final int COLUMN_GAP = 24;

    private final DefaultStyledDocument doc = new DefaultStyledDocument();
    private final int width;
    private final FontMetrics metrics;
    private final List<int[]> pairedParagraphs = new ArrayList<>();
    private Optional<HoverRun> hover = Optional.empty();

    /**
     * @param width   the text width, where values align
     * @param metrics the pane's font, so text measures as it draws
     */
    SheetDocumentWriter(int width, FontMetrics metrics) {
        this.width = width - EDGE_MARGIN;
        this.metrics = metrics;
    }

    /** Where a line ends: the right edge values align on. */
    int width() {
        return this.width;
    }

    Font font() {
        return this.metrics.getFont();
    }

    int widthOf(String text) {
        return this.metrics.stringWidth(text);
    }

    /** Everything written from here on opens {@code run}, until {@link #hoverEnds()} or the line's end. */
    void hovering(HoverRun run) {
        this.hover = Optional.of(run);
    }

    void hoverEnds() {
        this.hover = Optional.empty();
    }

    void text(String text) {
        this.insert(text, new SimpleAttributeSet());
    }

    void text(String text, Color color) {
        this.insert(text, colored(color));
    }

    /** {@code text} in the size of a caption. */
    void small(String text, Color color) {
        SimpleAttributeSet attributes = colored(color);
        StyleConstants.setFontSize(attributes, SMALL_FONT_SIZE);
        this.insert(text, attributes);
    }

    void bold(String text) {
        SimpleAttributeSet attributes = new SimpleAttributeSet();
        StyleConstants.setBold(attributes, true);
        this.insert(text, attributes);
    }

    /** {@code text} in bold, in the size of a title. */
    void title(String text) {
        SimpleAttributeSet attributes = new SimpleAttributeSet();
        StyleConstants.setBold(attributes, true);
        StyleConstants.setFontSize(attributes, Hud.TITLE);
        this.insert(text, attributes);
    }

    void icon(PaintedIcon icon) {
        this.icon(icon, new SimpleAttributeSet());
    }

    /** Ends a line; what the line hovered ends with it. */
    void endLine() {
        this.text("\n");
        this.hoverEnds();
    }

    /** A line a few pixels high, to set what follows apart. */
    void gap() {
        this.insert("\n", thin());
    }

    /** A hairline across the pane, on a line as low as a gap allows. */
    void rule() {
        this.icon(new PaintedIcon(this.width, RULE_HEIGHT, g2 -> {
            g2.setColor(Hud.BORDER_IDLE);
            g2.draw(new Line2D.Float(-this.width / 2f, 0, this.width / 2f, 0));
        }), thin());
        this.gap();
    }

    /** Where the next run starts. */
    int position() {
        return this.doc.getLength();
    }

    /** Ends a line written from {@code start} whose two halves, a tab between them, stand in two columns. */
    void endColumnsLine(int start) {
        this.text("\n");
        this.pairedParagraphs.add(new int[]{start, this.doc.getLength() - start});
    }

    /** Drops the last line's newline and sets the value tab stop on every paragraph. */
    StyledDocument finish() {
        try {
            if (this.doc.getLength() > 0) {
                this.doc.remove(this.doc.getLength() - 1, 1);
            }
        } catch (BadLocationException e) {
            throw new IllegalStateException("Removing the document's last character", e);
        }
        SimpleAttributeSet paragraph = new SimpleAttributeSet();
        StyleConstants.setTabSet(paragraph, new TabSet(new TabStop[]{new TabStop(this.width, TabStop.ALIGN_RIGHT, TabStop.LEAD_NONE)}));
        this.doc.setParagraphAttributes(0, this.doc.getLength(), paragraph, false);
        float middle = this.width / 2f;
        SimpleAttributeSet paired = new SimpleAttributeSet();
        StyleConstants.setTabSet(paired, new TabSet(new TabStop[]{
                new TabStop(middle - COLUMN_GAP / 2f, TabStop.ALIGN_RIGHT, TabStop.LEAD_NONE),
                new TabStop(middle + COLUMN_GAP / 2f, TabStop.ALIGN_LEFT, TabStop.LEAD_NONE),
                new TabStop(this.width, TabStop.ALIGN_RIGHT, TabStop.LEAD_NONE)}));
        for (int[] range : this.pairedParagraphs) {
            this.doc.setParagraphAttributes(range[0], Math.max(0, Math.min(range[1], this.doc.getLength() - range[0])),
                    paired, false);
        }
        return this.doc;
    }

    private static SimpleAttributeSet thin() {
        SimpleAttributeSet thin = new SimpleAttributeSet();
        StyleConstants.setFontSize(thin, THIN_FONT_SIZE);
        return thin;
    }

    private static SimpleAttributeSet colored(Color color) {
        SimpleAttributeSet attributes = new SimpleAttributeSet();
        StyleConstants.setForeground(attributes, color);
        return attributes;
    }

    private void icon(PaintedIcon icon, AttributeSet base) {
        SimpleAttributeSet attributes = new SimpleAttributeSet(base);
        StyleConstants.setIcon(attributes, icon);
        this.insert(" ", attributes);
    }

    /** In the pane's font unless {@code attributes} say otherwise, so text measures as it draws. */
    private void insert(String text, AttributeSet attributes) {
        SimpleAttributeSet withFont = new SimpleAttributeSet(attributes);
        this.hover.ifPresent(run -> withFont.addAttribute(HoverKey.INSTANCE, run));
        if (!withFont.isDefined(StyleConstants.FontFamily)) {
            StyleConstants.setFontFamily(withFont, this.metrics.getFont().getFamily());
        }
        if (!withFont.isDefined(StyleConstants.FontSize)) {
            StyleConstants.setFontSize(withFont, this.metrics.getFont().getSize());
        }
        try {
            this.doc.insertString(this.doc.getLength(), text, withFont);
        } catch (BadLocationException e) {
            throw new IllegalStateException("Appending to the end of the document", e);
        }
    }
}
