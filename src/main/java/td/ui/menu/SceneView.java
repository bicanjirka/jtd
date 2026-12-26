package td.ui.menu;

import java.awt.Rectangle;

/** The menu a scene is painted over, and the card that is a window on the scene. */
record SceneView(int width, int height, Rectangle card) {

    /** The menu height the scenes' lengths are given for. */
    private static final double DRAWN_FOR = 760;
    /** Where in its card a scene has its middle: clear of the lanes' sketch and the text. */
    private static final double FOCUS_ACROSS = 0.33;
    private static final double FOCUS_DOWN = 0.27;

    double unit() {
        return this.height / DRAWN_FOR;
    }

    double focusX() {
        return this.card.x + this.card.width * FOCUS_ACROSS;
    }

    double focusY() {
        return this.card.y + this.card.height * FOCUS_DOWN;
    }
}
