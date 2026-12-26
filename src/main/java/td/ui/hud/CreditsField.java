package td.ui.hud;

import td.ui.control.HudTextField;
import td.util.ThreadConfined;

import javax.swing.text.AbstractDocument;

import java.util.Optional;

/** A field for a sum of credits, or for none. What is typed in it is always a sum that may be set. */
@ThreadConfined(value = ThreadConfined.Owner.EVENT_DISPATCH_THREAD)
final class CreditsField {

    private static final int COLUMNS = 5;

    private final HudTextField field = new HudTextField("", COLUMNS);
    private final TypedField typed;
    /** Said in place of a sum. */
    private final String none;

    CreditsField(String none, TypedField.Acts acts) {
        this.none = none;
        ((AbstractDocument) this.field.getDocument()).setDocumentFilter(new CreditsFilter());
        this.field.setMinimumSize(this.field.getPreferredSize());
        this.field.setMaximumSize(this.field.getPreferredSize());
        this.typed = new TypedField(this.field, new TypedField.Acts(() -> {
            this.showNone();
            acts.typed().run();
        }, acts.enter(), acts.left(), acts.escape()));
        this.showNone();
    }

    HudTextField component() {
        return this.field;
    }

    Optional<Integer> credits() {
        return Optional.of(this.field.getText()).filter(text -> !text.isEmpty()).map(Integer::valueOf);
    }

    void fill(Optional<Integer> credits) {
        this.typed.fill(credits.map(String::valueOf).orElse(""));
        this.showNone();
    }

    private void showNone() {
        this.field.setGhostText(this.field.getText().isEmpty() ? this.none : "");
    }
}
