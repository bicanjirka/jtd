package td.ui.hud;

import td.ui.control.ControlFace;
import td.ui.control.GameKey;
import td.ui.control.HudButton;
import td.ui.number.DamageNumberMode;
import td.util.ThreadConfined;

import java.awt.Dimension;
import java.util.Optional;
import java.util.function.Consumer;

/**
 * The header's damage numbers button: it shows the mode and, clicked or by its key, goes to the next of Off, Auto and
 * All, reporting each choice. What a choice does stays with the owner.
 */
@ThreadConfined(value = ThreadConfined.Owner.EVENT_DISPATCH_THREAD)
public final class DamageNumbersSwitch {

    private final HudButton button = new HudButton(textOf(DamageNumberMode.AUTO));

    private DamageNumberMode mode = DamageNumberMode.AUTO;
    private Consumer<DamageNumberMode> onChoice = _ -> {
    };

    DamageNumbersSwitch() {
        this.button.setFace(ControlFace.button().withChip(GameKey.NUMBERS.chip()));
        this.holdWidestText();
        this.button.addActionListener(_ -> this.cycle());
    }

    private static String textOf(DamageNumberMode mode) {
        return switch (mode) {
            case OFF -> "Dmg Off";
            case AUTO -> "Dmg Auto";
            case ALL -> "Dmg All";
        };
    }

    /** Fixes the button's width to its widest text, so the row never moves as the mode changes. */
    private void holdWidestText() {
        int widest = 0;
        for (DamageNumberMode each : DamageNumberMode.values()) {
            this.button.setText(textOf(each));
            widest = Math.max(widest, this.button.getPreferredSize().width);
        }
        this.button.setText(textOf(this.mode));
        Dimension size = new Dimension(widest, this.button.getPreferredSize().height);
        this.button.setPreferredSize(size);
        this.button.setMinimumSize(size);
    }

    HudButton button() {
        return this.button;
    }

    /** Called with the mode the damage numbers are switched to. */
    public void onChoice(Consumer<DamageNumberMode> listener) {
        this.onChoice = listener;
    }

    /** The next of Off, Auto and All: what the button and its key do. */
    public void cycle() {
        this.show(this.mode.next());
    }

    /** Shows and reports the choice kept from an earlier run; none kept, or a word that names none, is Auto. */
    public void restore(Optional<String> keptWord) {
        this.show(keptWord.flatMap(DamageNumberMode::named).orElse(DamageNumberMode.AUTO));
    }

    private void show(DamageNumberMode chosen) {
        this.mode = chosen;
        this.button.setText(textOf(chosen));
        this.onChoice.accept(chosen);
    }

    DamageNumberMode mode() {
        return this.mode;
    }
}
