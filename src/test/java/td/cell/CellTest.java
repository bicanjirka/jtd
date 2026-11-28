package td.cell;

import org.junit.jupiter.api.Test;
import td.fixtures.TowerFixtures;
import td.fixtures.WorldFixtures;
import td.tower.Tower;
import td.tower.TowerFactory;
import td.world.GameWorld;

import static org.assertj.core.api.Assertions.assertThat;

class CellTest {

    private final GameWorld context = WorldFixtures.newWorld();

    @Test
    void startsBuildableAndEmpty() {
        Cell cell = new Cell(0, 0);

        assertThat(cell.buildable()).isTrue();
        assertThat(cell.hasTower()).isFalse();
        assertThat(cell.tower()).isEmpty();
    }

    @Test
    void setTowerOccupiesTheCellAndMakesItUnbuildable() {
        Cell cell = new Cell(0, 0);
        Tower tower = TowerFixtures.tower(TowerFactory.Type.SNIPER, this.context, 0, 0);

        cell.setTower(tower);

        assertThat(cell.hasTower()).isTrue();
        assertThat(cell.tower()).containsSame(tower);
        assertThat(cell.buildable()).isFalse();
    }

    @Test
    void setTowerOnAnAlreadyOccupiedCellIsIgnored() {
        Cell cell = new Cell(0, 0);
        Tower first = TowerFixtures.tower(TowerFactory.Type.SNIPER, this.context, 0, 0);
        Tower second = TowerFixtures.tower(TowerFactory.Type.SPLASH, this.context, 0, 0);

        cell.setTower(first);
        cell.setTower(second);

        assertThat(cell.tower()).containsSame(first);
    }

    @Test
    void unSetTowerClearsTheCellAndMakesItBuildableAgain() {
        Cell cell = new Cell(0, 0);
        cell.setTower(TowerFixtures.tower(TowerFactory.Type.SNIPER, this.context, 0, 0));

        cell.unSetTower();

        assertThat(cell.hasTower()).isFalse();
        assertThat(cell.tower()).isEmpty();
        assertThat(cell.buildable()).isTrue();
    }

    @Test
    void enableTogglesBuildability() {
        Cell cell = new Cell(0, 0);

        cell.setBuildable(false);
        assertThat(cell.buildable()).isFalse();

        cell.setBuildable(true);
        assertThat(cell.buildable()).isTrue();
    }
}
