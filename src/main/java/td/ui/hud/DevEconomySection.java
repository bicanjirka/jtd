package td.ui.hud;

import td.dev.DevControls;
import td.ui.control.HudButton;
import td.ui.control.HudTextField;
import td.ui.control.HudToggleButton;
import td.util.ThreadConfined;
import td.world.PlaytestRules;

import javax.swing.JComponent;

import java.awt.event.KeyEvent;
import java.util.OptionalInt;
import java.util.function.Consumer;
import java.util.function.Supplier;

import static td.ui.hud.DevParts.button;
import static td.ui.hud.DevParts.gap;
import static td.ui.hud.DevParts.label;
import static td.ui.hud.DevParts.parsed;
import static td.ui.hud.DevParts.row;
import static td.ui.hud.DevParts.toggle;
import static td.ui.hud.DevShortcuts.alt;
import static td.ui.hud.DevShortcuts.altShift;

/**
 * The dev panel's Economy row: the credits and lives to set, the toggles that lift a rule of the economy, and the two
 * for the player's spells: towers cast them themselves, and they are ready again at once.
 */
@ThreadConfined(value = ThreadConfined.Owner.EVENT_DISPATCH_THREAD)
final class DevEconomySection {

    private final HudTextField credits = new HudTextField("10000", 6);
    private final HudTextField lives = new HudTextField("20", 4);
    private final Supplier<DevControls> dev;
    private final Consumer<String> status;
    private final JComponent component;

    DevEconomySection(Supplier<DevControls> dev, DevShortcuts shortcuts, Consumer<String> status) {
        this.dev = dev;
        this.status = status;
        HudButton setCredits = button("Set", this::setCredits);
        HudButton setLives = button("Set", this::setLives);
        HudToggleButton infiniteLives = toggle("∞ Lives");
        infiniteLives.addActionListener(_ -> dev.get().setInfiniteLives(infiniteLives.isSelected()));
        HudToggleButton freeBuild = toggle("Free build");
        freeBuild.addActionListener(_ -> dev.get().setFreeBuild(freeBuild.isSelected()));
        HudToggleButton ignoreGates = toggle("Ignore gates");
        ignoreGates.addActionListener(_ -> dev.get().setUpgradeGatesIgnored(ignoreGates.isSelected()));
        HudToggleButton selfCast = toggle("Auto cast");
        selfCast.setSelected(PlaytestRules.SPELLS_CAST_THEMSELVES_AT_START);
        selfCast.addActionListener(_ -> dev.get().setSpellsCastThemselves(selfCast.isSelected()));
        HudToggleButton noCooldown = toggle("No cooldown");
        noCooldown.addActionListener(_ -> dev.get().setSpellsWithoutCooldown(noCooldown.isSelected()));
        this.component = row(label("Credits"), this.credits, setCredits, gap(),
                label("Lives"), this.lives, setLives, gap(), infiniteLives, freeBuild, ignoreGates, selfCast, noCooldown);

        shortcuts.releaseFocusOnEscape(this.credits);
        shortcuts.releaseFocusOnEscape(this.lives);
        shortcuts.submitOnEnter(this.credits, setCredits, this::setCredits);
        shortcuts.submitOnEnter(this.lives, setLives, this::setLives);
        shortcuts.bind("Economy", alt(KeyEvent.VK_C), "credits", this.credits);
        shortcuts.bind("Economy", alt(KeyEvent.VK_L), "lives", this.lives);
        shortcuts.bind("Economy", alt(KeyEvent.VK_I), "infinite lives", infiniteLives);
        shortcuts.bind("Economy", alt(KeyEvent.VK_B), "free build", freeBuild);
        shortcuts.bind("Economy", alt(KeyEvent.VK_U), "ignore upgrade gates", ignoreGates);
        shortcuts.bind("Economy", altShift(KeyEvent.VK_C), "auto cast of the player's spells", selfCast);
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
