package td.ui.control;

import td.ui.paint.Hud;
import td.util.ThreadConfined;

import javax.swing.JTextField;
import javax.swing.plaf.basic.BasicTextFieldUI;

import java.awt.Graphics;
import java.awt.Graphics2D;
import java.io.Serial;

/**
 * A text input in the HUD look. Swing's cross-platform basic delegate paints it, never the
 * platform look-and-feel, so it looks the same on every OS.
 */
@ThreadConfined(value = ThreadConfined.Owner.EVENT_DISPATCH_THREAD)
public final class HudTextField extends JTextField implements GhostText {

    @Serial
    private static final long serialVersionUID = 1L;

    private String ghost = "";
    private String chip = "";

    public HudTextField(String text, int columns) {
        super(text, columns);
        setUI(new BasicTextFieldUI());
        FieldLook.style(this);
    }

    @Override
    public void setGhostText(String ghost) {
        if (!ghost.equals(this.ghost)) {
            this.ghost = ghost;
            repaint();
        }
    }

    /** A key chip over the field's corner for a moment, as the dev panel shows while Alt is held; "" for none. */
    public void showChip(String label) {
        if (!label.equals(this.chip)) {
            this.chip = label;
            repaint();
        }
    }

    @Override
    protected void paintComponent(Graphics g) {
        FieldLook.paintGround(g, this);
        super.paintComponent(g);
        if (!this.chip.isEmpty()) {
            Hud.paintChip((Graphics2D) g, this.chip, 1, 1, Hud.CHIP_BORDER, Hud.FOREGROUND);
        }
        FieldLook.paintGhost(g, this, this.ghost);
    }
}
