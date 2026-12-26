package td.ui.hud;

import td.ui.control.ControlFace;
import td.ui.control.HudToggleButton;
import td.ui.paint.Hud;
import td.util.ThreadConfined;

import javax.swing.JComponent;
import javax.swing.JPanel;

import java.awt.Color;
import java.awt.GridLayout;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.function.Consumer;
import java.util.function.Function;

/**
 * A setting of a few modes: a button for each side by side, the chosen one lit, and a key that goes to the next one. It
 * reports each choice. What a choice does, and where it is kept, stays with the owner.
 *
 * @param <M> the setting's modes
 */
@ThreadConfined(value = ThreadConfined.Owner.EVENT_DISPATCH_THREAD)
public final class ModeSwitch<M> {

    private static final int GAP = 2;

    private final JPanel component = new JPanel(new GridLayout(1, 0, GAP, 0));
    private final Map<M, HudToggleButton> buttons = new LinkedHashMap<>();
    private final M first;
    private final Function<String, Optional<M>> named;

    private M mode;
    private Consumer<M> onChoice = _ -> {
    };

    /**
     * Shows {@code modes} in order, {@code first} chosen, which is also what a word naming no mode restores; {@code text}
     * is what a mode's button reads, {@code named} the mode a kept word names.
     */
    ModeSwitch(List<M> modes, M first, Function<M, String> text, Function<String, Optional<M>> named) {
        this.first = first;
        this.named = named;
        this.mode = first;
        this.component.setOpaque(false);
        for (M each : modes) {
            HudToggleButton button = PanelParts.toggle(text.apply(each));
            button.setBackground(Hud.RAISED);
            button.setSelected(each.equals(first));
            button.addActionListener(_ -> this.show(each));
            this.buttons.put(each, button);
            this.component.add(button);
        }
    }

    JComponent component() {
        return this.component;
    }

    /** The buttons, in the order of the modes. */
    List<HudToggleButton> buttons() {
        return List.copyOf(this.buttons.values());
    }

    /** The colour the chosen mode is lit in. */
    void setVoice(Color voice) {
        this.buttons.values().forEach(button -> button.setFace(ControlFace.button().withSelectedColor(voice)));
    }

    /** Called with the mode the setting is switched to. */
    public void onChoice(Consumer<M> listener) {
        this.onChoice = listener;
    }

    /** The next mode: what the setting's key does. */
    public void cycle() {
        List<M> modes = List.copyOf(this.buttons.keySet());
        this.show(modes.get((modes.indexOf(this.mode) + 1) % modes.size()));
    }

    /** Shows and reports the choice kept from an earlier run; none kept, or a word that names none, is the first. */
    public void restore(Optional<String> keptWord) {
        this.show(keptWord.flatMap(this.named).orElse(this.first));
    }

    private void show(M chosen) {
        this.mode = chosen;
        this.buttons.forEach((each, button) -> button.setSelected(each.equals(chosen)));
        this.onChoice.accept(chosen);
    }
}
