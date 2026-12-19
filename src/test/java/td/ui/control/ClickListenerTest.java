package td.ui.control;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import td.fixtures.EventDispatchThreadExtension;
import td.fixtures.PointerFixtures;

import javax.swing.JPanel;

import java.awt.Point;
import java.awt.event.MouseEvent;
import java.util.ArrayList;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

@ExtendWith(EventDispatchThreadExtension.class)
class ClickListenerTest {

    private final List<Point> clicks = new ArrayList<>();
    private final JPanel target = new JPanel();

    ClickListenerTest() {
        this.target.addMouseListener(new ClickListener((MouseEvent press) -> this.clicks.add(press.getPoint())));
    }

    @Test
    void aPointerThatDriftsWhileItClicksStillClicksWhereItPressed() {
        PointerFixtures.drag(this.target, new Point(50, 50), new Point(52, 49));

        assertThat(this.clicks).containsExactly(new Point(50, 50));
    }

    @Test
    void aPressDraggedAwayBeforeItIsLetGoClicksNothing() {
        PointerFixtures.drag(this.target, new Point(50, 50), new Point(250, 50));

        assertThat(this.clicks).isEmpty();
    }
}
