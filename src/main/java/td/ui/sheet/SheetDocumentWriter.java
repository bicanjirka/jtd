package td.ui.sheet;

import td.ui.control.PaintedIcon;
import td.ui.paint.Hud;
import td.ui.sheet.SheetBlocks.Block;
import td.util.ThreadConfined;

import javax.swing.text.AttributeSet;
import javax.swing.text.BadLocationException;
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
 * A sheet's styled document as it is written, from one place in it on: runs of text in the pane's font, embedded
 * icons, the hover each run opens, and the tab stops values align on.
 */
@ThreadConfined(value = ThreadConfined.Owner.ENCLOSING)
final class SheetDocumentWriter {

    /** A value ending exactly at the pane's edge wraps on rounding, so the column stops short. */
    static final int EDGE_MARGIN = 4;
    private static final int SMALL_FONT_SIZE = Hud.CAPTION;
    private static final int THIN_FONT_SIZE = 4;
    private static final int RULE_HEIGHT = 7;
    /**
     * The character an icon stands on. A space would join the one before it, and a line could then not end just before
     * the icon.
     */
    private static final String ICON = "\uFFFC";
    static final int COLUMN_GAP = 24;
    /** Between a value and its gloss where each has a column. */
    static final int GLOSS_GAP = 4;

    private final StyledDocument doc;
    private final int from;
    private final int width;
    private final FontMetrics metrics;
    private final List<StoppedParagraph> stopped = new ArrayList<>();
    private Optional<HoverRun> hover = Optional.empty();
    private int at;

    /** A paragraph with tab stops of its own. */
    private record StoppedParagraph(int start, int length, SimpleAttributeSet tabs) {
    }

    /**
     * @param doc     what it writes into, from {@code from} on, where a paragraph starts
     * @param width   the text width, where values align
     * @param metrics the pane's font, so text measures as it draws
     */
    SheetDocumentWriter(StyledDocument doc, int from, int width, FontMetrics metrics) {
        this.doc = doc;
        this.from = from;
        this.at = from;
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
        return this.at;
    }

    /** Ends a line written from {@code start} whose two halves, a tab between them, stand in two columns. */
    void endColumnsLine(int start) {
        this.text("\n");
        this.stopped.add(new StoppedParagraph(start, this.at - start, this.columnTabs()));
    }

    /** Ends a stat row written from {@code start} whose gloss, at most {@code gloss} px wide in its run, has its own column. */
    void endGlossedLine(int start, int gloss) {
        this.endLine();
        this.stopped.add(new StoppedParagraph(start, this.at - start, this.glossTabs(gloss)));
    }

    /** Ends the document with what was written: drops the last line's newline, then {@link #finish}es. */
    void finishDocument() {
        if (this.at > this.from) {
            try {
                this.doc.remove(this.at - 1, 1);
            } catch (BadLocationException e) {
                throw new IllegalStateException("Removing the document's last character", e);
            }
            this.at--;
        }
        this.finish();
    }

    /** Sets the value tab stop on every paragraph written, the columns' stops on those of two columns. */
    void finish() {
        if (this.at > this.from) {
            this.doc.setParagraphAttributes(this.from, this.at - this.from, this.valueTabs(), false);
        }
        for (StoppedParagraph line : this.stopped) {
            this.doc.setParagraphAttributes(line.start(), Math.max(0, Math.min(line.length(), this.at - line.start())),
                    line.tabs(), false);
        }
    }

    /**
     * Gives the paragraph at {@code offset}, the first of {@code block}, which another writer wrote, its own tab stops
     * back: a paragraph a removal joined to it may have left it with its own.
     */
    void mendTabsAt(int offset, Block block) {
        SimpleAttributeSet tabs = switch (block) {
            case Block.Line _ -> this.valueTabs();
            case Block.Glossed glossed -> this.glossTabs(glossed.gloss());
            case Block.Columns _ -> this.columnTabs();
        };
        Object now = this.doc.getParagraphElement(offset).getAttributes().getAttribute(StyleConstants.TabSet);
        if (!StyleConstants.getTabSet(tabs).equals(now)) {
            this.doc.setParagraphAttributes(offset, 0, tabs, false);
        }
    }

    /** The value tab stop. */
    private SimpleAttributeSet valueTabs() {
        SimpleAttributeSet tabs = new SimpleAttributeSet();
        StyleConstants.setTabSet(tabs, new TabSet(new TabStop[]{new TabStop(this.width, TabStop.ALIGN_RIGHT, TabStop.LEAD_NONE)}));
        return tabs;
    }

    /** The stops of a value and of its gloss after it, which takes {@code gloss} px up to the edge. */
    private SimpleAttributeSet glossTabs(int gloss) {
        SimpleAttributeSet tabs = new SimpleAttributeSet();
        float left = this.width - gloss;
        StyleConstants.setTabSet(tabs, new TabSet(new TabStop[]{
                new TabStop(left - GLOSS_GAP, TabStop.ALIGN_RIGHT, TabStop.LEAD_NONE),
                new TabStop(left, TabStop.ALIGN_LEFT, TabStop.LEAD_NONE)}));
        return tabs;
    }

    /** The stops of two columns and of their values. */
    private SimpleAttributeSet columnTabs() {
        SimpleAttributeSet tabs = new SimpleAttributeSet();
        float middle = this.width / 2f;
        StyleConstants.setTabSet(tabs, new TabSet(new TabStop[]{
                new TabStop(middle - COLUMN_GAP / 2f, TabStop.ALIGN_RIGHT, TabStop.LEAD_NONE),
                new TabStop(middle + COLUMN_GAP / 2f, TabStop.ALIGN_LEFT, TabStop.LEAD_NONE),
                new TabStop(this.width, TabStop.ALIGN_RIGHT, TabStop.LEAD_NONE)}));
        return tabs;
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
        this.insert(ICON, attributes);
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
            this.doc.insertString(this.at, text, withFont);
        } catch (BadLocationException e) {
            throw new IllegalStateException("Writing past the end of the document", e);
        }
        this.at += text.length();
    }
}
