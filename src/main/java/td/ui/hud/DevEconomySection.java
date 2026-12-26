package td.ui.hud;

import td.dev.DevControls;
import td.ui.control.HudButton;
import td.ui.control.HudTextField;
import td.ui.control.HudToggleButton;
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
 * The dev panel's Economy section: the credits and lives to set, the toggles that lift a rule of the economy, and the two
 * for the player's spells: towers cast them themselves, and they are ready again at once.
 */
@ThreadConfined(value = ThreadConfined.Owner.EVENT_DISPATCH_THREAD)
final class DevEconomySection {

    private final HudTextField credits = new HudTextField("10000", 6);
    private final HudTextField lives = new HudTextField("20", 4);
    private final Supplier<DevControls> dev;
    private final Consumer<String> status;
    private final JComponent component;

    DevEconomySection(Supplier<DevControls> dev, DevShortcuts shortcuts, LiveControls live, Consumer<String> status) {
        this.dev = dev;
        this.status = status;
        HudButton setCredits = button("Set", this::setCredits);
        HudButton setLives = button("Set", this::setLives);
        HudToggleButton infiniteLives = live.toggle("∞ Lives", () -> dev.get().infiniteLives(), on -> dev.get().setInfiniteLives(on));
        HudToggleButton freeBuild = live.toggle("Free build", () -> dev.get().freeBuild(), on -> dev.get().setFreeBuild(on));
        HudToggleButton ignoreGates = live.toggle("Ignore gates", () -> dev.get().upgradeGatesIgnored(),
                on -> dev.get().setUpgradeGatesIgnored(on));
        HudToggleButton selfCast = live.toggle("Spells cast themselves", () -> dev.get().spellsCastThemselves(),
                on -> dev.get().setSpellsCastThemselves(on));
        HudToggleButton noCooldown = live.toggle("No cooldown", () -> dev.get().spellsWithoutCooldown(),
                on -> dev.get().setSpellsWithoutCooldown(on));
        this.component = rows(row(label("Credits"), this.credits, setCredits, label("Lives"), this.lives, setLives),
                row(infiniteLives, freeBuild, ignoreGates), row(selfCast, noCooldown));

        shortcuts.releaseFocusOnEscape(this.credits);
        shortcuts.releaseFocusOnEscape(this.lives);
        shortcuts.submitOnEnter(this.credits, setCredits, this::setCredits);
        shortcuts.submitOnEnter(this.lives, setLives, this::setLives);
        shortcuts.bind("Economy", alt(KeyEvent.VK_C), "credits", this.credits);
        shortcuts.bind("Economy", alt(KeyEvent.VK_L), "lives", this.lives);
        shortcuts.bind("Economy", alt(KeyEvent.VK_I), "infinite lives", infiniteLives);
        shortcuts.bind("Economy", alt(KeyEvent.VK_B), "free build", freeBuild);
        shortcuts.bind("Economy", alt(KeyEvent.VK_U), "ignore upgrade gates", ignoreGates);
        shortcuts.bind("Economy", altShift(KeyEvent.VK_C), "the player's spells cast themselves", selfCast);
        shortcuts.bind("Economy", altShift(KeyEvent.VK_N), "no cooldown on the player's spells", noCooldown);
    }

    JComponent component() {
        return this.component;
    }

    private boolean setCredits() {
        OptionalInt amount = parsed(this.credits, this.status);
        amount.ifPresent(credits -> {
            this.dev.get().setCredits(credits);
            this.status.accept("Credits set to " + credits);
        });
        return amount.isPresent();
    }

    private boolean setLives() {
        OptionalInt amount = parsed(this.lives, this.status);
        amount.ifPresent(count -> {
            this.dev.get().setLives(count);
            this.status.accept("Lives set to " + count);
        });
        return amount.isPresent();
    }
}
