package td.ui.sheet;

import org.junit.jupiter.api.Test;
import td.ui.paint.TermIconPainter;
import td.ui.render.SheetLine.BandGroup;
import td.ui.sheet.TermBandLayout.Shape;
import td.ui.sheet.TermBandLayout.Stand;

import java.awt.Rectangle;
import java.util.Collections;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

class TermBandLayoutTest {

    private static final int TWO_WIDE = 2 * TermBandLayout.LEAST_COLUMN + TermBandLayout.COLUMN_GAP;
    private static final int WIDE = 3 * TWO_WIDE;
    private static final int SHORT = 20;
    private static final int LONG = TermBandLayout.LEAST_COLUMN;

    private static Shape named(int parts, Integer... titles) {
        return new Shape(true, parts, Stand.NAMED, List.of(titles));
    }

    private static Shape bare(int parts, int count) {
        return new Shape(true, parts, Stand.BARE, Collections.nCopies(count, 0));
    }

    @Test
    void aTitleTooLongForItsColumnTakesAWholeLineAndTheNextStartsBelow() {
        TermBandLayout layout = TermBandLayout.of(List.of(named(BandGroup.PARTS, SHORT, LONG, SHORT, SHORT)), TWO_WIDE);

        assertThat(layout.cell(1).x).isZero();
        assertThat(layout.cell(1).width).isEqualTo(TWO_WIDE);
        assertThat(layout.cell(1).y).isGreaterThan(layout.cell(0).y);
        assertThat(layout.cell(2).y).isGreaterThan(layout.cell(1).y);
        assertThat(layout.cell(3).y).isEqualTo(layout.cell(2).y);
    }

    @Test
    void theTermsOfAGroupStayInItsPartAndThePointerFindsThemThere() {
        TermBandLayout layout = TermBandLayout.of(List.of(bare(1, 20), bare(2, 3)), WIDE);
        Rectangle first = layout.caption(0);
        Rectangle second = layout.caption(1);

        assertThat(layout.cells().subList(0, 20)).allMatch(cell -> cell.x >= first.x && cell.getMaxX() <= first.getMaxX());
        assertThat(layout.cells().subList(20, 23)).allMatch(cell -> cell.x >= second.x && cell.getMaxX() <= WIDE);
        assertThat(layout.termAt(layout.cell(21).x + 1, layout.cell(21).y + 1)).hasValue(21);
        assertThat(layout.termAt(second.x + 1, second.y + 1)).isEmpty();
        assertThat(second.getMaxX()).isEqualTo(WIDE);
    }

    @Test
    void aGroupThatHoldsNothingKeepsTheRoomOfOneLine() {
        assertThat(TermBandLayout.of(List.of(bare(1, 0), bare(2, 0)), WIDE).height())
                .isEqualTo(TermBandLayout.of(List.of(bare(1, 1), bare(2, 2)), WIDE).height())
                .isEqualTo(TermBandLayout.CAPTION + TermIconPainter.ROW);
    }
}
