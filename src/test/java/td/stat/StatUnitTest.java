package td.stat;

import org.junit.jupiter.api.Test;
import td.damage.DamageUnits;
import td.util.TickRate;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.within;

class StatUnitTest {

    private static final float CELL_PIXELS = 40f;

    @Test
    void aCountOfExactlyOneReadsInTheSingularEitherSign() {
        assertThat(StatUnit.STACKS.word(1f)).isEqualTo("stack");
        assertThat(StatUnit.CELLS.word(-1f)).isEqualTo("cell");
        assertThat(StatUnit.STACKS.word(2f)).isEqualTo("stacks");
        assertThat(StatUnit.CELLS.word(0.5f)).isEqualTo("cells");
    }

    @Test
    void aStoredTickCountReadsInSeconds() {
        float shown = StatUnit.TICKS.shown(3f * TickRate.TICKS_PER_SECOND, CELL_PIXELS);

        assertThat(shown).isCloseTo(3f, within(1e-4f));
    }

    @Test
    void healthATickReadsInPointsASecond() {
        float shown = StatUnit.HP_PER_SECOND.shown(2f * DamageUnits.PER_POINT, CELL_PIXELS);

        assertThat(shown).isCloseTo(2f * TickRate.TICKS_PER_SECOND, within(1e-3f));
    }

    @Test
    void pixelsATickReadInCellsASecond() {
        float shown = StatUnit.PIXELS_PER_TICK.shown(CELL_PIXELS / 4f, CELL_PIXELS);

        assertThat(shown).isCloseTo(TickRate.TICKS_PER_SECOND / 4f, within(1e-3f));
    }
}
