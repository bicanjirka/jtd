package td.ui.sheet;

import td.term.TermText;
import td.ui.control.PaintedIcon;
import td.ui.enemy.RankBadgeArt;
import td.ui.paint.Hud;
import td.ui.paint.TermIconPainter;
import td.ui.render.SheetLine;

import java.awt.Color;
import java.awt.Font;
import java.awt.Graphics2D;
import java.util.List;
import java.util.Optional;

/** Writes the lines that head a sheet: whose it is, in bold after its picture, and a value at the right edge. */
final class HeadingRows {

    private static final int BODY_BOX = 13;
    private static final float BODY_SIZE = 5f;
    private static final int SUBJECT_WIDTH = 26;
    private static final int SUBJECT_HEIGHT = 22;
    private static final float TOWER_SIZE = 11.5f;
    private static final float ENEMY_SIZE = 10.5f;
    /** A title's icon stands on its baseline; the mark hangs below, into the descent, to line up with the name. */
    private static final double SUBJECT_DROP = 2;
    private static final Font FIGURE_FONT = Hud.font(Font.BOLD, Hud.TITLE);
    /** Between a figure's face and its number. */
    private static final int FIGURE_GAP = 5;
    private static final int UNIT_GAP = 3;
    private static final int BADGE_BOX = 11;
    private static final float BADGE_SIZE = 4.5f;

    private final SheetDocumentWriter writer;
    private final SheetMarks marks;
    private final GlyphPainter renderer;

    HeadingRows(SheetDocumentWriter writer, SheetMarks marks, GlyphPainter renderer) {
        this.writer = writer;
        this.marks = marks;
        this.renderer = renderer;
    }

    void heading(SheetLine.Heading heading) {
        switch (heading) {
            case SheetLine.EnemyHeader header -> this.enemy(header);
            case SheetLine.TowerHeader header -> this.tower(header);
            case SheetLine.Title title -> this.title(title);
            case SheetLine.StatTitle title -> this.stat(title);
            case SheetLine.IconTitle title -> this.icon(title);
            case SheetLine.KeyFigures figures -> this.figures(figures);
        }
    }

    private void enemy(SheetLine.EnemyHeader header) {
        this.writer.icon(new PaintedIcon(SUBJECT_WIDTH, SUBJECT_HEIGHT, g2 -> {
            g2.translate(0, SUBJECT_DROP);
            this.renderer.paintEnemyGlyph(g2, header.body(), ENEMY_SIZE);
        }));
        this.writer.title(" " + header.name());
        this.writer.text("\t");
        Optional<Color> badgeColor = RankBadgeArt.color(header.badge());
        this.writer.hovering(new HoverRun.MentionRun(new TermText.Mention(header.rank(), Optional.empty())));
        badgeColor.ifPresent(_ -> this.writer.icon(new PaintedIcon(BADGE_BOX, BADGE_BOX,
                g2 -> this.renderer.paintRankBadge(g2, header.badge(), BADGE_SIZE))));
        this.writer.small(" " + header.rank().title(), badgeColor.orElse(Hud.TEXT_PROSE));
        this.writer.hoverEnds();
    }

    private void tower(SheetLine.TowerHeader header) {
        this.writer.icon(new PaintedIcon(SUBJECT_WIDTH, SUBJECT_HEIGHT, g2 -> {
            g2.translate(0, SUBJECT_DROP);
            this.renderer.paintTowerGlyph(g2, header.body(), TOWER_SIZE);
        }));
        this.writer.title(" " + header.name());
        this.value(header.price());
        if (!header.tier().isEmpty()) {
            this.writer.text("\t");
            this.writer.small(header.tier(), Hud.TEXT_PROSE);
        }
    }

    private void title(SheetLine.Title title) {
        this.writer.icon(new PaintedIcon(BODY_BOX, BODY_BOX,
                g2 -> this.renderer.paintRowGlyph(g2, title.glyph(), Optional.of(title.tone()), BODY_SIZE)));
        this.nameAndValue(title.name(), title.value());
    }

    /** A stat hover's head: its mark and its full name. */
    private void stat(SheetLine.StatTitle title) {
        this.marks.mark(title.glyph(), title.tone(), title.face());
        this.writer.bold(" " + title.name());
    }

    /** The face and name as one icon, and the value as another after a tab. */
    private void icon(SheetLine.IconTitle title) {
        Font nameFont = this.writer.font().deriveFont(Font.BOLD);
        int width = FaceLine.widthOf(nameFont, title.name());
        this.writer.icon(new PaintedIcon(width, TermIconPainter.ROW, g2 -> {
            g2.translate(-width / 2.0, -TermIconPainter.ROW / 2.0);
            FaceLine.paint(g2, title.face(), title.name(), nameFont, TermIconPainter.ink(title.tone()));
        }));
        if (!title.value().isEmpty()) {
            Font valueFont = this.writer.font();
            int valueWidth = FaceLine.textWidth(valueFont, title.value());
            this.writer.text("\t");
            this.writer.icon(new PaintedIcon(valueWidth, TermIconPainter.ROW, g2 -> {
                g2.translate(-valueWidth / 2.0, -TermIconPainter.ROW / 2.0);
                FaceLine.paintText(g2, title.value(), valueFont, Hud.FOREGROUND, 0);
            }));
        }
    }

    /** One embedded icon as wide as the pane: each figure's face, its number in the size of a title, its unit small. */
    private void figures(SheetLine.KeyFigures figures) {
        int width = this.writer.width();
        List<Integer> widths = figures.figures().stream().map(figure -> TermIconPainter.ROW + FIGURE_GAP
                + FaceLine.textWidth(FIGURE_FONT, figure.value()) + unitWidth(figure.unit())).toList();
        KeyFigureLayout layout = KeyFigureLayout.of(widths, width);
        this.writer.hovering(new HoverRun.KeyFiguresRun(figures, layout));
        this.writer.icon(new PaintedIcon(width, TermIconPainter.ROW, g2 -> {
            g2.translate(-width / 2.0, -TermIconPainter.ROW / 2.0);
            for (int i = 0; i < figures.figures().size(); i++) {
                SheetLine.KeyFigure figure = figures.figures().get(i);
                Graphics2D cell = (Graphics2D) g2.create();
                cell.translate(layout.cell(i).x, 0);
                this.renderer.paintFace(cell, figure.icon().face(), TermIconPainter.ROW);
                int number = TermIconPainter.ROW + FIGURE_GAP;
                FaceLine.paintText(cell, figure.value(), FIGURE_FONT, Hud.FOREGROUND, number);
                FaceLine.paintText(cell, figure.unit(), Hud.CAPTION_FONT, Hud.TEXT_GLOSS,
                        number + FaceLine.textWidth(FIGURE_FONT, figure.value()) + UNIT_GAP);
                cell.dispose();
            }
        }));
        this.writer.hoverEnds();
    }

    private static int unitWidth(String unit) {
        return unit.isEmpty() ? 0 : UNIT_GAP + FaceLine.textWidth(Hud.CAPTION_FONT, unit);
    }

    private void nameAndValue(String name, String value) {
        this.writer.bold(" " + name);
        this.value(value);
    }

    private void value(String value) {
        if (!value.isEmpty()) {
            this.writer.text("\t" + value, Hud.FOREGROUND);
        }
    }
}
