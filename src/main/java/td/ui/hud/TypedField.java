package td.ui.hud;

import td.ui.control.KeyBinder;
import td.util.ThreadConfined;

import javax.swing.JComponent;
import javax.swing.event.DocumentEvent;
import javax.swing.event.DocumentListener;
import javax.swing.text.JTextComponent;

import java.awt.event.FocusAdapter;
import java.awt.event.FocusEvent;
import java.awt.event.KeyEvent;

/**
 * A field of an edit: tells what the player does in it, and is filled without telling. Another window in front only borrows
 * the focus, so that leaves nothing.
 */
@ThreadConfined(value = ThreadConfined.Owner.EVENT_DISPATCH_THREAD)
final class TypedField {

    private final JTextComponent field;
    private boolean filling;

    /**
     * What becomes of an edit.
     *
     * @param typed  its text changed
     * @param enter  it is to be applied and the keys go back to the board
     * @param left   the focus went elsewhere in the window
     * @param escape it is to be dropped
     */
    record Acts(Runnable typed, Runnable enter, Runnable left, Runnable escape) {
    }

    TypedField(JTextComponent field, Acts acts) {
        this.field = field;
        field.getDocument().addDocumentListener(new DocumentListener() {
            @Override
            public void insertUpdate(DocumentEvent e) {
                TypedField.this.changed(acts);
            }

            @Override
            public void removeUpdate(DocumentEvent e) {
                TypedField.this.changed(acts);
            }

            @Override
            public void changedUpdate(DocumentEvent e) {
                TypedField.this.changed(acts);
            }
        });
        KeyBinder.bind(field, JComponent.WHEN_FOCUSED, KeyEvent.VK_ENTER, acts.enter());
        KeyBinder.bind(field, JComponent.WHEN_FOCUSED, KeyEvent.VK_ESCAPE, acts.escape());
        field.addFocusListener(new FocusAdapter() {
            @Override
            public void focusLost(FocusEvent event) {
                if (!event.isTemporary()) {
                    acts.left().run();
                }
            }
        });
    }

    private void changed(Acts acts) {
        if (!this.filling) {
            acts.typed().run();
        }
    }

    /** Has the field say {@code text}; one that says it already keeps its caret. */
    void fill(String text) {
        if (text.equals(this.field.getText())) {
            return;
        }
        this.filling = true;
        try {
            this.field.setText(text);
        } finally {
            this.filling = false;
        }
    }
}
