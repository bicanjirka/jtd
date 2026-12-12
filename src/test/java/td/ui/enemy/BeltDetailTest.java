package td.ui.enemy;

import org.junit.jupiter.api.Test;
import td.ui.paint.SymbolSize;
import td.ui.render.BeltSign;
import td.ui.render.MarkerLook;

import static org.assertj.core.api.Assertions.assertThat;

class BeltDetailTest {

    @Test
    void belowTheSymbolsZoomTheBeltIsBeadsButFocusedSignsStaySymbols() {
        BeltSign focused = new BeltSign(MarkerLook.TOLL, 1, true, false, 1f, 0f);
        BeltSign other = new BeltSign(MarkerLook.SUNDERED, 1, false, true, 1f, 0f);
        double below = SymbolSize.FULL_DETAIL_FROM_ZOOM * 0.9;

        BeltDetail crowded = BeltDetail.at(below, false);
        BeltDetail near = BeltDetail.at(SymbolSize.FULL_DETAIL_FROM_ZOOM, false);
        BeltDetail inspected = BeltDetail.at(below, true);

        assertThat(crowded.asBead(other)).isTrue();
        assertThat(crowded.asBead(focused)).isFalse();
        assertThat(near.asBead(other)).isFalse();
        assertThat(inspected.asBead(other)).isFalse();
    }
}
