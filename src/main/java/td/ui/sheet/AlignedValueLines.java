package td.ui.sheet;

import td.ui.render.SheetLine;

/** Which lines of a sheet put a value against the right edge, so a tooltip cut to its text leaves room for it. */
final class AlignedValueLines {

    private AlignedValueLines() {
    }

    /** Whether {@code line} puts a value against the right edge, where a width cut to the text would butt it on its label. */
    static boolean alignsAValue(SheetLine line) {
        return switch (line) {
            case SheetLine.EnemyHeader header -> true;
            case SheetLine.TowerHeader header -> !header.value().isEmpty();
            case SheetLine.Title title -> !title.value().isEmpty();
            case SheetLine.IconTitle title -> !title.value().isEmpty();
            case SheetLine.Row row -> !row.value().isEmpty();
            case SheetLine.KeyFigures figures -> false;
            case SheetLine.HealthBar bar -> false;
            case SheetLine.StatTitle title -> false;
            case SheetLine.Prose prose -> false;
            case SheetLine.IconRow row -> false;
            case SheetLine.TermGroup group -> false;
            case SheetLine.AbilityRow ability -> false;
            case SheetLine.FillRow fill -> false;
            case SheetLine.CastRow cast -> false;
            case SheetLine.CountRow count -> false;
            case SheetLine.MagazineRow magazine -> false;
            case SheetLine.Sentence sentence -> false;
            case SheetLine.Divider divider -> false;
            case SheetLine.Gap gap -> false;
        };
    }
}
