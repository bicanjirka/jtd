package td.ui.hud;

import td.key.Key;
import td.key.Modifiers;
import td.key.Phase;
import td.key.Shortcut;
import td.ui.control.GameKey;
import td.util.ThreadConfined;

import javax.swing.KeyStroke;

import java.awt.KeyboardFocusManager;
import java.awt.Window;
import java.awt.event.InputEvent;
import java.awt.event.KeyAdapter;
import java.awt.event.KeyEvent;
import java.awt.event.WindowAdapter;
import java.awt.event.WindowEvent;
import java.util.EnumSet;
import java.util.Optional;
import java.util.OptionalInt;
import java.util.Set;
import java.util.function.BooleanSupplier;
import java.util.function.Predicate;

/**
 * Reads the window's key events as the game's keys and hands each on to what decides its meaning, with a way to offer
 * the key to the dev panel's own shortcuts.
 */
@ThreadConfined(value = ThreadConfined.Owner.EVENT_DISPATCH_THREAD)
public final class KeyEventRouter {

    private static final Set<GameKey> ONCE_A_PRESS = Set.of(GameKey.CANCEL, GameKey.PAUSE);
    private static final KeyStroke DEV_PANEL_KEY = KeyStroke.getKeyStroke(KeyEvent.VK_D,
            InputEvent.CTRL_DOWN_MASK | InputEvent.SHIFT_DOWN_MASK);
    private static final KeyStroke WAVE_PANEL_KEY = KeyStroke.getKeyStroke(KeyEvent.VK_W,
            InputEvent.CTRL_DOWN_MASK | InputEvent.SHIFT_DOWN_MASK);

    private final Typed typed;
    private final Pressed pressed;
    private final SpellKeys spells;
    private final Shortcuts shortcuts;
    private final Predicate<KeyStroke> devShortcut;

    /** Which of {@link #ONCE_A_PRESS} is down now. */
    private final Set<GameKey> held = EnumSet.noneOf(GameKey.class);

    /** A character typed in the window. */
    @FunctionalInterface
    public interface Typed {
        void typed(char key, Modifiers modifiers, BooleanSupplier offerToDevPanel);
    }

    /** One of the game's keys pressed in the window. */
    @FunctionalInterface
    public interface Pressed {
        void pressed(Key key, Modifiers modifiers, BooleanSupplier offerToDevPanel);
    }

    /**
     * A spell's key, {@code 1} to {@code 9} on the digit row or the numpad, read by the key and not by the character it
     * types, which needs Shift on some layouts.
     */
    @FunctionalInterface
    public interface SpellKeys {
        void spell(int digit, Phase phase, Modifiers modifiers, BooleanSupplier offerToDevPanel);
    }

    /** A key anywhere in the focused window, before the component with the focus sees it; answers whether it is used up. */
    @FunctionalInterface
    public interface Shortcuts {
        boolean shortcut(Shortcut key, Phase phase, BooleanSupplier offerToDevPanel);
    }

    /** @param devShortcut runs the dev panel's shortcut for a stroke, and answers whether one took it */
    public KeyEventRouter(Typed typed, Pressed pressed, SpellKeys spells, Shortcuts shortcuts,
                          Predicate<KeyStroke> devShortcut) {
        this.typed = typed;
        this.pressed = pressed;
        this.spells = spells;
        this.shortcuts = shortcuts;
        this.devShortcut = devShortcut;
    }

    /** Reads {@code window}'s own key events, and every key in it before the component with the focus does. */
    public void listenOn(Window window) {
        window.addKeyListener(new KeyAdapter() {
            public void keyTyped(KeyEvent evt) {
                KeyEventRouter.this.typed.typed(evt.getKeyChar(), modifiersOf(evt), KeyEventRouter.this.offer(evt));
            }

            /** Keys that type no character, such as Delete, arrive only as a press, so every {@link GameKey} is read here. */
            public void keyPressed(KeyEvent evt) {
                GameKey.of(evt.getKeyCode()).ifPresent(key -> KeyEventRouter.this.pressed.pressed(key.key(),
                        modifiersOf(evt), KeyEventRouter.this.offer(evt)));
                KeyEventRouter.this.spellKey(evt, Phase.PRESSED);
            }

            public void keyReleased(KeyEvent evt) {
                KeyEventRouter.this.spellKey(evt, Phase.RELEASED);
            }
        });
        window.addWindowFocusListener(new WindowAdapter() {
            /** A key let go in another window never arrives here. */
            @Override
            public void windowLostFocus(WindowEvent evt) {
                KeyEventRouter.this.held.clear();
            }
        });
        // A dispatcher, not a key binding: the frame itself usually holds the focus, and a
        // Window runs no bindings. It also sees keys while a dev panel field has the focus.
        KeyboardFocusManager.getCurrentKeyboardFocusManager().addKeyEventDispatcher(this::dispatchShortcut);
    }

    private void spellKey(KeyEvent evt, Phase phase) {
        digitOf(evt.getKeyCode()).ifPresent(digit -> this.spells.spell(digit, phase, modifiersOf(evt), this.offer(evt)));
    }

    /** The digit {@code code} is, on the digit row or the numpad, from one to nine; empty for any other key. */
    static OptionalInt digitOf(int code) {
        if (code >= KeyEvent.VK_1 && code <= KeyEvent.VK_9) {
            return OptionalInt.of(code - KeyEvent.VK_0);
        }
        if (code >= KeyEvent.VK_NUMPAD1 && code <= KeyEvent.VK_NUMPAD9) {
            return OptionalInt.of(code - KeyEvent.VK_NUMPAD0);
        }
        return OptionalInt.empty();
    }

    /** The chords of the two developer's panels anywhere in the window, Alt, and any other key, for the dev panel's own shortcuts. */
    private boolean dispatchShortcut(KeyEvent evt) {
        if (this.isRepeated(evt)) {
            return true;
        }
        Shortcut key = Shortcut.OTHER;
        if (evt.getKeyCode() == KeyEvent.VK_ALT) {
            key = Shortcut.ALT;
        } else if (KeyStroke.getKeyStrokeForEvent(evt).equals(DEV_PANEL_KEY)) {
            key = Shortcut.DEV_PANEL;
        } else if (KeyStroke.getKeyStrokeForEvent(evt).equals(WAVE_PANEL_KEY)) {
            key = Shortcut.WAVE_PANEL;
        }
        return this.shortcuts.shortcut(key, phaseOf(evt), this.offer(evt));
    }

    /**
     * Whether a key that acts once a press only goes on being held. One press of the cancel key may cancel something, open the
     * menu or close it, and one of the pause key send a round or pause, never one after the other, and the focus moves between
     * those: only here is each press seen, and the release. A held key still writes in a text field.
     */
    private boolean isRepeated(KeyEvent evt) {
        Optional<GameKey> key = GameKey.of(evt.getKeyCode()).filter(ONCE_A_PRESS::contains);
        if (key.isEmpty()) {
            return false;
        }
        if (evt.getID() != KeyEvent.KEY_PRESSED) {
            this.held.remove(key.get());
            return false;
        }
        boolean first = this.held.add(key.get());
        return !first && !(key.get() == GameKey.PAUSE && evt.getComponent().getInputMethodRequests() != null);
    }

    private BooleanSupplier offer(KeyEvent evt) {
        return () -> this.devShortcut.test(KeyStroke.getKeyStrokeForEvent(evt));
    }

    private static Modifiers modifiersOf(KeyEvent evt) {
        return new Modifiers(evt.isAltDown(), evt.isControlDown(), evt.isMetaDown());
    }

    private static Phase phaseOf(KeyEvent evt) {
        return switch (evt.getID()) {
            case KeyEvent.KEY_PRESSED -> Phase.PRESSED;
            case KeyEvent.KEY_RELEASED -> Phase.RELEASED;
            default -> Phase.TYPED;
        };
    }
}
