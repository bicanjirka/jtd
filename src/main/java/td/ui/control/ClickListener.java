package td.ui.control;

import td.util.ThreadConfined;

import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.util.Optional;
import java.util.function.Consumer;

/**
 * What counts as a click on a component that is no button: a press let go near where it was made. It is told as the
 * press, since that is what the player aimed at; a pointer dragged further away before letting go takes it back.
 *
 * <p>AWT's own {@code mouseClicked} is no use in a game: on Windows it never comes once the pointer has moved by a
 * single pixel between the press and the release, so a click made in a hurry is lost.
 */
@ThreadConfined(value = ThreadConfined.Owner.EVENT_DISPATCH_THREAD)
public final class ClickListener extends MouseAdapter {

    /** How far, in pixels, a hurried hand drifts while it clicks. */
    private static final int DRIFT = 10;

    private final Consumer<MouseEvent> onClick;
    private Optional<MouseEvent> press = Optional.empty();

    /** @param onClick takes the press a click was made of: its point, its button and the component under it */
    public ClickListener(Consumer<MouseEvent> onClick) {
        this.onClick = onClick;
    }

    @Override
    public void mousePressed(MouseEvent event) {
        this.press = Optional.of(event);
    }

    @Override
    public void mouseReleased(MouseEvent event) {
        Optional<MouseEvent> clicked = this.press.filter(pressed -> pressed.getButton() == event.getButton());
        if (clicked.isPresent()) {
            this.press = Optional.empty();
        }
        clicked.filter(pressed -> pressed.getPoint().distance(event.getPoint()) <= DRIFT).ifPresent(this.onClick);
    }
}
