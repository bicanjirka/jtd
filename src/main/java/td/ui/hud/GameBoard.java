package td.ui.hud;


import td.board.BoardGeometry;
import td.ui.board.Headroom;
import td.ui.paint.Hud;
import td.util.ThreadConfined;
import td.world.GameWorld;

import javax.swing.GroupLayout;
import javax.swing.JPanel;
import javax.swing.SwingUtilities;

import java.awt.Dimension;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.Point;
import java.awt.event.MouseEvent;
import java.io.Serial;
import java.util.function.Consumer;
import java.util.function.Predicate;

/**
 * The board component, drawn at the zoom its size allows under its {@link Headroom}. {@link #paint} skips
 * {@code super.paint()} and hands the graphics to the frame painter, whose background fill clears
 * the previous frame.
 */
@ThreadConfined(value = ThreadConfined.Owner.EVENT_DISPATCH_THREAD)
public class GameBoard extends JPanel {
    @Serial
    private static final long serialVersionUID = 1L;

    private final GameWorld context;
    private Consumer<Graphics2D> onPaint = _ -> {
    };
    private Predicate<Graphics2D> isReady = _ -> true;

    public GameBoard(GameWorld context) {
        this.context = context;
        initComponents();
    }

    /** What paints the frame, at board pixels, once the zoom is applied. */
    public void onPaint(Consumer<Graphics2D> painter) {
        this.onPaint = painter;
    }

    /** What says whether {@link #onPaint}'s painter would have its frame painted at once, handed the same graphics; until then it is seen to. */
    public void onAskReady(Predicate<Graphics2D> ready) {
        this.isReady = ready;
    }

    /** Whether a {@link #paint} on {@code g} would not be held up. */
    boolean isReady(Graphics g) {
        Graphics2D g2 = this.atBoardPixels(g);
        try {
            return this.isReady.test(g2);
        } finally {
            g2.dispose();
        }
    }

    public void paint(Graphics g) {
        // The zoomed frame can stop a pixel short of the component's edge.
        g.setColor(Hud.BACKGROUND);
        g.fillRect(0, 0, this.getWidth(), this.getHeight());
        Graphics2D g2 = this.atBoardPixels(g);
        try {
            this.onPaint.accept(g2);
        } finally {
            g2.dispose();
        }
    }

    private Graphics2D atBoardPixels(Graphics g) {
        Graphics2D g2 = (Graphics2D) g.create();
        double factor = this.zoom().factor();
        g2.translate(0, this.headroom());
        g2.scale(factor, factor);
        return g2;
    }

    /** The zoom the board is drawn at, from the size the layout gave it. */
    public BoardZoom zoom() {
        BoardGeometry board = this.context.getBoard();
        return BoardZoom.fit(new Dimension(board.pixelWidth(), board.pixelHeight() + Headroom.pixels(board.scale())), this.getSize());
    }

    /** How far down the component the board begins, in its own pixels. */
    public int headroom() {
        return this.zoom().toView(Headroom.pixels(this.context.getBoard().scale()));
    }

    /** The board pixel under {@code evt}, whichever component received it; over the board's top edge it is negative. */
    public Point boardPixelAt(MouseEvent evt) {
        Point here = SwingUtilities.convertPoint(evt.getComponent(), evt.getPoint(), this);
        BoardZoom zoom = this.zoom();
        return new Point(zoom.toBoard(here.x), zoom.toBoard(here.y - this.headroom()));
    }

    /** Sizes the board, at its natural zoom, for a level of {@code width} x {@code height} cells. */
    public void recalculateBoard(int width, int height) {
        int scale = this.context.getBoard().scale();
        int realW = width * scale;
        int realH = height * scale + Headroom.pixels(scale);
        GroupLayout layout = new GroupLayout(this);
        this.setLayout(layout);
        layout.setHorizontalGroup(
                layout.createParallelGroup(GroupLayout.Alignment.LEADING)
                        .addGap(0, realW, Short.MAX_VALUE)
        );
        layout.setVerticalGroup(
                layout.createParallelGroup(GroupLayout.Alignment.LEADING)
                        .addGap(0, realH, Short.MAX_VALUE)
        );
    }

    private void initComponents() {
        this.setDoubleBuffered(true);
    }

}
