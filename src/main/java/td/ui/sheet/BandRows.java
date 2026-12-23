package td.ui.sheet;

import td.ui.control.PaintedIcon;
import td.ui.paint.Hud;
import td.ui.paint.TermIconPainter;
import td.ui.render.IconFace;
import td.ui.render.SheetLine;
import td.ui.render.TitledIcon;

import java.awt.FontMetrics;
import java.awt.Graphics2D;
import java.awt.Rectangle;
import java.awt.geom.Line2D;

/** Writes a band of groups as one embedded icon as wide as the pane, each caption and term where the layout puts it. */
final class BandRows {

    /** Between a group's caption and the hairline that runs on from it, and before the next group's caption. */
    private static final int CAPTION_GAP = 6;
    private static final String NONE = "none";

    private final SheetDocumentWriter writer;
    private final GlyphPainter renderer;

    BandRows(SheetDocumentWriter writer, GlyphPainter renderer) {
        this.writer = writer;
        this.renderer = renderer;
    }

    void band(SheetLine.TermBand band) {
        int width = this.writer.width();
        TermBandLayout layout = TermBandLayout.of(band.groups().stream().map(this::shapeOf).toList(), width);
        this.writer.hovering(new HoverRun.TermBandRun(band.icons(), layout));
        this.writer.icon(new PaintedIcon(width, layout.height(), g2 -> {
            g2.translate(-width / 2.0, -layout.height() / 2.0);
            int term = 0;
            for (int i = 0; i < band.groups().size(); i++) {
                SheetLine.BandGroup group = band.groups().get(i);
                paintCaption(g2, group, layout.caption(i));
                for (TitledIcon titled : group.terms()) {
                    this.paintTerm(g2, titled, group.named(), layout.cell(term));
                    term++;
                }
            }
        }));
        this.writer.hoverEnds();
    }

    private TermBandLayout.Shape shapeOf(SheetLine.BandGroup group) {
        boolean labelled = group.terms().stream().anyMatch(term -> !term.icon().face().below().isEmpty());
        TermBandLayout.Stand stand = group.named() ? TermBandLayout.Stand.NAMED
                : labelled ? TermBandLayout.Stand.LABELLED : TermBandLayout.Stand.BARE;
        return new TermBandLayout.Shape(!group.caption().isEmpty(), group.parts(), stand, group.terms().stream()
                .map(term -> group.named() ? FaceLine.textWidth(this.writer.font(), term.title()) : 0).toList());
    }

    /** The caption with a hairline on from it, over a dim word where the group holds nothing. */
    private static void paintCaption(Graphics2D g2, SheetLine.BandGroup group, Rectangle box) {
        if (group.caption().isEmpty()) {
            return;
        }
        g2.setFont(Hud.CAPTION_FONT);
        FontMetrics metrics = g2.getFontMetrics();
        g2.setColor(Hud.TEXT_DIM);
        g2.drawString(group.caption(), box.x, metrics.getAscent());
        if (group.terms().isEmpty()) {
            g2.setColor(Hud.TEXT_DISABLED);
            g2.drawString(NONE, box.x, box.height + (TermIconPainter.ROW + metrics.getAscent() - metrics.getDescent()) / 2f);
        }
        float middle = Math.round(metrics.getAscent() * 0.65f) + 0.5f;
        g2.setColor(Hud.BORDER_DISABLED);
        g2.draw(new Line2D.Float(box.x + metrics.stringWidth(group.caption()) + CAPTION_GAP, middle, box.x + box.width, middle));
    }

    private void paintTerm(Graphics2D g2, TitledIcon term, boolean named, Rectangle box) {
        IconFace face = term.icon().face();
        Graphics2D cell = (Graphics2D) g2.create();
        cell.translate(box.x, box.y);
        this.renderer.paintFace(cell, face, box.height);
        if (named) {
            cell.setFont(this.writer.font());
            FontMetrics title = cell.getFontMetrics();
            cell.setColor(face.faded() ? Hud.TEXT_DISABLED : TermIconPainter.ink(face.tone()));
            cell.drawString(term.title(), box.height + TermBandLayout.TITLE_GAP,
                    (box.height + title.getAscent() - title.getDescent()) / 2f);
        }
        cell.dispose();
    }
}
