package td.ui.hud;

import td.level.LevelDefinition;
import td.result.LevelResult;
import td.ui.control.HudControls;
import td.ui.paint.Hud;
import td.ui.sheet.TooltipDelays;
import td.ui.sheet.TooltipLayer;
import td.util.ThreadConfined;
import td.world.LoadedLevel;

import javax.swing.JFrame;
import javax.swing.JPanel;

import java.awt.CardLayout;
import java.awt.Color;
import java.awt.Container;
import java.awt.Dimension;
import java.awt.GraphicsEnvironment;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.Point;
import java.awt.Rectangle;
import java.awt.event.WindowAdapter;
import java.awt.event.WindowEvent;
import java.util.List;
import java.util.Optional;
import java.util.OptionalInt;
import java.util.function.Consumer;

/**
 * The game window's content, built once and laid out on two cards: the level select, and the game with its board,
 * header, console and toolbar, the column left of the board, and the tooltip layer over them. The window wires the parts it hands out.
 */
@ThreadConfined(value = ThreadConfined.Owner.EVENT_DISPATCH_THREAD)
public final class GameScreen {

    private static final String CARD_MENU = "menu";
    private static final String CARD_GAME = "game";
    /** The board's room across in a game window opened at its size. */
    private static final int BOARD_WIDTH = 850;
    /** Room for the header's figures over the board, with a few of the rounds. */
    private static final int LEAST_BOARD_WIDTH = 420;
    private static final int GAME_WIDTH = SideBar.WIDTH + BOARD_WIDTH + PanelGameConsole.WIDTH;
    /** The height a game window opens at, and the least it can be: the column's panels never shrink to fit. */
    private static final int GAME_HEIGHT = 800;
    private static final int LEAST_GAME_HEIGHT = 740;

    private final PanelHeader header = new PanelHeader();
    private final SettingsPanel settings = new SettingsPanel();
    private final PanelGameConsole console = new PanelGameConsole();
    private final ResultsOverlay results = new ResultsOverlay();
    private final JFrame window;
    private final Container content;
    private final CardLayout cards = new CardLayout();
    /** Where the board stands, and the results over it. */
    private final JPanel boardRoom;
    private final JPanel boardPanel;
    private final PanelToolbar toolbar = new PanelToolbar();
    private final PanelLevelSelect levelSelect;
    private final SideColumn column;
    private final TooltipLayer tooltips;
    private final BoardPanelPointer pointer;
    private Runnable windowLeft = () -> {
    };
    private Runnable windowEntered = () -> {
    };

    /**
     * Builds the panels on {@code window}'s content pane, the menu card showing.
     *
     * @param startLevel   starts a level picked on the menu
     * @param boardClicked a click on the board, at its board pixel
     * @param pointerMoved the pointer moved over the board, to its board pixel
     */
    public GameScreen(JFrame window, GameBoard board, List<LevelDefinition> levels, Consumer<LevelDefinition> startLevel,
            Consumer<Point> boardClicked, Consumer<Point> pointerMoved) {
        this.window = window;
        this.content = window.getContentPane();

        GridBagConstraints gridBagConstraints;

        this.boardPanel = new JPanel();
        JPanel gamePanel = new JPanel();
        this.levelSelect = new PanelLevelSelect(levels, startLevel);
        this.column = new SideColumn(window);

        this.content.setLayout(this.cards);
        gamePanel.setLayout(new GridBagLayout());
        gamePanel.setBackground(Hud.BACKGROUND);

        this.boardPanel.setLayout(new GridBagLayout());

        this.boardPanel.setBackground(Hud.BACKGROUND);
        this.boardPanel.setForeground(Hud.FOREGROUND);
        this.pointer = new BoardPanelPointer(this.boardPanel, board, boardClicked, pointerMoved);

        gridBagConstraints = new GridBagConstraints();
        gridBagConstraints.gridx = 1;
        gridBagConstraints.gridy = 0;
        gridBagConstraints.gridwidth = 2;
        gridBagConstraints.fill = GridBagConstraints.HORIZONTAL;
        gamePanel.add(this.header, gridBagConstraints);

        gridBagConstraints = new GridBagConstraints();
        gridBagConstraints.gridx = 1;
        gridBagConstraints.gridy = 1;
        gridBagConstraints.fill = GridBagConstraints.BOTH;
        gridBagConstraints.weightx = 0.1;
        gridBagConstraints.weighty = 0.1;
        this.boardRoom = new JPanel(new BoardFitLayout(this.boardPanel));
        this.boardRoom.setBackground(Hud.BACKGROUND);
        // Over the room, not the board: the card is wider than the narrowest levels.
        this.boardRoom.add(this.results);
        this.boardRoom.add(this.boardPanel);
        gamePanel.add(this.boardRoom, gridBagConstraints);

        gridBagConstraints = new GridBagConstraints();
        gridBagConstraints.gridx = 2;
        gridBagConstraints.gridy = 1;
        gridBagConstraints.gridheight = 2;
        gridBagConstraints.fill = GridBagConstraints.VERTICAL;
        gridBagConstraints.anchor = GridBagConstraints.PAGE_END;
        gridBagConstraints.weighty = 1.0;
        gamePanel.add(this.console, gridBagConstraints);

        gridBagConstraints = new GridBagConstraints();
        gridBagConstraints.gridx = 1;
        gridBagConstraints.gridy = 2;
        gridBagConstraints.fill = GridBagConstraints.HORIZONTAL;
        gridBagConstraints.anchor = GridBagConstraints.PAGE_END;
        gamePanel.add(this.toolbar, gridBagConstraints);

        // Added last, so the jtd-run Driver's component indices for everything else are the same with and without it.
        gridBagConstraints = new GridBagConstraints();
        gridBagConstraints.gridx = 0;
        gridBagConstraints.gridy = 0;
        gridBagConstraints.gridheight = 3;
        gridBagConstraints.fill = GridBagConstraints.VERTICAL;
        gamePanel.add(this.column, gridBagConstraints);

        this.content.add(this.levelSelect, CARD_MENU);
        this.content.add(gamePanel, CARD_GAME);
        this.cards.show(this.content, CARD_MENU);

        this.tooltips = new TooltipLayer(window.getLayeredPane(), TooltipDelays.standard());
        this.console.setTooltips(this.tooltips);
        this.header.setTooltips(this.tooltips);
        this.settings.setTooltips(this.tooltips);
        this.toolbar.spells().setTooltips(this.tooltips);
        this.levelSelect.setTooltips(this.tooltips, this.settings::isOpen);
        this.levelSelect.onSettings(() -> this.settings.toggle(this.levelSelect.settingsSpot()));
        this.column.setTooltips(this.tooltips);
        this.bar().setTooltips(this.tooltips, this.settings::isOpen);
        this.bar().onMenu(this::toggleMenu);
        // Alt released in another window never arrives here.
        window.addWindowListener(new WindowAdapter() {
            @Override
            public void windowDeactivated(WindowEvent evt) {
                GameScreen.this.column.dev().revealChips(false);
                GameScreen.this.windowLeft.run();
            }

            @Override
            public void windowActivated(WindowEvent evt) {
                GameScreen.this.windowEntered.run();
            }
        });
    }

    /** What the pointer does on the board. */
    public BoardPanelPointer pointer() {
        return this.pointer;
    }

    /** What the window losing the focus does, besides hiding the dev panel's chips. */
    public void onWindowLeft(Runnable left) {
        this.windowLeft = left;
    }

    /** What the window getting the focus does, the first time and each time it comes back. */
    public void onWindowEntered(Runnable entered) {
        this.windowEntered = entered;
    }

    /** Puts the board on the board panel, all of it. */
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

    /** What the player sets of what is seen and heard. */
    public SettingsPanel settings() {
        return this.settings;
    }

    public PanelGameConsole console() {
        return this.console;
    }

    /** The results of the level once it is over. */
    public ResultsOverlay results() {
        return this.results;
    }

    /** The row under the board: the spell bar and the tower tiles. */
    public PanelToolbar toolbar() {
        return this.toolbar;
    }

    public PanelLevelSelect levelSelect() {
        return this.levelSelect;
    }

    /** The bar of icons at the left edge of a game. */
    public SideBar bar() {
        return this.column.bar();
    }

    /** Opens the menu of the level in play, or closes it: what its button and its key do. */
    public void toggleMenu() {
        this.settings.toggle(this.bar().menuSpot());
    }

    /** What stands left of the board: the bar of icons, and the developer's panels. */
    public SideColumn column() {
        return this.column;
    }

    /** The one layer every tooltip of the window opens on. */
    public TooltipLayer tooltips() {
        return this.tooltips;
    }

    /**
     * Brings the results sheet.
     *
     * @param name         what the level is called
     * @param level        the level as it runs now
     * @param lastWaveSent the wave its first button puts back; empty when none can be
     */
    public void showResults(LevelResult result, String name, LoadedLevel level, OptionalInt lastWaveSent) {
        this.results.show(ResultsSheetText.of(result, name, level, lastWaveSent));
    }

    public void showGameCard() {
        this.cards.show(this.content, CARD_GAME);
    }

    /** Whether the level is over, so that nothing more is bought or sold in it. */
    public void setLevelEnded(boolean ended) {
        this.console.setLevelEnded(ended);
        this.bar().setLevelEnded(ended);
    }

    public void showMenuCard() {
        this.settings.showLevel(Optional.empty());
        this.settings.setVoice(Hud.FOREGROUND);
        this.cards.show(this.content, CARD_MENU);
    }

    /**
     * Opens the window in the middle of the screen at a game's size, or as large as the screen has room for; a panel of the
     * developer's comes beside that.
     */
    public void sizeForGame() {
        this.window.setMinimumSize(null);
        this.sizeWindow();
        this.column.forgetPlace(new Dimension(SideBar.WIDTH + LEAST_BOARD_WIDTH + PanelGameConsole.WIDTH, LEAST_GAME_HEIGHT));
        this.column.fit();
    }

    /** Opens the window for the menu, as large as for a game so that starting one doesn't resize it, with no least size. */
    public void sizeForMenu() {
        this.window.setMinimumSize(null);
        this.sizeWindow();
        this.column.forgetPlace(new Dimension());
    }

    private void sizeWindow() {
        Rectangle room = GraphicsEnvironment.getLocalGraphicsEnvironment().getMaximumWindowBounds();
        this.window.setSize(Math.min(GAME_WIDTH, room.width), Math.max(LEAST_GAME_HEIGHT, Math.min(GAME_HEIGHT, room.height)));
        this.window.setLocationRelativeTo(null);
    }

    /**
     * The board's part of its room, not the board: repainting the board alone paints over the results without
     * repainting them.
     */
    public void repaintBoard() {
        Rectangle changing = this.boardPanel.getBounds();
        this.results.nextFadeStep().ifPresent(changing::add);
        this.boardRoom.repaint(changing);
    }

    /** Shows whose game it is: its name in the settings, its voice on the panel titles, the lit controls and the XP bar. */
    public void showLevel(LevelDefinition level) {
        this.settings.showLevel(Optional.of(level.name()));
        Color voice = Hud.voiceOf(level.cardColor());
        this.header.setVoice(voice);
        this.settings.setVoice(voice);
        this.console.setVoice(voice);
        HudControls.setPanelTitleColor(this.toolbar, voice);
        this.column.setVoice(voice);
    }
}
