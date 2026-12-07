package td.ui.sheet;

import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

class SlotRowLayoutTest {

    private final SlotRowLayout layout = new SlotRowLayout(20, 4, 10);

    @Test
    void aPointOnASlotFindsThatSlot() {
        assertThat(this.layout.slotAt(2 * 24 + 5, 10, 10)).hasValue(2);
    }

    @Test
    void aPointInTheGapBetweenSlotsOrPastTheLastFindsNone() {
        assertThat(this.layout.slotAt(22, 10, 10)).isEmpty();
        assertThat(this.layout.slotAt(3 * 24 + 5, 10, 3)).isEmpty();
        assertThat(this.layout.slotAt(5, 20, 10)).isEmpty();
    }

    @Test
    void theNextShellsBoxSitsAMarginPastTheLastSlotAndOnlyItFindsTheNextShell() {
        int afterLast = 3 * 24 - 4;

        assertThat(this.layout.onNext(afterLast + 10 + 5, 10, 3)).isTrue();
        assertThat(this.layout.onNext(afterLast + 5, 10, 3)).isFalse();
        assertThat(this.layout.onNext(afterLast + 10 + 20, 10, 3)).isFalse();
        assertThat(this.layout.slotAt(afterLast + 10 + 5, 10, 3)).isEmpty();
    }
}
