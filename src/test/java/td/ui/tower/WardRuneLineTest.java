package td.ui.tower;

import org.junit.jupiter.api.Test;
import td.ui.render.ZoneDraw;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

class WardRuneLineTest {

    private static final float RADIUS = 10f;

    private static ZoneDraw ward(float x, float y, float radius) {
        return new ZoneDraw(x, y, radius, 1f, 0f);
    }

    @Test
    void theLineRunsRoundTheWardsThatStandNowWhateverStoodBefore() {
        List<ZoneDraw> before = List.of(ward(0, 0, RADIUS), ward(RADIUS, 0, RADIUS));
        List<List<ZoneDraw>> after = List.of(
                List.of(ward(0, 0, RADIUS)),
                List.of(ward(0, 0, RADIUS), ward(RADIUS, 0, RADIUS), ward(0, RADIUS, RADIUS)),
                List.of(ward(0, 0, RADIUS), ward(RADIUS * 3, 0, RADIUS)),
                List.of(ward(0, 0, RADIUS), ward(RADIUS, 0, RADIUS * 2)),
                List.of());

        assertThat(after).allSatisfy(now -> {
            WardRuneLine line = new WardRuneLine();
            line.round(before);

            assertThat(line.round(now)).isEqualTo(ZoneOutlineTracer.trace(now));
        });
    }
}
