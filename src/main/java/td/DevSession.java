package td;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import td.board.BoardGeometry;
import td.dev.DevControls;
import td.save.GameSave;
import td.save.GameSaveText;
import td.tower.Tower;
import td.ui.hud.PanelDev;
import td.util.ThreadConfined;
import td.world.GameWorld;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Optional;
import java.util.function.Consumer;

/**
 * What the dev panel's game commands do: skipping and jumping waves, saving and loading the level's one saved
 * game, and rebuilding the selected tower. Each answers on the panel. Opening the panel and stepping the loop
 * are the window's.
 */
@ThreadConfined(value = ThreadConfined.Owner.EVENT_DISPATCH_THREAD)
final class DevSession {

    private static final Logger LOG = LoggerFactory.getLogger(DevSession.class);
    private static final String SAVE_DIRECTORY = "saves";

    private final GameEngine engine;
    private final DevControls devControls;
    private final PanelDev panel;
    private final Runnable unSelectTower;
    private final Consumer<Tower> selectTower;
    private final Consumer<GameSave> restore;

    /**
     * @param restore puts a read save in play; it tears the level down, so it is the window's, which owns the loop
     */
    DevSession(GameEngine engine, DevControls devControls, PanelDev panel, Runnable unSelectTower,
            Consumer<Tower> selectTower, Consumer<GameSave> restore) {
        this.engine = engine;
        this.devControls = devControls;
        this.panel = panel;
        this.unSelectTower = unSelectTower;
        this.selectTower = selectTower;
        this.restore = restore;
    }

    void skipWave() {
        this.engine.requestSkipWave();
    }

    void jumpToWave(int number) {
        int next = this.engine.requestJumpToWave(number);
        this.panel.showMessage(next == 0 ? "No level in play" : "Wave " + next + " is next");
    }

    /** Between waves, the board as it is; during a wave, the wave as it was sent. */
    void save(String levelName) {
        Optional<GameSave> board = this.engine.save();
        board.or(this.engine::checkpoint).ifPresentOrElse(save -> this.write(levelName, save, board.isPresent()),
                () -> this.panel.showMessage("No level in play"));
    }

    private void write(String levelName, GameSave save, boolean ofTheBoard) {
        Path file = saveFile(levelName);
        try {
            Files.createDirectories(file.getParent());
            Files.writeString(file, GameSaveText.write(save));
            int wave = save.nextWave();
            this.panel.showMessage((ofTheBoard ? "Saved the board before wave " + wave
                    : "Saved wave " + wave + " as it was sent") + " to " + file);
        } catch (IOException e) {
            LOG.warn("Could not save the game to {}", file, e);
            this.panel.showMessage("Could not save: " + e.getMessage());
        }
    }

    void load(String levelName) {
        Path file = saveFile(levelName);
        if (!Files.exists(file)) {
            this.panel.showMessage("No save at " + file);
            return;
        }
        GameSaveText.Read read;
        try {
            read = GameSaveText.read(Files.readString(file));
        } catch (IOException e) {
            LOG.warn("Could not read the save {}", file, e);
            this.panel.showMessage("Could not read: " + e.getMessage());
            return;
        }
        read.save().ifPresentOrElse(save -> {
            this.unSelectTower.run();
            this.restore.accept(save);
        }, () -> this.panel.showMessage(read.problem()));
    }

    /**
     * Sells the selected tower and builds a fresh one of its type on its cell, through the same
     * input path a player uses, then selects it: its upgrades and XP start over.
     */
    void rebuildSelectedTower() {
        this.devControls.selectedTower().ifPresentOrElse(this::rebuild,
                () -> this.panel.showMessage("Select a tower first"));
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
        this.panel.showMessage("Rebuilt fresh: upgrades and XP reset");
    }

    /** Where the level's one saved game lives. */
    private static Path saveFile(String levelName) {
        return Path.of(SAVE_DIRECTORY, levelName + ".save");
    }
}
