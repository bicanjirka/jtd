package td.ui.hud;

import td.ui.control.HudControls;
import td.ui.paint.Hud;
import td.util.ThreadConfined;

import javax.swing.JPanel;

import java.io.Serial;

/**
 * The panel under the board: the spell tiles, gone with none, then the tower tiles, with one gap left of, between and
 * right of the two groups.
 */
@ThreadConfined(value = ThreadConfined.Owner.EVENT_DISPATCH_THREAD)
public final class PanelToolbar extends JPanel {
    @Serial
    private static final long serialVersionUID = 1L;
    /** Between two tiles of one group, and the least between the groups. */
    static final int TILE_GAP = 6;

    private final PanelSpellBar spells = new PanelSpellBar();
    private final PanelTowerSelector shop = new PanelTowerSelector();

    public PanelToolbar() {
        super(new EqualGapsLayout(TILE_GAP));
        setBackground(Hud.BACKGROUND);
        setBorder(HudControls.panelBorder("Spells & Towers"));
        add(this.spells);
        add(this.shop);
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
