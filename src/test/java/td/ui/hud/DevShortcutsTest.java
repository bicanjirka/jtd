package td.ui.hud;

import org.junit.jupiter.api.Test;

import javax.swing.KeyStroke;

import java.awt.event.InputEvent;
import java.awt.event.KeyEvent;

import static org.assertj.core.api.Assertions.assertThat;

class DevShortcutsTest {

    @Test
    void aStrokesChipReadsShiftFirstThenItsKey() {
        KeyStroke clearAll = KeyStroke.getKeyStroke(KeyEvent.VK_K, InputEvent.ALT_DOWN_MASK | InputEvent.SHIFT_DOWN_MASK);
        KeyStroke slower = KeyStroke.getKeyStroke(KeyEvent.VK_COMMA, InputEvent.ALT_DOWN_MASK);

        assertThat(DevShortcuts.chipLabel(clearAll)).isEqualTo("⇧K");
        assertThat(DevShortcuts.chipLabel(slower)).isEqualTo(",");
    }
}
