package td.ui.hud;

import td.ui.control.GameKey;
import td.ui.control.HudControls;
import td.ui.control.KeyBinder;
import td.ui.paint.Hud;
import td.util.ThreadConfined;

import javax.swing.BorderFactory;
import javax.swing.JComponent;
import javax.swing.JLayeredPane;
import javax.swing.JPanel;
import javax.swing.SwingUtilities;
import javax.swing.border.EmptyBorder;

import java.awt.AWTEvent;
import java.awt.Component;
import java.awt.Container;
import java.awt.Dimension;
import java.awt.GridBagLayout;
import java.awt.KeyboardFocusManager;
import java.awt.Point;
import java.awt.Toolkit;
import java.awt.event.AWTEventListener;
import java.awt.event.FocusAdapter;
import java.awt.event.FocusEvent;
import java.awt.event.HierarchyBoundsAdapter;
import java.awt.event.HierarchyEvent;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.io.Serial;

/**
 * A small panel of controls that a button opens under itself, on the window's popup layer. It has the keys while it is
 * open, and Tab goes round its own controls. Enter, Esc, a press anywhere else and the focus going elsewhere take it
 * down.
 */
@ThreadConfined(value = ThreadConfined.Owner.EVENT_DISPATCH_THREAD)
final class SoundPanel extends JPanel {

    @Serial
    private static final long serialVersionUID = 1L;

    private static final int GAP = 4;
    /** What stays free between the panel and the window's edge. */
    private static final int MARGIN = 6;
    private static final int PADDING = 8;

    private final JComponent anchor;
    private final transient AWTEventListener outsidePress = this::outsidePress;
    private final transient FocusWatch focus = new FocusWatch();
    private transient Runnable onReleaseFocus = () -> {
    };

    /** Its controls are added to it as to any panel, by a grid bag's constraints. */
    SoundPanel(JComponent anchor) {
        super(new GridBagLayout());
        this.anchor = anchor;
        this.setBackground(Hud.RAISED);
        this.setBorder(BorderFactory.createCompoundBorder(HudControls.outlineBorder(),
                new EmptyBorder(PADDING, PADDING, PADDING, PADDING)));
        // It can have the focus as it is; declared focusable, it would be a stop of its own for Tab.
        this.setFocusCycleRoot(true);
        this.addFocusListener(this.focus);
        // With no listener of its own, a press on its ground would go to whatever lies under it.
        this.addMouseListener(new MouseAdapter() {
        });
        KeyBinder.bind(this, WHEN_ANCESTOR_OF_FOCUSED_COMPONENT, GameKey.CONFIRM, this::takeDown);
        KeyBinder.bind(this, WHEN_ANCESTOR_OF_FOCUSED_COMPONENT, GameKey.CANCEL, this::takeDown);
        anchor.addHierarchyBoundsListener(new HierarchyBoundsAdapter() {
            @Override
            public void ancestorMoved(HierarchyEvent evt) {
                if (SoundPanel.this.isOpen()) {
                    SoundPanel.this.place();
                }
            }
        });
    }

    /** Called when it is taken down while it has the keys, so they go back to the board. */
    void onReleaseFocus(Runnable listener) {
        this.onReleaseFocus = listener;
    }

    boolean isOpen() {
        return this.getParent() != null;
    }

    /** What its button does. */
    void toggle() {
        if (this.isOpen()) {
            this.takeDown();
        } else {
            this.open();
        }
    }

    private void open() {
        SwingUtilities.getRootPane(this.anchor).getLayeredPane().add(this, JLayeredPane.POPUP_LAYER, 0);
        this.place();
        Toolkit.getDefaultToolkit().addAWTEventListener(this.outsidePress, AWTEvent.MOUSE_EVENT_MASK);
        this.requestFocusInWindow();
    }

    /** Under its button, their right edges in line where the window's edge leaves room. */
    private void place() {
        Container layers = this.getParent();
        Point corner = SwingUtilities.convertPoint(this.anchor, this.anchor.getWidth(), this.anchor.getHeight(), layers);
        Dimension size = this.getPreferredSize();
        this.setBounds(Math.min(corner.x, layers.getWidth() - MARGIN) - size.width, corner.y + GAP, size.width, size.height);
        this.validate();
        layers.repaint();
    }

    private void takeDown() {
        if (!this.isOpen()) {
            return;
        }
        boolean hadFocus = SwingUtilities.findFocusOwner(this) != null;
        Toolkit.getDefaultToolkit().removeAWTEventListener(this.outsidePress);
        Container layers = this.getParent();
        layers.remove(this);
        layers.repaint();
        if (hadFocus) {
            this.onReleaseFocus.run();
        }
    }

    /** Listens to mouse events only, so every event is one. Its button takes it down by itself. */
    private void outsidePress(AWTEvent event) {
        MouseEvent mouse = (MouseEvent) event;
        if (mouse.getID() == MouseEvent.MOUSE_PRESSED && mouse.getComponent() != this.anchor && !this.holds(mouse.getComponent())) {
            this.takeDown();
        }
    }

    private boolean holds(Component component) {
        return component != null && SwingUtilities.isDescendingFrom(component, this);
    }

    /** Any of its parts may have the keys, so each is watched for losing them. */
    @Override
    protected void addImpl(Component part, Object constraints, int index) {
        super.addImpl(part, constraints, index);
        part.addFocusListener(this.focus);
    }

    /** Takes the panel down as the focus goes elsewhere in the window; another window in front only borrows it. */
    private final class FocusWatch extends FocusAdapter {

        /** The focus comes from the window's cycle, which goes on until told: Shift+Tab would step out of the panel. */
        @Override
        public void focusGained(FocusEvent evt) {
            KeyboardFocusManager.getCurrentKeyboardFocusManager().setGlobalCurrentFocusCycleRoot(SoundPanel.this);
        }

        @Override
        public void focusLost(FocusEvent evt) {
            if (!evt.isTemporary() && !SoundPanel.this.holds(evt.getOppositeComponent())) {
                SoundPanel.this.takeDown();
            }
        }
    }
}
