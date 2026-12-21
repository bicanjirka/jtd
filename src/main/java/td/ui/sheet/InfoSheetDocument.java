package td.ui.sheet;

import td.ui.render.InfoSheet;
import td.ui.render.SheetLine;

import javax.swing.text.StyledDocument;

import java.awt.FontMetrics;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

/**
 * Lays an {@link InfoSheet} out as a styled document: one paragraph per line, written by the line's family of rows.
 * On a pane wide enough, a run of stat rows with no meaning after them takes two columns, filled down the left one
 * first, so a tall sheet leaves the room under it free.
 */
final class InfoSheetDocument {

    /** The least text width that splits a run of stat rows into two columns; a tooltip is narrower. */
    static final int TWO_COLUMN_WIDTH = 360;

    private final SheetDocumentWriter writer;
    private final HeadingRows headings;
    private final StatRows stats;
    private final HealthRows health;
    private final TermRows terms;
    private final AbilityRows abilities;
    private final boolean wide;

    private InfoSheetDocument(SheetDocumentWriter writer, GlyphPainter renderer, boolean wide,
            Optional<MagazineShift> shift) {
        SheetMarks marks = new SheetMarks(writer, renderer);
        this.writer = writer;
        this.headings = new HeadingRows(writer, marks, renderer);
        this.stats = new StatRows(writer, marks);
        this.health = new HealthRows(writer, marks);
        this.terms = new TermRows(writer, marks, renderer);
        this.abilities = new AbilityRows(writer, renderer, shift);
        this.wide = wide;
    }

    /**
     * @param width   the text width, where values align
     * @param metrics the pane's font, to size the health bar beside its value
     * @param shift   the move its magazine's row is making after a firing, if it is making one
     */
    static StyledDocument of(InfoSheet sheet, GlyphPainter renderer, int width, FontMetrics metrics,
            Optional<MagazineShift> shift) {
        SheetDocumentWriter writer = new SheetDocumentWriter(width, metrics);
        InfoSheetDocument document = new InfoSheetDocument(writer, renderer, width >= TWO_COLUMN_WIDTH, shift);
        List<SheetLine> lines = sheet.lines();
        int i = 0;
        while (i < lines.size()) {
            Run run = document.twoColumnRunAt(lines, i);
            if (run.rows().size() < 2) {
                document.append(lines.get(i));
                i++;
                continue;
            }
            document.columns(run.rows());
            i = run.end();
        }
        return writer.finish();
    }

    /** The stat rows of a run, and the index of the line after its last row. */
    private record Run(List<SheetLine.Row> rows, int end) {
    }

    /**
     * The run of stat rows from {@code start} on, across the gaps between them, that takes two columns: none on a
     * narrow pane or from a gap, which sets the run apart from what is above it, and it stops at a row that says what it means after its value.
     */
    private Run twoColumnRunAt(List<SheetLine> lines, int start) {
        List<SheetLine.Row> rows = new ArrayList<>();
        int end = start;
        if (!this.wide) {
            return new Run(rows, end);
        }
        for (int i = start; i < lines.size(); i++) {
            boolean goesOn = switch (lines.get(i)) {
                case SheetLine.Row row when row.meaning().isEmpty() -> {
                    rows.add(row);
                    end = i + 1;
                    yield true;
                }
                case SheetLine.Gap gap -> !rows.isEmpty();
                case SheetLine.Row _, SheetLine.EnemyHeader _, SheetLine.TowerHeader _, SheetLine.Title _,
                     SheetLine.HealthBar _, SheetLine.StatTitle _, SheetLine.Prose _, SheetLine.IconRow _,
                     SheetLine.AbilityRow _, SheetLine.FillRow _, SheetLine.CastRow _, SheetLine.CountRow _, SheetLine.MagazineRow _,
                     SheetLine.IconTitle _,
                     SheetLine.Sentence _, SheetLine.Divider _ -> false;
            };
            if (!goesOn) {
                break;
            }
        }
        return new Run(rows, end);
    }

    /** {@code rows} in two columns, the left one the longer, each line a paragraph with the columns' tab stops. */
    private void columns(List<SheetLine.Row> rows) {
        int left = (rows.size() + 1) / 2;
        for (int i = 0; i < left; i++) {
            int start = this.writer.position();
            this.stats.row(rows.get(i));
            if (left + i < rows.size()) {
                this.writer.text("\t");
                this.stats.row(rows.get(left + i));
            }
            this.writer.endColumnsLine(start);
        }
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
