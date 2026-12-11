package td.ui.sheet;

import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

class GaugeColumnTest {

    @Test
    void theColumnStartsWhereARightColumnOfStatRowsStartsAndRunsToTheLinesEnd() {
        GaugeColumn column = GaugeColumn.of(400);

        assertThat(column.left()).isEqualTo(200 + SheetDocumentWriter.COLUMN_GAP / 2);
        assertThat(column.left() + column.width()).isEqualTo(400);
    }

    @Test
    void cellsAreAsWideAsTheyMayBeUnlessThatManyWouldNotFitWhenTheyShareTheColumn() {
        GaugeColumn column = new GaugeColumn(0, 100);

        assertThat(column.cell(3)).isEqualTo(GaugeColumn.CELL_MOST);
        assertThat(column.cell(10)).isEqualTo(10);
        assertThat(column.cell(10) * 10).isLessThanOrEqualTo(column.width());
    }

    @Test
    void aBarIsItsShareOfTheColumn() {
        GaugeColumn column = new GaugeColumn(0, 100);

        assertThat(column.bar(0.25f)).isEqualTo(25);
        assertThat(column.bar(2f)).isEqualTo(100);
    }
}
