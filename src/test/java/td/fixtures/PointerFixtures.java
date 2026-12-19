package td.fixtures;

import java.awt.Component;
import java.awt.Point;
import java.awt.event.MouseEvent;

/** A hand on the left mouse button, as the window system reports it to a component. */
public final class PointerFixtures {

    private PointerFixtures() {
    }

    /** A press and a release at one point of {@code target}. */
    public static void click(Component target, int x, int y) {
        drag(target, new Point(x, y), new Point(x, y));
    }

    /** A press at {@code from} and a release at {@code to}, with no click event, as Windows sends none after a move. */
    public static void drag(Component target, Point from, Point to) {
        send(target, MouseEvent.MOUSE_PRESSED, from);
        send(target, MouseEvent.MOUSE_RELEASED, to);
    }

    private static void send(Component target, int id, Point at) {
        target.dispatchEvent(new MouseEvent(target, id, 0, 0, at.x, at.y, 1, false, MouseEvent.BUTTON1));
    }
}
