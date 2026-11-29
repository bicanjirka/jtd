package td.ui.hud;

import td.dev.DevControls;
import td.ui.control.HudButton;
import td.ui.control.HudTextField;
import td.util.ThreadConfined;

import javax.swing.JComponent;

import java.awt.event.KeyEvent;
import java.util.OptionalInt;
import java.util.function.Consumer;
import java.util.function.IntConsumer;
import java.util.function.Supplier;

import static td.ui.hud.DevParts.button;
import static td.ui.hud.DevParts.gap;
import static td.ui.hud.DevParts.label;
import static td.ui.hud.DevParts.parsed;
import static td.ui.hud.DevParts.row;
import static td.ui.hud.DevShortcuts.alt;
import static td.ui.hud.DevShortcuts.altShift;

/**
 * The dev panel's Level row: moving through the level's waves, clearing its enemies, the health they walk in with,
 * and saving, loading and restarting it. What changes the level's lifecycle goes up through the {@code onX} setters.
 */
@ThreadConfined(value = ThreadConfined.Owner.EVENT_DISPATCH_THREAD)
final class DevLevelSection {

    private final HudTextField jumpTo = new HudTextField("1", 3);
    private final HudTextField enemyHealth = new HudTextField("100", 4);
    private final Supplier<DevControls> dev;
    private final Consumer<String> status;
    private final JComponent component;

    private Runnable onSkipWave = () -> {
    };
    private IntConsumer onJumpToWave = wave -> {
    };
    private Runnable onRestart = () -> {
    };
    private Runnable onSaveGame = () -> {
    };
    private Runnable onLoadGame = () -> {
    };

    DevLevelSection(Supplier<DevControls> dev, DevShortcuts shortcuts, Consumer<String> status) {
        this.dev = dev;
        this.status = status;
        HudButton skip = button("Skip wave", () -> this.onSkipWave.run());
        HudButton restart = button("Restart", () -> this.onRestart.run());
        HudButton killAll = button("Kill all", () -> dev.get().killAll());
        HudButton clearAll = button("Clear all", () -> dev.get().clearAll());
        HudButton save = button("Save", () -> this.onSaveGame.run());
        HudButton load = button("Load", () -> this.onLoadGame.run());
        HudButton go = button("Go", this::jump);
        HudButton setHealth = button("Set", this::setEnemyHealth);
        this.component = row(skip, gap(), label("Wave"), this.jumpTo, go, gap(),
                killAll, clearAll, gap(), label("Health %"), this.enemyHealth, setHealth,
                gap(), save, load, gap(), restart);

        shortcuts.releaseFocusOnEscape(this.jumpTo);
        shortcuts.releaseFocusOnEscape(this.enemyHealth);
        shortcuts.submitOnEnter(this.jumpTo, go, this::jump);
        shortcuts.submitOnEnter(this.enemyHealth, setHealth, this::setEnemyHealth);
        shortcuts.bind("Level", alt(KeyEvent.VK_N), "skip wave", skip);
        shortcuts.bind("Level", altShift(KeyEvent.VK_R), "restart level", restart);
        shortcuts.bind("Level", alt(KeyEvent.VK_J), "jump to wave", this.jumpTo);
        shortcuts.bind("Level", alt(KeyEvent.VK_K), "kill all", killAll);
        shortcuts.bind("Level", altShift(KeyEvent.VK_K), "clear all", clearAll);
        shortcuts.bind("Level", alt(KeyEvent.VK_E), "enemy health %", this.enemyHealth);
        shortcuts.bind("Level", alt(KeyEvent.VK_V), "save the game between waves", save);
        shortcuts.bind("Level", alt(KeyEvent.VK_O), "load the saved game", load);
    }

    JComponent component() {
        return this.component;
    }

    void onSkipWave(Runnable listener) {
        this.onSkipWave = listener;
    }

    void onJumpToWave(IntConsumer listener) {
        this.onJumpToWave = listener;
    }

    void onRestart(Runnable listener) {
        this.onRestart = listener;
    }

    void onSaveGame(Runnable listener) {
        this.onSaveGame = listener;
    }

    void onLoadGame(Runnable listener) {
        this.onLoadGame = listener;
    }

    private boolean setEnemyHealth() {
        OptionalInt percent = parsed(this.enemyHealth, this.status);
        percent.ifPresent(value -> this.status.accept(this.dev.get().setEnemyHealthPercent(value)));
        return percent.isPresent();
    }

    private boolean jump() {
        OptionalInt wave = parsed(this.jumpTo, this.status);
        wave.ifPresent(this.onJumpToWave::accept);
        return wave.isPresent();
    }
}
