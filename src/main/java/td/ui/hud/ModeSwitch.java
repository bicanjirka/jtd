package td.ui.hud;

import td.ui.control.ControlFace;
import td.ui.control.GameKey;
import td.ui.control.HudButton;
import td.util.ThreadConfined;

import java.awt.Dimension;
import java.util.List;
import java.util.Optional;
import java.util.function.Consumer;
import java.util.function.Function;

/**
 * A header button for a setting of a few modes: it shows the mode and, clicked or by its key, goes to the next one,
 * reporting each choice. What a choice does, and where it is kept, stays with the owner.
 *
 * @param <M> the setting's modes
 */
@ThreadConfined(value = ThreadConfined.Owner.EVENT_DISPATCH_THREAD)
public final class ModeSwitch<M> {

    private final HudButton button = new HudButton("");
    private final List<M> modes;
    private final M first;
    private final Function<M, String> text;
    private final Function<String, Optional<M>> named;

    private M mode;
    private Consumer<M> onChoice = _ -> {
    };

    /**
     * Steps through {@code modes} in order, from {@code first}, which is also what a word naming no mode restores;
     * {@code text} is what the button reads in a mode, {@code named} the mode a kept word names.
     */
    ModeSwitch(GameKey key, List<M> modes, M first, Function<M, String> text, Function<String, Optional<M>> named) {
        this.modes = List.copyOf(modes);
        this.first = first;
        this.text = text;
        this.named = named;
        this.mode = first;
        this.button.setFace(ControlFace.button().withChip(key.chip()));
        this.holdWidestText();
        this.button.addActionListener(_ -> this.cycle());
    }

    /** Fixes the button's width to its widest text, so the row never moves as the mode changes. */
    private void holdWidestText() {
        int widest = 0;
        for (M each : this.modes) {
            this.button.setText(this.text.apply(each));
            widest = Math.max(widest, this.button.getPreferredSize().width);
        }
        this.button.setText(this.text.apply(this.mode));
        Dimension size = new Dimension(widest, this.button.getPreferredSize().height);
        this.button.setPreferredSize(size);
        this.button.setMinimumSize(size);
    }

    HudButton button() {
        return this.button;
    }

    /** Called with the mode the setting is switched to. */
    public void onChoice(Consumer<M> listener) {
        this.onChoice = listener;
    }

    /** The next mode: what the button and its key do. */
    public void cycle() {
        this.show(this.modes.get((this.modes.indexOf(this.mode) + 1) % this.modes.size()));
    }

    /** Shows and reports the choice kept from an earlier run; none kept, or a word that names none, is the first. */
    public void restore(Optional<String> keptWord) {
        this.show(keptWord.flatMap(this.named).orElse(this.first));
    }

    private void show(M chosen) {
        this.mode = chosen;
        this.button.setText(this.text.apply(chosen));
        this.onChoice.accept(chosen);
    }

    M mode() {
        return this.mode;
    }
}
