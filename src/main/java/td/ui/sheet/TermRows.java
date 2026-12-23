package td.ui.sheet;

import td.term.TermText;
import td.ui.control.PaintedIcon;
import td.ui.paint.Hud;
import td.ui.paint.TermIconPainter;
import td.ui.render.IconFace;
import td.ui.render.SheetIcon;
import td.ui.render.SheetLine;
import td.ui.render.TitledIcon;

import java.awt.Color;
import java.awt.FontMetrics;
import java.awt.Graphics2D;
import java.awt.Rectangle;
import java.awt.geom.Line2D;
import java.util.List;
import java.util.function.BiConsumer;
import java.util.regex.Pattern;

/**
 * Writes the lines that name the game's terms: running text whose mentions open their term, a row of faces, and a
 * group of faces with their titles, that each open theirs.
 */
final class TermRows {

    /** A space no line ends at. */
    private static final String HELD = "\u00A0";
    /** The space between a number and its unit. */
    private static final Pattern UNIT = Pattern.compile("(?<=\\d) (?=(?:s|cells?)\\b)");

    /** Between a group's caption and the hairline that runs on from it. */
    private static final int CAPTION_GAP = 6;

    private final SheetDocumentWriter writer;
    private final SheetMarks marks;
    private final GlyphPainter renderer;

    TermRows(SheetDocumentWriter writer, SheetMarks marks, GlyphPainter renderer) {
        this.writer = writer;
        this.marks = marks;
        this.renderer = renderer;
    }

    /** Text that explains, dim and small. */
    void prose(SheetLine.Prose prose) {
        this.spans(prose.text(), Hud.TEXT_PROSE, this.writer::small);
    }

    /** Text that states, bright, after its glyph where it has one. */
    void sentence(SheetLine.Sentence sentence) {
        sentence.glyph().ifPresent(glyph -> {
            this.marks.glyph(glyph, sentence.tone());
            this.writer.text(" ");
        });
        this.spans(sentence.text(), Hud.FOREGROUND, this.writer::text);
    }

    /** One embedded icon as wide as the pane: the label, then each face where {@link IconRowLayout} puts it. */
    void icons(SheetLine.IconRow row) {
        boolean anyBelow = row.icons().stream().anyMatch(icon -> !icon.face().below().isEmpty());
        int width = this.writer.width();
        IconRowLayout layout = row.label().isEmpty()
                ? IconRowLayout.unlabelled(row.icons().size(), anyBelow, width)
                : IconRowLayout.of(row.icons().size(), anyBelow, width);
        this.writer.hovering(new HoverRun.IconRowRun(row, layout));
        this.writer.icon(new PaintedIcon(width, layout.height(), g2 -> this.paintIcons(g2, row, layout, width)));
        this.writer.hoverEnds();
    }

    /** One embedded icon as wide as the pane: the caption, a hairline on from it, then each term where its layout puts it. */
    void group(SheetLine.TermGroup group) {
        int width = this.writer.width();
        List<Integer> titles = group.terms().stream().map(term -> FaceLine.textWidth(this.writer.font(), term.title())).toList();
        TermGroupLayout layout = TermGroupLayout.of(titles, width);
        this.writer.hovering(new HoverRun.TermGroupRun(group, layout));
        this.writer.icon(new PaintedIcon(width, layout.height(), g2 -> this.paintGroup(g2, group, layout, width)));
        this.writer.hoverEnds();
    }

    /** Plain runs in {@code color} through {@code pen}, each mention as its face then its title in the face's ink. */
    private void spans(TermText text, Color color, BiConsumer<String, Color> pen) {
        for (TermText.Span span : text.spans()) {
            switch (span) {
                case TermText.Plain run -> pen.accept(UNIT.matcher(run.text()).replaceAll(HELD), color);
                case TermText.Mention mention -> {
                    this.writer.hovering(new HoverRun.MentionRun(mention));
                    pen.accept(mention.term().title().replace(' ', HELD.charAt(0)), this.markOf(mention));
                    this.writer.hoverEnds();
                }
            }
        }
    }

    /** Writes the mention's mark and answers the ink its title takes. */
    private Color markOf(TermText.Mention mention) {
        return StatLooks.statOf(mention.term()).map(StatLooks::of).map(stat -> {
            this.marks.markOfTitle(stat.glyph(), stat.tone(), stat.face());
            return stat.word();
        }).orElseGet(() -> {
            IconFace face = TermLooks.faceOf(mention.term());
            this.marks.faceOfTitle(face);
            return TermIconPainter.ink(face.tone());
        });
    }

    private void paintGroup(Graphics2D g2, SheetLine.TermGroup group, TermGroupLayout layout, int width) {
        g2.translate(-width / 2.0, -layout.height() / 2.0);
        g2.setFont(Hud.CAPTION_FONT);
        FontMetrics caption = g2.getFontMetrics();
        g2.setColor(Hud.TEXT_DIM);
        g2.drawString(group.caption(), 0, caption.getAscent());
        float middle = Math.round(caption.getAscent() * 0.65f) + 0.5f;
        g2.setColor(Hud.BORDER_DISABLED);
        g2.draw(new Line2D.Float(caption.stringWidth(group.caption()) + CAPTION_GAP, middle, width, middle));
        for (int i = 0; i < group.terms().size(); i++) {
            TitledIcon term = group.terms().get(i);
            IconFace face = term.icon().face();
            Rectangle box = layout.cell(i);
            Graphics2D cell = (Graphics2D) g2.create();
            cell.translate(box.x, box.y);
            this.renderer.paintFace(cell, face, TermIconPainter.GROUP);
            cell.setFont(this.writer.font());
            FontMetrics title = cell.getFontMetrics();
            cell.setColor(face.faded() ? Hud.TEXT_DISABLED : TermIconPainter.ink(face.tone()));
            cell.drawString(term.title(), TermIconPainter.GROUP + TermGroupLayout.TITLE_GAP,
                    (TermIconPainter.GROUP + title.getAscent() - title.getDescent()) / 2f);
            cell.dispose();
        }
    }

    private void paintIcons(Graphics2D g2, SheetLine.IconRow row, IconRowLayout layout, int width) {
        g2.translate(-width / 2.0, -layout.height() / 2.0);
        g2.setFont(Hud.LABEL_FONT);
        FontMetrics labelMetrics = g2.getFontMetrics();
        g2.setColor(Hud.TEXT_PROSE);
        g2.drawString(row.label(), 0,
                (TermIconPainter.ROW + labelMetrics.getAscent() - labelMetrics.getDescent()) / 2f);
        for (int i = 0; i < row.icons().size(); i++) {
            SheetIcon icon = row.icons().get(i);
            Graphics2D cell = (Graphics2D) g2.create();
            cell.translate(layout.cell(i).x, layout.cell(i).y);
            this.renderer.paintFace(cell, icon.face(), TermIconPainter.ROW);
            cell.dispose();
        }
    }
}
