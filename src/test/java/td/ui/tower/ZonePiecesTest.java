package td.ui.tower;

import org.junit.jupiter.api.Test;
import td.ui.render.ZoneDraw;
import td.ui.render.ZoneLook;
import td.ui.render.ZonePatchDraw;
import td.ui.render.ZoneStandingDraw;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

class ZonePiecesTest {

    private static final int CELL = 32;

    private static ZoneDraw disc(float x, float y, float radiusCells) {
        return new ZoneDraw(x, y, radiusCells * CELL, 1f, 3f);
    }

    private static List<ZoneStandingDraw> on(ZoneDraw... discs) {
        return ZonePieces.on(new ZonePatchDraw(ZoneLook.BURNING, List.of(discs), List.of()), CELL);
    }

    private static boolean inside(ZoneStandingDraw piece, ZoneDraw disc) {
        return Math.hypot(piece.x() - disc.centerX(), piece.y() - disc.centerY()) < disc.radius();
    }

    @Test
    void piecesAreCappedByADiscsArea() {
        int onHalfACell = on(disc(0, 0, 0.5f)).size();
        int onOneCell = on(disc(0, 0, 1f)).size();
        int onThreeCells = on(disc(0, 0, 3f)).size();

        assertThat(onHalfACell).isLessThanOrEqualTo(2);
        assertThat(onOneCell).isLessThanOrEqualTo(3);
        assertThat(onThreeCells).isLessThanOrEqualTo(7).isGreaterThan(onHalfACell);
    }

    @Test
    void noPieceStandsWhereAnEarlierDiscCoversIt() {
        ZoneDraw first = disc(0, 0, 2f);
        ZoneDraw overlapping = disc(CELL * 2f, 0, 2f);

        List<ZoneStandingDraw> alone = on(first);
        List<ZoneStandingDraw> overlapped = on(first, overlapping);
        List<ZoneStandingDraw> doubled = on(first, first);

        assertThat(overlapped.stream().filter(piece -> inside(piece, first)).toList()).isEqualTo(alone);
        assertThat(overlapped).hasSizeGreaterThan(alone.size());
        assertThat(doubled).isEqualTo(alone);
    }
}
