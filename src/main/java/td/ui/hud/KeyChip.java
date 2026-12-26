package td.ui.hud;

import td.ui.control.GameKey;
import td.ui.paint.Hud;
import td.util.ThreadConfined;

import javax.swing.JComponent;

import java.awt.Dimension;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.io.Serial;

/** The chip of a key on its own, beside a control that has no corner to wear it in; at the right of a wider place. */
@ThreadConfined(value = ThreadConfined.Owner.EVENT_DISPATCH_THREAD)
final class KeyChip extends JComponent {

    @Serial
    private static final long serialVersionUID = 1L;

    private final GameKey key;

    KeyChip(GameKey key) {
        this.key = key;
    }

    @Override
    public Dimension getPreferredSize() {
        return new Dimension(Hud.chipRoom(this, this.key.chip()) - Hud.CHIP_INSET - Hud.CHIP_GAP, Hud.CHIP_SIZE);
    }

    @Override
    public Dimension getMinimumSize() {
        return this.getPreferredSize();
    }

    @Override
    protected void paintComponent(Graphics g) {
        Hud.paintChip((Graphics2D) g, this.key.chip(), this.getWidth() - this.getPreferredSize().width,
                (this.getHeight() - Hud.CHIP_SIZE) / 2f, Hud.CHIP_BORDER, Hud.FOREGROUND);
    }
}
