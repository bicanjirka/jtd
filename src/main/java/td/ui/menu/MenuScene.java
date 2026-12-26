package td.ui.menu;

import java.awt.Graphics2D;

/** The place a level is set in, painted over the whole menu; the level's card is a window on it. */
@FunctionalInterface
interface MenuScene {

    /**
     * Paints every pixel of {@code view}.
     *
     * @param seconds how long the place has been moving; what is painted never jumps as it grows
     */
    void paint(Graphics2D g, SceneView view, double seconds);
}
