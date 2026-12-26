package td;

import td.board.BoardGeometry;
import td.dev.DevControls;
import td.tower.Tower;
import td.util.ThreadConfined;
import td.world.GameWorld;

import java.util.function.Consumer;

/**
 * Has the selected tower start over: sells it and builds a fresh one of its type on its cell, through the same input path a
 * player uses, then selects that one.
 */
@ThreadConfined(value = ThreadConfined.Owner.EVENT_DISPATCH_THREAD)
final class TowerRebuilder {

    private final GameEngine engine;
    private final DevControls devControls;
    private final Runnable unSelectTower;
    private final Consumer<Tower> selectTower;
    private final Consumer<String> says;

    /** @param says shows what was done, or why nothing was */
    TowerRebuilder(GameEngine engine, DevControls devControls, Runnable unSelectTower, Consumer<Tower> selectTower,
            Consumer<String> says) {
        this.engine = engine;
        this.devControls = devControls;
        this.unSelectTower = unSelectTower;
        this.selectTower = selectTower;
        this.says = says;
    }

    void rebuildSelected() {
        this.devControls.selectedTower().ifPresentOrElse(this::rebuild, () -> this.says.accept("Select a tower first"));
    }

    private void rebuild(Tower tower) {
        GameWorld world = this.engine.getGameWorld();
        BoardGeometry board = world.getBoard();
        int scale = board.scale();
        int boardX = board.cellX(tower.getX()) * scale + scale / 2;
        int boardY = board.cellY(tower.getY()) * scale + scale / 2;
        this.unSelectTower.run();
        world.towers().sell(tower);
        this.engine.startPlacing(tower.getType(), 0f);
        this.engine.mouseClicked(boardX, boardY).ifPresent(this.selectTower);
        this.says.accept("Rebuilt fresh: upgrades and XP reset");
    }
}
