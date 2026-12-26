package td.ui.hud;

import td.ui.paint.Hud;
import td.util.ThreadConfined;

import javax.swing.JPanel;
import javax.swing.SwingUtilities;

import java.awt.Component;
import java.awt.Graphics2D;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.Point;
import java.awt.Rectangle;
import java.io.Serial;
import java.util.function.Consumer;

/** Where the board stands in the game window, as large as fits, with the results over it. */
@ThreadConfined(value = ThreadConfined.Owner.EVENT_DISPATCH_THREAD)
final class BoardRoom extends JPanel {

    @Serial
    private static final long serialVersionUID = 1L;

    private final ResultsOverlay results = new ResultsOverlay();
    private final JPanel boardPanel = new JPanel(new GridBagLayout());
    private final transient BoardPanelPointer pointer;

    /**
     * @param clicked a click on the board, at its board pixel
     * @param moved   the pointer moved over the board, to its board pixel
     */
    BoardRoom(GameBoard board, Consumer<Point> clicked, Consumer<Point> moved) {
        this.setLayout(new BoardFitLayout(this.boardPanel));
        this.setBackground(Hud.BACKGROUND);
        this.boardPanel.setBackground(Hud.BACKGROUND);
        this.boardPanel.setForeground(Hud.FOREGROUND);
        this.pointer = new BoardPanelPointer(this.boardPanel, board, clicked, moved);
        // Over the room, not the board: the card is wider than the narrowest levels.
        this.add(this.results);
        this.add(this.boardPanel);
    }

    ResultsOverlay results() {
        return this.results;
    }

    BoardPanelPointer pointer() {
        return this.pointer;
    }

    /** Puts the board in its place, all of it. */
    void place(GameBoard board) {
        GridBagConstraints constraints = new GridBagConstraints();
        constraints.gridx = 0;
        constraints.gridy = 0;
        constraints.fill = GridBagConstraints.BOTH;
        constraints.weightx = 0.1;
        constraints.weighty = 0.1;
        this.boardPanel.add(board, constraints);
    }

    /**
     * The board's part of the room, not the board: repainting the board alone paints over the results without
     * repainting them.
     */
    void repaintWhatChanges() {
        Rectangle changing = this.boardPanel.getBounds();
        this.results.nextFadeStep().ifPresent(changing::add);
        this.repaint(changing);
    }

    /** Paints the board alone where it stands in {@code content}, from that one's corner. */
    void paintBoard(Graphics2D g, Component content) {
        Point corner = SwingUtilities.convertPoint(this.boardPanel, 0, 0, content);
        g.translate(corner.x, corner.y);
        this.boardPanel.paint(g);
    }
}
