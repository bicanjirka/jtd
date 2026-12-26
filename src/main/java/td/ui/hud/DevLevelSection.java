package td.ui.hud;

import td.dev.DevControls;
import td.ui.control.HudButton;
import td.ui.control.HudTextField;
import td.util.ThreadConfined;

import javax.swing.JComponent;

import java.awt.event.KeyEvent;
import java.util.OptionalInt;
import java.util.function.Consumer;
import java.util.function.Supplier;

import static td.ui.hud.DevShortcuts.alt;
import static td.ui.hud.DevShortcuts.altShift;
import static td.ui.hud.PanelParts.button;
import static td.ui.hud.PanelParts.label;
import static td.ui.hud.PanelParts.parsed;
import static td.ui.hud.PanelParts.row;
import static td.ui.hud.PanelParts.rows;

/**
 * The dev panel's Level section: clearing the level's enemies, starting it over, and the health its enemies walk in with.
 */
@ThreadConfined(value = ThreadConfined.Owner.EVENT_DISPATCH_THREAD)
final class DevLevelSection {

    private final HudTextField enemyHealth;
    private final Supplier<DevControls> dev;
    private final Consumer<String> status;
    private final JComponent component;

    private Runnable onRestart = () -> {
    };

    DevLevelSection(Supplier<DevControls> dev, DevShortcuts shortcuts, LiveControls live, Consumer<String> status) {
        this.dev = dev;
        this.status = status;
        this.enemyHealth = live.field(4, () -> dev.get().enemyHealthPercent());
        HudButton restart = button("Restart level", () -> this.onRestart.run());
        HudButton killAll = button("Kill all", () -> dev.get().killAll());
        HudButton clearAll = button("Clear all", () -> dev.get().clearAll());
        HudButton setHealth = button("Set", this::setEnemyHealth);
        this.component = rows(row(killAll, clearAll, restart), row(label("Health %"), this.enemyHealth, setHealth));

        shortcuts.releaseFocusOnEscape(this.enemyHealth);
        shortcuts.submitOnEnter(this.enemyHealth, setHealth, this::setEnemyHealth);
        shortcuts.bind("Level", altShift(KeyEvent.VK_R), "restart level", restart);
        shortcuts.bind("Level", alt(KeyEvent.VK_K), "kill all", killAll);
        shortcuts.bind("Level", altShift(KeyEvent.VK_K), "clear all", clearAll);
        shortcuts.bind("Level", alt(KeyEvent.VK_E), "enemy health %", this.enemyHealth);
    }

    JComponent component() {
        return this.component;
    }

    void onRestart(Runnable listener) {
        this.onRestart = listener;
    }

    private boolean setEnemyHealth() {
        OptionalInt percent = parsed(this.enemyHealth, this.status);
        percent.ifPresent(value -> this.status.accept(this.dev.get().setEnemyHealthPercent(value)));
        return percent.isPresent();
    }
}
