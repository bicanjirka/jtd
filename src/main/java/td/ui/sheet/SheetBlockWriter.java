package td.ui.sheet;

import td.ui.render.SheetLine;
import td.ui.sheet.SheetBlocks.Block;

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
            case Block.Glossed glossed -> this.glossed(glossed);
            case Block.Columns columns -> this.columns(columns);
        }
    }

    /** A stat row whose value and gloss stand in the columns its run shares. */
    private void glossed(Block.Glossed line) {
        int start = this.writer.position();
        this.stats.glossed(line.row());
        this.writer.endGlossedLine(start, line.gloss());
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
            case SheetLine.Heading heading -> this.headings.heading(heading);
            case SheetLine.HealthBar bar -> this.health.bar(bar);
            case SheetLine.Row row -> this.stats.row(row);
            case SheetLine.Prose prose -> this.terms.prose(prose);
            case SheetLine.Sentence sentence -> this.terms.sentence(sentence);
            case SheetLine.IconRow row -> this.terms.icons(row);
            case SheetLine.TermGroup group -> this.terms.group(group);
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
