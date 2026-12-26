package td.ui.hud;

import td.ui.control.HudTextField;
import td.ui.control.HudToggleButton;
import td.util.ThreadConfined;

import java.awt.KeyboardFocusManager;
import java.util.ArrayList;
import java.util.List;
import java.util.function.BooleanSupplier;
import java.util.function.Consumer;
import java.util.function.IntSupplier;

/**
 * The dev panel's controls that say how the game stands. Each reads it from the game, so it is right whoever changed it
 * last; the player's own click only asks for a change.
 */
@ThreadConfined(value = ThreadConfined.Owner.EVENT_DISPATCH_THREAD)
final class LiveControls {

    private final List<Runnable> readings = new ArrayList<>();

    /** A toggle that is lit while {@code isOn}; a click asks for the other. */
    HudToggleButton toggle(String text, BooleanSupplier isOn, Consumer<Boolean> ask) {
        HudToggleButton toggle = PanelParts.toggle(text);
        Runnable reading = () -> toggle.setSelected(isOn.getAsBoolean());
        toggle.addActionListener(_ -> {
            ask.accept(toggle.isSelected());
            reading.run();
        });
        this.readings.add(reading);
        return toggle;
    }

    /** A field that shows {@code now}, but for what is being typed in it. */
    HudTextField field(int columns, IntSupplier now) {
        HudTextField field = new HudTextField("", columns);
        this.readings.add(() -> {
            String text = Integer.toString(now.getAsInt());
            // The permanent owner: another window in front takes the keys for a while, not the typing.
            boolean typing = KeyboardFocusManager.getCurrentKeyboardFocusManager().getPermanentFocusOwner() == field;
            if (!typing && !text.equals(field.getText())) {
                field.setText(text);
            }
        });
        return field;
    }

    /** Has every control say how the game stands now. */
    void refresh() {
        this.readings.forEach(Runnable::run);
    }
}
