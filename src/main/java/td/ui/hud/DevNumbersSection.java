package td.ui.hud;

import td.ui.control.HudButton;
import td.ui.control.HudTextField;
import td.ui.number.DamageNumberTuning;
import td.ui.number.TuningReading;
import td.util.ThreadConfined;

import javax.swing.JComponent;
import javax.swing.event.DocumentEvent;
import javax.swing.event.DocumentListener;

import java.awt.event.KeyEvent;
import java.util.function.Consumer;

import static td.ui.hud.DevShortcuts.alt;
import static td.ui.hud.DevShortcuts.altShift;
import static td.ui.hud.PanelParts.button;
import static td.ui.hud.PanelParts.row;
import static td.ui.hud.PanelParts.rows;

/**
 * The dev panel's Damage numbers section: the damage numbers' density and look as typed knobs, {@code enemy=2 region=5}, for the
 * live review to turn without a rebuild. The tuning lasts the run only.
 */
@ThreadConfined(value = ThreadConfined.Owner.EVENT_DISPATCH_THREAD)
final class DevNumbersSection {

    /** What the empty field shows of the form it takes; a ghost is drawn after the caret, so only while empty. */
    private static final String HINT = "enemy=2 region=5 ceiling=10 ...";

    private final HudTextField knobs = new HudTextField("", 1);
    private final Consumer<String> status;
    private final JComponent component;

    private DamageNumberTuning tuning = DamageNumberTuning.defaults();
    private Consumer<DamageNumberTuning> onTuning = _ -> {
    };
    private Consumer<String> onInfoText = _ -> {
    };

    DevNumbersSection(DevShortcuts shortcuts, Consumer<String> status) {
        this.status = status;
        this.knobs.setGhostText(HINT);
        this.knobs.getDocument().addDocumentListener(new DocumentListener() {
            @Override
            public void insertUpdate(DocumentEvent e) {
                DevNumbersSection.this.showHintWhileEmpty();
            }

            @Override
            public void removeUpdate(DocumentEvent e) {
                DevNumbersSection.this.showHintWhileEmpty();
            }

            @Override
            public void changedUpdate(DocumentEvent e) {
                DevNumbersSection.this.showHintWhileEmpty();
            }
        });
        HudButton apply = button("Apply", this::apply);
        HudButton show = button("Show", () -> this.onInfoText.accept(this.tuning.listing()));
        HudButton defaults = button("Defaults", this::restoreDefaults);
        this.component = rows(this.knobs, row(apply, show, defaults));

        shortcuts.releaseFocusOnEscape(this.knobs);
        shortcuts.submitOnEnter(this.knobs, apply, this::apply);
        shortcuts.bind("Damage numbers", alt(KeyEvent.VK_A), "damage number knobs", this.knobs);
        shortcuts.bind("Damage numbers", altShift(KeyEvent.VK_A), "show every knob", show);
        shortcuts.bind("Damage numbers", alt(KeyEvent.VK_Z), "knobs back to their defaults", defaults);
    }

    private void showHintWhileEmpty() {
        this.knobs.setGhostText(this.knobs.getDocument().getLength() == 0 ? HINT : "");
    }

    JComponent component() {
        return this.component;
    }

    /** Called with the tuning the knobs are set to. */
    void onTuning(Consumer<DamageNumberTuning> listener) {
        this.onTuning = listener;
    }

    /** Called with the listing of every knob, for the info pane. */
    void onInfoText(Consumer<String> listener) {
        this.onInfoText = listener;
    }

    private boolean apply() {
        String typed = this.knobs.getText().trim();
        return switch (this.tuning.reading(typed)) {
            case TuningReading.Read read -> {
                this.tuning = read.tuning();
                this.onTuning.accept(this.tuning);
                this.knobs.setText("");
                this.status.accept("Numbers: " + (typed.isEmpty() ? "unchanged" : typed));
                yield true;
            }
            case TuningReading.Refused refused -> {
                this.status.accept(refused.problem());
                yield false;
            }
        };
    }

    private void restoreDefaults() {
        this.tuning = DamageNumberTuning.defaults();
        this.onTuning.accept(this.tuning);
        this.status.accept("Numbers: every knob back to its default");
    }
}
