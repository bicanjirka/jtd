package td.ui.hud;

import td.ui.control.GameKey;
import td.ui.control.HudButton;
import td.ui.control.HudControls;
import td.ui.control.HudTextField;
import td.ui.control.HudToggleButton;
import td.ui.control.KeyBinder;
import td.util.ThreadConfined;

import javax.swing.JComponent;
import javax.swing.KeyStroke;

import java.awt.Rectangle;
import java.awt.event.FocusAdapter;
import java.awt.event.FocusEvent;
import java.awt.event.InputEvent;
import java.awt.event.KeyEvent;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import java.util.function.BooleanSupplier;
import java.util.function.Consumer;

/**
 * The dev panel's keys: the Alt stroke that presses each control, the chip that shows it while Alt is held, and what
 * Enter and Esc do on its fields. A shortcut on a field gives it the focus; Enter applies it and hands the keys back
 * to the board, as Esc does, and while a field has the focus the button Enter presses shows the Enter chip.
 */
@ThreadConfined(value = ThreadConfined.Owner.EVENT_DISPATCH_THREAD)
final class DevShortcuts {

    private final List<Shortcut> shortcuts = new ArrayList<>();
    private final List<HudButton> submitButtons = new ArrayList<>();
    private final Map<String, Runnable> openers = new HashMap<>();

    private boolean chipsRevealed = false;
    private Optional<HudButton> enterTarget = Optional.empty();
    private Runnable onReleaseFocus = () -> {
    };

    /** Called when a field gives the keys back, so the board's keys work again. */
    void onReleaseFocus(Runnable listener) {
        this.onReleaseFocus = listener;
    }

    /** Gives the keys back to the board. */
    void releaseFocus() {
        this.onReleaseFocus.run();
    }

    /**
     * Runs the control bound to {@code stroke}, if any.
     *
     * @return whether a control ran
     */
    boolean run(KeyStroke stroke) {
        Optional<Shortcut> match = this.shortcuts.stream().filter(s -> s.stroke().equals(stroke)).findFirst();
        match.ifPresent(s -> {
            this.openers.getOrDefault(s.group(), () -> {
            }).run();
            s.target().press().run();
        });
        return match.isPresent();
    }

    /** Runs {@code opener} before any key of {@code group} presses its control, for a section that may be folded away. */
    void openFirst(String group, Runnable opener) {
        this.openers.put(group, opener);
    }

    /**
     * Shows every control's Alt chip while {@code revealed}, drawn over the controls so nothing moves; hidden, the
     * Enter chip comes back on the button of a focused field.
     */
    void reveal(boolean revealed) {
        if (revealed != this.chipsRevealed) {
            this.chipsRevealed = revealed;
            this.refreshChips();
        }
    }

    private void refreshChips() {
        this.submitButtons.forEach(button -> button.setFace(button.face().withOverlayChip("")));
        for (Shortcut shortcut : this.shortcuts) {
            shortcut.target().chip().accept(this.chipsRevealed ? chipLabel(shortcut.stroke()) : "");
        }
        if (!this.chipsRevealed) {
            this.enterTarget.ifPresent(button -> button.setFace(button.face().withOverlayChip(GameKey.CONFIRM.chip())));
        }
    }

    /** Every shortcut under its group's name, a line each, in the order they were bound. */
    String listing() {
        StringBuilder text = new StringBuilder();
        String group = "";
        for (Shortcut shortcut : this.shortcuts) {
            if (!shortcut.group().equals(group)) {
                group = shortcut.group();
                text.append('\n').append(group).append('\n');
            }
            text.append(keyName(shortcut.stroke())).append("  ").append(shortcut.name()).append('\n');
        }
        return text.toString();
    }

    /**
     * Enter runs {@code action}, as pressing {@code button} does; once it applies, the keys go back to the board, so
     * a typed command reads like a shortcut. A field whose text didn't apply keeps the focus. While the field has the
     * focus, it is in sight and {@code button} shows the Enter chip.
     */
    void submitOnEnter(HudTextField field, HudButton button, BooleanSupplier action) {
        field.addActionListener(_ -> {
            if (action.getAsBoolean()) {
                this.onReleaseFocus.run();
            }
        });
        if (!this.submitButtons.contains(button)) {
            this.submitButtons.add(button);
            button.setBorder(HudControls.paddingForChip(button, GameKey.CONFIRM.chip()));
        }
        field.addFocusListener(new FocusAdapter() {
            @Override
            public void focusGained(FocusEvent evt) {
                field.scrollRectToVisible(new Rectangle(field.getSize()));
                DevShortcuts.this.enterTarget = Optional.of(button);
                DevShortcuts.this.refreshChips();
            }

            @Override
            public void focusLost(FocusEvent evt) {
                DevShortcuts.this.enterTarget = Optional.empty();
                DevShortcuts.this.refreshChips();
            }
        });
    }

    void releaseFocusOnEscape(HudTextField field) {
        KeyBinder.bind(field, JComponent.WHEN_FOCUSED, KeyEvent.VK_ESCAPE, this::releaseFocus);
    }

    /** A shortcut that presses {@code control}; its chip shows on it. */
    void bind(String group, KeyStroke stroke, String name, HudButton control) {
        this.shortcuts.add(new Shortcut(group, stroke, name, new ShortcutTarget(control::doClick,
                label -> control.setFace(control.face().withOverlayChip(label)))));
    }

    void bind(String group, KeyStroke stroke, String name, HudToggleButton control) {
        this.shortcuts.add(new Shortcut(group, stroke, name, new ShortcutTarget(control::doClick,
                label -> control.setFace(control.face().withOverlayChip(label)))));
    }

    /** A shortcut that opens or closes {@code choice}'s list; its chip shows on the choice's button. */
    void bind(String group, KeyStroke stroke, String name, ChoiceButton<?> choice) {
        this.shortcuts.add(new Shortcut(group, stroke, name, new ShortcutTarget(choice::toggle, choice::showChip)));
    }

    /** A shortcut that gives {@code field} the focus with its text selected; its chip shows on the field. */
    void bind(String group, KeyStroke stroke, String name, HudTextField field) {
        this.shortcuts.add(new Shortcut(group, stroke, name, new ShortcutTarget(() -> {
            field.requestFocusInWindow();
            field.selectAll();
        }, field::showChip)));
    }

    /** A stroke as its chip shows it: the key, after ⇧ when Shift is part of it. */
    static String chipLabel(KeyStroke stroke) {
        boolean shift = (stroke.getModifiers() & InputEvent.SHIFT_DOWN_MASK) != 0;
        String key = switch (stroke.getKeyCode()) {
            case KeyEvent.VK_COMMA -> ",";
            case KeyEvent.VK_PERIOD -> ".";
            default -> KeyEvent.getKeyText(stroke.getKeyCode());
        };
        return (shift ? "⇧" : "") + key;
    }

    static KeyStroke alt(int keyCode) {
        return KeyStroke.getKeyStroke(keyCode, InputEvent.ALT_DOWN_MASK);
    }

    static KeyStroke altShift(int keyCode) {
        return KeyStroke.getKeyStroke(keyCode, InputEvent.ALT_DOWN_MASK | InputEvent.SHIFT_DOWN_MASK);
    }

    private static String keyName(KeyStroke stroke) {
        boolean shift = (stroke.getModifiers() & InputEvent.SHIFT_DOWN_MASK) != 0;
        return "alt+" + (shift ? "shift+" : "") + KeyEvent.getKeyText(stroke.getKeyCode()).toLowerCase(Locale.ROOT);
    }

    /** A key and the control it presses. */
    private record Shortcut(String group, KeyStroke stroke, String name, ShortcutTarget target) {
    }

    /** What a shortcut presses, and how it shows a chip on that control, or takes it away given "". */
    private record ShortcutTarget(Runnable press, Consumer<String> chip) {
    }
}
