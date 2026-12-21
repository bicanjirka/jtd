package td.ui.sheet;

import td.ui.render.SheetLine;
import td.ui.sheet.InfoSheetDocument.Block;

import java.util.Optional;

/** Writes a block of a sheet, one line or one line of two columns, through the family of rows that line belongs to. */
final class SheetBlockWriter {

    private final SheetDocumentWriter writer;
    private final HeadingRows headings;
    private final StatRows stats;
    private final HealthRows health;
    private final TermRows terms;
    private final AbilityRows abilities;

    SheetBlockWriter(SheetDocumentWriter writer, GlyphPainter renderer, Optional<MagazineShift> shift) {
        SheetMarks marks = new SheetMarks(writer, renderer);
        this.writer = writer;
        this.headings = new HeadingRows(writer, marks, renderer);
        this.stats = new StatRows(writer, marks);
        this.health = new HealthRows(writer, marks);
        this.terms = new TermRows(writer, marks, renderer);
        this.abilities = new AbilityRows(writer, renderer, shift);
    }

    /** Writes {@code block} where its writer stands. */
    void write(Block block) {
        switch (block) {
            case Block.Line line -> this.append(line.line());
            case Block.Columns columns -> this.columns(columns);
        }
    }

    /** One line of two columns, a paragraph with the columns' tab stops. */
    private void columns(Block.Columns line) {
        int start = this.writer.position();
        this.stats.row(line.left());
        line.right().ifPresent(right -> {
            this.writer.text("\t");
            this.stats.row(right);
        });
        this.writer.endColumnsLine(start);
    }

    private void append(SheetLine line) {
        switch (line) {
            case SheetLine.EnemyHeader header -> this.headings.enemy(header);
            case SheetLine.TowerHeader header -> this.headings.tower(header);
            case SheetLine.Title title -> this.headings.title(title);
            case SheetLine.StatTitle title -> this.headings.stat(title);
            case SheetLine.IconTitle title -> this.headings.icon(title);
            case SheetLine.HealthBar bar -> this.health.bar(bar);
            case SheetLine.Row row -> this.stats.row(row);
            case SheetLine.Prose prose -> this.terms.prose(prose);
            case SheetLine.Sentence sentence -> this.terms.sentence(sentence);
            case SheetLine.IconRow row -> this.terms.icons(row);
            case SheetLine.AbilityRow ability -> this.abilities.ability(ability);
            case SheetLine.FillRow fill -> this.abilities.fill(fill);
            case SheetLine.CastRow cast -> this.abilities.cast(cast);
            case SheetLine.CountRow count -> this.abilities.count(count);
            case SheetLine.MagazineRow magazine -> this.abilities.magazine(magazine);
            case SheetLine.Divider divider -> {
                this.writer.rule();
                return;
            }
            case SheetLine.Gap gap -> {
                this.writer.gap();
                return;
            }
        }
        this.writer.endLine();
    }
}
