package td.ui.tower;

import td.ui.render.TowerLook;

import java.awt.Graphics2D;

/** A tower's icon: the toolbar's button and the Info pane's glyph of a tower show its work at rest, fitted to a cell. */
public final class TowerIcons {

    private TowerIcons() {
    }

    /** {@code look}'s icon centred on the pen, a cell {@code cell} wide. */
    public static void paint(Graphics2D g2, TowerLook look, double cell) {
        WorkSprites.paintIcon(g2, look, TowerWorks.designOf(look), cell);
    }
}
