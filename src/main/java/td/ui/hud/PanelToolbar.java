package td.ui.hud;

import td.ui.paint.Hud;
import td.util.ThreadConfined;

import javax.swing.JPanel;

import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.Insets;
import java.io.Serial;

/** The row under the board: the spell bar, as wide as its tiles and gone with none, then the tower tiles. */
@ThreadConfined(value = ThreadConfined.Owner.EVENT_DISPATCH_THREAD)
public final class PanelToolbar extends JPanel {
    @Serial
    private static final long serialVersionUID = 1L;
    /** Between the spell bar and the tower tiles. */
    private static final int GAP = 6;

    private final PanelSpellBar spells = new PanelSpellBar();
    private final PanelTowerSelector shop = new PanelTowerSelector();

    public PanelToolbar() {
        super(new GridBagLayout());
        setBackground(Hud.BACKGROUND);
        GridBagConstraints at = new GridBagConstraints();
        at.gridx = 0;
        at.fill = GridBagConstraints.VERTICAL;
        at.insets = new Insets(0, 0, 0, GAP);
        add(this.spells, at);
        at = new GridBagConstraints();
        at.gridx = 1;
        at.weightx = 1;
        at.fill = GridBagConstraints.HORIZONTAL;
        add(this.shop, at);
    }

    /** The spell bar, left of the tower tiles. */
    public PanelSpellBar spells() {
        return this.spells;
    }

    /** The tower tiles. */
    public PanelTowerSelector shop() {
        return this.shop;
    }
}
