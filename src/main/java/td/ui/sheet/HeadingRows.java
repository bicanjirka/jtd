package td.ui.sheet;

import td.term.TermText;
import td.ui.control.PaintedIcon;
import td.ui.enemy.RankBadgeArt;
import td.ui.paint.Hud;
import td.ui.paint.TermIconPainter;
import td.ui.render.SheetLine;

import java.awt.Color;
import java.awt.Font;
import java.util.Optional;

/** Writes the lines that head a sheet: whose it is, in bold after its picture, and a value at the right edge. */
final class HeadingRows {

    private static final int BODY_BOX = 13;
    private static final float BODY_SIZE = 5f;
    private static final int TOWER_WIDTH = 21;
    private static final int TOWER_HEIGHT = 18;
    private static final float TOWER_SIZE = 8.6f;
    /** A title's icon stands on its baseline; the mark hangs below, into the descent, to line up with the name. */
    private static final double TOWER_DROP = 3;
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

    void enemy(SheetLine.EnemyHeader header) {
        this.writer.icon(new PaintedIcon(BODY_BOX, BODY_BOX,
                g2 -> this.renderer.paintEnemyGlyph(g2, header.body(), BODY_SIZE)));
        this.writer.bold(" " + header.name() + "\t");
        Optional<Color> badgeColor = RankBadgeArt.color(header.badge());
        this.writer.hovering(new HoverRun.MentionRun(new TermText.Mention(header.rank(), Optional.empty())));
        badgeColor.ifPresent(_ -> this.writer.icon(new PaintedIcon(BADGE_BOX, BADGE_BOX,
                g2 -> this.renderer.paintRankBadge(g2, header.badge(), BADGE_SIZE))));
        this.writer.small(" " + header.rank().title(), badgeColor.orElse(Hud.TEXT_PROSE));
        this.writer.hoverEnds();
    }

    void tower(SheetLine.TowerHeader header) {
        this.writer.icon(new PaintedIcon(TOWER_WIDTH, TOWER_HEIGHT, g2 -> {
            g2.translate(0, TOWER_DROP);
            this.renderer.paintTowerGlyph(g2, header.body(), TOWER_SIZE);
        }));
        this.writer.title(" " + header.name());
        this.value(header.value());
    }

    void title(SheetLine.Title title) {
        this.writer.icon(new PaintedIcon(BODY_BOX, BODY_BOX,
                g2 -> this.renderer.paintRowGlyph(g2, title.glyph(), Optional.of(title.tone()), BODY_SIZE)));
        this.nameAndValue(title.name(), title.value());
    }

    /** A stat hover's head: its mark and its full name. */
    void stat(SheetLine.StatTitle title) {
        this.marks.mark(title.glyph(), title.tone(), title.face());
        this.writer.bold(" " + title.name());
    }

    /** The face and name as one icon, and the value as another after a tab. */
    void icon(SheetLine.IconTitle title) {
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
