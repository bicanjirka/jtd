package td.ui.hud;

import td.ui.control.HudControls;
import td.ui.paint.Hud;
import td.ui.sheet.TooltipDelays;
import td.ui.sheet.TooltipPlacement;
import td.util.ThreadConfined;

import javax.swing.BorderFactory;
import javax.swing.JLayeredPane;
import javax.swing.JPanel;
import javax.swing.SwingUtilities;
import javax.swing.Timer;
import javax.swing.border.EmptyBorder;

import java.awt.BorderLayout;
import java.awt.Component;
import java.awt.Point;
import java.awt.Rectangle;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.io.Serial;
import java.util.Optional;
import java.util.function.Function;

/**
 * A round's enemies under what names the round in the header, for as long as the pointer rests there: the Waves panel
 * is covered while a tower is selected. Nothing in it is pointed at, so it goes as the pointer leaves.
 */
@ThreadConfined(value = ThreadConfined.Owner.EVENT_DISPATCH_THREAD)
final class RoundPopup extends JPanel {
    @Serial
    private static final long serialVersionUID = 1L;

    private static final int PADDING = 8;

    private final JLayeredPane layer;
    private final transient PanelWaveInfo rounds;
    private final RoundSheet sheet = new RoundSheet(PanelGameConsole.WIDTH - 2 * PADDING - 2, Hud.RAISED);
    private final Timer openTimer = new Timer(TooltipDelays.standard().openMs(), _ -> this.open());
    private transient Optional<Pointed> pointed = Optional.empty();

    /** A round, from 0, and where in its source's coordinates it is named. */
    record Spot(int round, Rectangle place) {
    }

    /** Where the pointer is, and what it is on there. */
    private record Pointed(Component source, Point at, Function<Point, Optional<Spot>> spotAt, Spot spot) {

        /** Whether what the pointer rests on still names the same round. */
        boolean holds() {
            return this.source.isShowing() && this.spotAt.apply(this.at).filter(now -> now.round() == this.spot.round()).isPresent();
        }
    }

    RoundPopup(JLayeredPane layer, PanelWaveInfo rounds) {
        this.layer = layer;
        this.rounds = rounds;
        this.openTimer.setRepeats(false);
        this.setLayout(new BorderLayout());
        this.setBackground(Hud.RAISED);
        this.setBorder(BorderFactory.createCompoundBorder(HudControls.outlineBorder(), new EmptyBorder(PADDING, PADDING, PADDING, PADDING)));
        this.add(this.sheet);
    }

    /** Whether the panel that shows the next round is out of sight. */
    boolean isPanelCovered() {
        return !this.rounds.isVisible();
    }

    /** Opens under the skull of a round of {@code strip}: the one in play and the one to prepare for, no later one. */
    void watchSkulls(StatusIcon strip) {
        this.watch(strip, point -> this.skullAt(strip, point));
    }

    /** Whether {@code point} of {@code strip} is on a skull it opens under. */
    boolean isOnSkull(StatusIcon strip, Point point) {
        return this.skullAt(strip, point).isPresent();
    }

    private Optional<Spot> skullAt(StatusIcon strip, Point point) {
        return strip.roundAt(point).stream().filter(round -> this.rounds.roundAt(round).isPresent())
                .mapToObj(round -> new Spot(round, strip.placeOf(round))).findFirst();
    }

    /** Opens under {@code source} while the pointer rests where {@code spotAt} names a round. */
    void watch(Component source, Function<Point, Optional<Spot>> spotAt) {
        MouseAdapter pointer = new MouseAdapter() {
            @Override
            public void mouseEntered(MouseEvent event) {
                this.mouseMoved(event);
            }

            @Override
            public void mouseMoved(MouseEvent event) {
                RoundPopup.this.pointAt(spotAt.apply(event.getPoint())
                        .map(spot -> new Pointed(source, event.getPoint(), spotAt, spot)));
            }

            @Override
            public void mouseExited(MouseEvent event) {
                RoundPopup.this.close();
            }
        };
        source.addMouseListener(pointer);
        source.addMouseMotionListener(pointer);
    }

    private void pointAt(Optional<Pointed> now) {
        boolean same = now.map(Pointed::spot).equals(this.pointed.map(Pointed::spot));
        if (!same) {
            this.close();
            now.ifPresent(_ -> this.openTimer.restart());
        }
        this.pointed = now;
    }

    private void open() {
        this.pointed.filter(Pointed::holds).ifPresent(on -> {
            this.sheet.show(this.rounds.level(), this.rounds.roundAt(on.spot().round()));
            this.layer.add(this, JLayeredPane.POPUP_LAYER, 0);
            this.setSize(this.getPreferredSize());
            this.setLocation(TooltipPlacement.below(SwingUtilities.convertRectangle(on.source(), on.spot().place(), this.layer),
                    this.getSize(), new Rectangle(this.layer.getSize())));
            this.validate();
            this.repaint();
        });
    }

    /** Closes it, and forgets what the pointer rests on. */
    void close() {
        this.openTimer.stop();
        this.pointed = Optional.empty();
        if (this.getParent() != null) {
            Rectangle was = this.getBounds();
            this.layer.remove(this);
            this.layer.repaint(was);
        }
    }

    /** On the render pulse: moves the enemies, and closes once the round is no longer named where the pointer rests. */
    void doTick(int gameTime) {
        if (this.getParent() == null) {
            return;
        }
        if (this.pointed.filter(Pointed::holds).isEmpty()) {
            this.close();
        } else {
            this.sheet.doTick(gameTime);
        }
    }
}
