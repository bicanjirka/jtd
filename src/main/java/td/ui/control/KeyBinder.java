package td.ui.control;

import javax.swing.AbstractAction;
import javax.swing.JComponent;
import javax.swing.KeyStroke;

import java.awt.event.ActionEvent;
import java.io.Serial;

/** Makes a key of a component run something. */
public final class KeyBinder {

    private KeyBinder() {
    }

    /**
     * Pressing {@code keyCode} alone runs {@code action}, in place of what it did there.
     *
     * @param condition when {@code component} hears the key, one of {@link JComponent}'s {@code WHEN_} constants
     */
    public static void bind(JComponent component, int condition, int keyCode, Runnable action) {
        KeyAction keyAction = new KeyAction(action);
        component.getInputMap(condition).put(KeyStroke.getKeyStroke(keyCode, 0), keyAction);
        component.getActionMap().put(keyAction, keyAction);
    }

    /** As {@link #bind(JComponent, int, int, Runnable)}, for every key press that means {@code key}. */
    public static void bind(JComponent component, int condition, GameKey key, Runnable action) {
        key.keyCodes().forEach(keyCode -> bind(component, condition, keyCode, action));
    }

    /** Its own name in the action map, which every condition of a component shares. */
    private static final class KeyAction extends AbstractAction {

        @Serial
        private static final long serialVersionUID = 1L;

        private final transient Runnable action;

        private KeyAction(Runnable action) {
            this.action = action;
        }

        @Override
        public void actionPerformed(ActionEvent evt) {
            this.action.run();
        }
    }
}
