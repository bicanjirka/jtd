package td.ui.hud;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import td.fixtures.EventDispatchThreadExtension;
import td.fixtures.FakeTower;
import td.fixtures.WorldFixtures;
import td.term.TermText;
import td.tower.ComposedTower;
import td.tower.upgrade.UpgradeTree;
import td.ui.control.HudButton;
import td.ui.render.InfoSheet;
import td.ui.render.SheetLine;
import td.ui.render.TowerSheet;
import td.ui.sheet.TowerSheetText;
import td.world.GameWorld;

import java.util.Arrays;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

@ExtendWith(EventDispatchThreadExtension.class)
class PanelTowerInfoTest {

    private final GameWorld world = WorldFixtures.newWorld();
    private final ComposedTower<FakeTower> tower = FakeTower.offering(this.world, 2, 3, UpgradeTree.none());
    private final PanelTowerInfo info = new PanelTowerInfo();

    private static InfoSheet sheet(String text) {
        return new InfoSheet(List.of(SheetLine.Sentence.of(TermText.of(text))));
    }

    @Test
    void theSelectedTowersSheetBuiltWithTheFrameReplacesItsStatus() {
        this.info.setTower(this.tower);

        this.info.showTowerSheet(new TowerSheet(this.tower.getX(), this.tower.getY(), sheet("Live")));

        assertThat(this.info.shownSheet()).isEqualTo(sheet("Live"));
    }

    @Test
    void aSheetBuiltForAnotherTowerLeavesTheSelectedTowersStatus() {
        this.info.setTower(this.tower);

        this.info.showTowerSheet(new TowerSheet(this.tower.getX() + 1, this.tower.getY(), sheet("Other")));

        assertThat(this.info.shownSheet()).isEqualTo(TowerSheetText.status(this.tower.inspect()));
    }

    @Test
    void theSellButtonSaysATowerNoWaveHasUsedSellsInFullAndStopsSayingItOnceOneHas() {
        this.info.setTower(this.tower);
        String fresh = this.sellButtonText();

        WorldFixtures.passAWave(this.world);
        this.info.setTower(this.tower);

        assertThat(fresh).isEqualTo("Sell for $" + this.tower.record().paid() + " (full price)");
        assertThat(this.sellButtonText()).isEqualTo("Sell for $" + this.tower.getSellPrice());
    }

    private String sellButtonText() {
        return Arrays.stream(this.info.getComponents()).filter(HudButton.class::isInstance).map(HudButton.class::cast)
                .map(HudButton::getText).filter(text -> text.startsWith("Sell")).findFirst().orElseThrow();
    }
}
