package td.ui.hud;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import td.level.LevelDefinition;
import td.level.LevelOutcome;
import td.ui.control.HudControls;
import td.ui.paint.Hud;
import td.ui.sheet.TooltipDelays;
import td.ui.sheet.TooltipLayer;
import td.util.ThreadConfined;

import javax.swing.JFrame;
import javax.swing.JPanel;
import javax.swing.UIManager;

import java.awt.CardLayout;
import java.awt.Color;
import java.awt.Container;
import java.awt.Dimension;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.Point;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.awt.event.MouseMotionAdapter;
import java.awt.event.WindowAdapter;
import java.awt.event.WindowEvent;
import java.util.List;
import java.util.OptionalInt;
import java.util.function.Consumer;

/**
 * The game window's content, built once and laid out on two cards: the level select, and the game with its board,
 * header, console, shop and dev panel, and the tooltip layer over them. The window wires the parts it hands out.
 */
@ThreadConfined(value = ThreadConfined.Owner.EVENT_DISPATCH_THREAD)
public final class GameScreen {

    private static final Logger LOG = LoggerFactory.getLogger(GameScreen.class);
    private static final String CARD_MENU = "menu";
    private static final String CARD_GAME = "game";
    private static final int MENU_WIDTH = 1100;
    private static final int MENU_HEIGHT = 700;
    /** The board's room across in a game window opened at its size. */
    private static final int BOARD_WIDTH = 850;
    private static final int GAME_WIDTH = BOARD_WIDTH + PanelGameConsole.WIDTH;
    /** The height a game window opens at, and the least it can be: the column's panels never shrink to fit. */
    private static final int GAME_HEIGHT = 740;

    private final PanelHeader header = new PanelHeader();
    private final PanelGameConsole console = new PanelGameConsole();
    private final BoardOverlays overlays = new BoardOverlays();
    private final JFrame window;
    private final Container content;
    private final CardLayout cards = new CardLayout();
    private final JPanel boardPanel;
    private final PanelTowerSelector shop;
    private final PanelDev dev;
    private final PanelLevelSelect levelSelect;
    private final DevPanelPlacement devPlacement;
    private final TooltipLayer tooltips;

    /**
     * Sets the look-and-feel, then builds the panels on {@code window}'s content pane, the menu card showing.
     *
     * @param startLevel   starts a level picked on the menu
     * @param boardClicked a click on the board, at its board pixel
     * @param pointerMoved the pointer moved over the board, to its board pixel
     */
    public GameScreen(JFrame window, GameBoard board, List<LevelDefinition> levels, Consumer<LevelDefinition> startLevel,
            Consumer<Point> boardClicked, Consumer<Point> pointerMoved) {
        try {
            UIManager.setLookAndFeel(UIManager.getSystemLookAndFeelClassName());
        } catch (Exception e) {
            LOG.warn("Could not set native look-and-feel, falling back to default", e);
        }
        this.window = window;
        this.content = window.getContentPane();

        GridBagConstraints gridBagConstraints;

        this.boardPanel = new JPanel();
        JPanel gamePanel = new JPanel();
        this.shop = new PanelTowerSelector();
        this.dev = new PanelDev();
        this.dev.setVisible(false);
        this.devPlacement = new DevPanelPlacement(window, gamePanel, this.dev);
        this.levelSelect = new PanelLevelSelect(levels, startLevel);

        this.content.setLayout(this.cards);
        gamePanel.setLayout(new GridBagLayout());
        gamePanel.setBackground(Hud.BACKGROUND);

        this.boardPanel.setLayout(new GridBagLayout());

        this.boardPanel.setBackground(Hud.BACKGROUND);
        this.boardPanel.setForeground(Hud.FOREGROUND);
        this.boardPanel.addMouseListener(new MouseAdapter() {
            public void mouseClicked(MouseEvent evt) {
                boardClicked.accept(board.boardPixelAt(evt));
            }

            public void mouseExited(MouseEvent evt) {
                GameScreen.this.dev.clearPointerCell();
            }
        });
        this.boardPanel.addMouseMotionListener(new MouseMotionAdapter() {
            public void mouseMoved(MouseEvent evt) {
                pointerMoved.accept(board.boardPixelAt(evt));
            }
        });

        gridBagConstraints = new GridBagConstraints();
        gridBagConstraints.gridx = 0;
        gridBagConstraints.gridy = 0;
        gridBagConstraints.fill = GridBagConstraints.BOTH;
        gridBagConstraints.weightx = 0.1;
        gridBagConstraints.weighty = 0.1;
        this.overlays.addTo(this.boardPanel, gridBagConstraints);

        gridBagConstraints = new GridBagConstraints();
        gridBagConstraints.gridx = 0;
        gridBagConstraints.gridy = 0;
        gridBagConstraints.gridwidth = 2;
        gridBagConstraints.fill = GridBagConstraints.HORIZONTAL;
        gamePanel.add(this.header, gridBagConstraints);

        gridBagConstraints = new GridBagConstraints();
        gridBagConstraints.gridx = 0;
        gridBagConstraints.gridy = 1;
        gridBagConstraints.fill = GridBagConstraints.BOTH;
        gridBagConstraints.weightx = 0.1;
        gridBagConstraints.weighty = 0.1;
        JPanel boardRoom = new JPanel(new BoardFitLayout(this.boardPanel));
        boardRoom.setBackground(Hud.BACKGROUND);
        boardRoom.add(this.boardPanel);
        gamePanel.add(boardRoom, gridBagConstraints);

        gridBagConstraints = new GridBagConstraints();
        gridBagConstraints.gridx = 1;
        gridBagConstraints.gridy = 1;
        gridBagConstraints.gridheight = 3;
        gridBagConstraints.fill = GridBagConstraints.VERTICAL;
        gridBagConstraints.anchor = GridBagConstraints.PAGE_END;
        gridBagConstraints.weighty = 1.0;
        gamePanel.add(this.console, gridBagConstraints);

        gridBagConstraints = new GridBagConstraints();
        gridBagConstraints.gridx = 0;
        gridBagConstraints.gridy = 3;
        gridBagConstraints.fill = GridBagConstraints.HORIZONTAL;
        gridBagConstraints.anchor = GridBagConstraints.PAGE_END;
        gamePanel.add(this.shop, gridBagConstraints);

        // Between the board and the tower buttons, but added last, so the run-jtd Driver's
        // component indices for everything else stay as they were.
        gridBagConstraints = new GridBagConstraints();
        gridBagConstraints.gridx = 0;
        gridBagConstraints.gridy = 2;
        gridBagConstraints.fill = GridBagConstraints.HORIZONTAL;
        gamePanel.add(this.dev, gridBagConstraints);

        this.content.add(this.levelSelect, CARD_MENU);
        this.content.add(gamePanel, CARD_GAME);
        this.cards.show(this.content, CARD_MENU);

        this.tooltips = new TooltipLayer(window.getLayeredPane(), TooltipDelays.standard());
        this.console.setTooltips(this.tooltips);
        this.header.setTooltips(this.tooltips);
        this.dev.setTooltips(this.tooltips);
        // Alt released in another window never arrives here.
        window.addWindowListener(new WindowAdapter() {
            @Override
            public void windowDeactivated(WindowEvent evt) {
                GameScreen.this.dev.revealChips(false);
            }
        });
    }

    /**
     * Puts the board on the board panel. Same cell as the win/lose overlays so they stack; in a cell of its own the
     * board gets pushed out of view when an overlay appears.
     */
    public void placeBoard(GameBoard board) {
        GridBagConstraints boardConstraints = new GridBagConstraints();
        boardConstraints.gridx = 0;
        boardConstraints.gridy = 0;
        boardConstraints.fill = GridBagConstraints.BOTH;
        boardConstraints.weightx = 0.1;
        boardConstraints.weighty = 0.1;
        this.boardPanel.add(board, boardConstraints);
    }

    public PanelHeader header() {
        return this.header;
    }

    public PanelGameConsole console() {
        return this.console;
    }

    public BoardOverlays overlays() {
        return this.overlays;
    }

    public PanelTowerSelector shop() {
        return this.shop;
    }

    public PanelDev dev() {
        return this.dev;
    }

    public PanelLevelSelect levelSelect() {
        return this.levelSelect;
    }

    public DevPanelPlacement devPlacement() {
        return this.devPlacement;
    }

    /** The one layer every tooltip of the window opens on. */
    public TooltipLayer tooltips() {
        return this.tooltips;
    }

    /** Shows a level's end, once, on the transition: the console's ended state and the won or lost overlay. */
    public void showLevelEnded(LevelOutcome outcome, OptionalInt lastWaveSent) {
        switch (outcome) {
            case PLAYING -> {
            }
            case WON -> {
                this.console.setLevelEnded(true);
                this.overlays.showWon(lastWaveSent);
            }
            case LOST -> {
                this.console.setLevelEnded(true);
                this.overlays.showLost(lastWaveSent);
            }
        }
    }

    public void showGameCard() {
        this.cards.show(this.content, CARD_GAME);
    }

    public void showMenuCard() {
        this.cards.show(this.content, CARD_MENU);
    }

    /** Opens the window at a game's size, which is also the least height it can have. */
    public void sizeForGame() {
        this.window.setMinimumSize(new Dimension(0, GAME_HEIGHT));
        this.window.setSize(GAME_WIDTH, GAME_HEIGHT);
    }

    /** Opens the window at the menu's size, with no least size. */
    public void sizeForMenu() {
        this.window.setMinimumSize(null);
        this.window.setSize(MENU_WIDTH, MENU_HEIGHT);
    }

    /** The container, not the board: repainting the board alone paints over the stacked overlay without repainting it. */
    public void repaintBoard() {
        this.boardPanel.repaint();
    }

    /** Hands the level's voice to the panel titles, the selected speed button and the XP bar. */
    public void showVoiceOf(LevelDefinition level) {
        Color voice = Hud.voiceOf(level.cardColor());
        this.header.setVoice(voice);
        this.console.setVoice(voice);
        HudControls.setPanelTitleColor(this.shop, voice);
        HudControls.setPanelTitleColor(this.dev, voice);
    }
}
