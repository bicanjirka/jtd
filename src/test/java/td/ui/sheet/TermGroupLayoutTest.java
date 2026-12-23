package td.ui.sheet;

import org.junit.jupiter.api.Test;
import td.ui.paint.TermIconPainter;

import java.awt.Point;
import java.awt.Rectangle;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

class TermGroupLayoutTest {

    private static final int TWO_WIDE = 2 * TermGroupLayout.LEAST_COLUMN + TermGroupLayout.COLUMN_GAP;
    private static final int SHORT = 20;
    private static final int LONG = TermGroupLayout.LEAST_COLUMN;

    @Test
    void aTitleTooLongForItsColumnTakesAWholeLineAndTheNextStartsBelow() {
        TermGroupLayout layout = TermGroupLayout.of(List.of(SHORT, LONG, SHORT, SHORT), TWO_WIDE);

        assertThat(layout.cell(1).x).isZero();
        assertThat(layout.cell(1).width).isEqualTo(TWO_WIDE);
        assertThat(layout.cell(1).y).isGreaterThan(layout.cell(0).y);
        assertThat(layout.cell(2).y).isGreaterThan(layout.cell(1).y);
        assertThat(layout.cell(3).y).isEqualTo(layout.cell(2).y);
    }

    @Test
    void aPointOnATermsTitleHitsItAndOnTheCaptionNone() {
        TermGroupLayout layout = TermGroupLayout.of(List.of(SHORT, SHORT, SHORT), TWO_WIDE);
        Rectangle second = layout.cell(1);
        Point title = new Point(second.x + TermIconPainter.GROUP + TermGroupLayout.TITLE_GAP + 1, second.y + 2);

        assertThat(layout.termAt(title.x, title.y)).hasValue(1);
        assertThat(layout.termAt(title.x, TermGroupLayout.CAPTION - 1)).isEmpty();
    }
}
