package td.ui.hud;

import org.junit.jupiter.api.Test;

import java.awt.Rectangle;

import static org.assertj.core.api.Assertions.assertThat;

class ColumnPlacementTest {

    private static final Rectangle SCREEN = new Rectangle(100, 0, 1000, 800);
    private static final int COLUMN = 200;

    @Test
    void theWindowGrowsToTheLeftByTheColumnSoTheRestStaysWhereItWas() {
        Rectangle window = new Rectangle(400, 50, 600, 500);

        Rectangle with = ColumnPlacement.without(window).fit(COLUMN, SCREEN).window();

        assertThat(with).isEqualTo(new Rectangle(200, 50, 800, 500));
    }

    @Test
    void theWindowStaysOnTheScreenAndKeepsRoomForTheBoardWhereThereIsSome() {
        Rectangle atTheLeftEdge = new Rectangle(110, 50, 600, 500);

        Rectangle with = ColumnPlacement.without(atTheLeftEdge).fit(COLUMN, SCREEN).window();

        assertThat(with).isEqualTo(new Rectangle(100, 50, 800, 500));
    }

    @Test
    void aWindowTooWideForTheScreenWithItsColumnTakesTheScreensWidth() {
        Rectangle wide = new Rectangle(150, 50, 900, 500);

        Rectangle with = ColumnPlacement.without(wide).fit(COLUMN, SCREEN).window();

        assertThat(with).isEqualTo(new Rectangle(100, 50, 1000, 500));
    }

    @Test
    void closingTheColumnTakesOffWhatOpeningItGaveWhereverTheWindowWasMovedMeanwhile() {
        for (Rectangle window : new Rectangle[] {new Rectangle(400, 50, 600, 500), new Rectangle(110, 50, 600, 500),
                new Rectangle(150, 50, 900, 500)}) {
            ColumnPlacement open = ColumnPlacement.without(window).fit(COLUMN, SCREEN);
            Rectangle moved = new Rectangle(open.window());
            moved.translate(0, 30);

            Rectangle closed = open.at(moved).fit(0, SCREEN).window();

            assertThat(closed).isEqualTo(new Rectangle(window.x, 80, window.width, window.height));
        }
    }
}
