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
import javax.swing.JLayeredPane;
import javax.swing.JPanel;

import java.awt.CardLayout;
import java.awt.Color;
import java.awt.Container;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.Point;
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

    private final PanelHeader header = new PanelHeader();
    private final SettingsPanel settings = new SettingsPanel();
    private final PanelGameConsole console = new PanelGameConsole();
    private final WindowSize size;
    private final Container content;
    private final CardLayout cards = new CardLayout();
    private final JPanel game = new JPanel();
    private final BoardRoom boardRoom;
    private final PanelToolbar toolbar = new PanelToolbar();
    private final PanelLevelSelect levelSelect;
    private final SideColumn column;
    private final TooltipLayer tooltips;
    private final LevelEntrance entrance = new LevelEntrance();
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
        this.content = window.getContentPane();

        GridBagConstraints gridBagConstraints;

        this.boardRoom = new BoardRoom(board, boardClicked, pointerMoved);
        this.levelSelect = new PanelLevelSelect(levels, startLevel);
        this.column = new SideColumn(window);
        this.size = new WindowSize(window, this.column);

        this.content.setLayout(this.cards);
        this.game.setLayout(new GridBagLayout());
        this.game.setBackground(Hud.BACKGROUND);

        gridBagConstraints = new GridBagConstraints();
        gridBagConstraints.gridx = 1;
        gridBagConstraints.gridy = 0;
        gridBagConstraints.gridwidth = 2;
        gridBagConstraints.fill = GridBagConstraints.HORIZONTAL;
        this.game.add(this.header, gridBagConstraints);

        gridBagConstraints = new GridBagConstraints();
        gridBagConstraints.gridx = 1;
        gridBagConstraints.gridy = 1;
        gridBagConstraints.fill = GridBagConstraints.BOTH;
        gridBagConstraints.weightx = 0.1;
        gridBagConstraints.weighty = 0.1;
        this.game.add(this.boardRoom, gridBagConstraints);

        gridBagConstraints = new GridBagConstraints();
        gridBagConstraints.gridx = 2;
        gridBagConstraints.gridy = 1;
        gridBagConstraints.gridheight = 2;
        gridBagConstraints.fill = GridBagConstraints.VERTICAL;
        gridBagConstraints.anchor = GridBagConstraints.PAGE_END;
        gridBagConstraints.weighty = 1.0;
        this.game.add(this.console, gridBagConstraints);

        gridBagConstraints = new GridBagConstraints();
        gridBagConstraints.gridx = 1;
        gridBagConstraints.gridy = 2;
        gridBagConstraints.fill = GridBagConstraints.HORIZONTAL;
        gridBagConstraints.anchor = GridBagConstraints.PAGE_END;
        this.game.add(this.toolbar, gridBagConstraints);

        // Added last, so the jtd-run Driver's component indices for everything else are the same with and without it.
        gridBagConstraints = new GridBagConstraints();
        gridBagConstraints.gridx = 0;
        gridBagConstraints.gridy = 0;
        gridBagConstraints.gridheight = 3;
        gridBagConstraints.fill = GridBagConstraints.VERTICAL;
        this.game.add(this.column, gridBagConstraints);

        this.content.add(this.levelSelect, CARD_MENU);
        this.content.add(this.game, CARD_GAME);
        this.cards.show(this.content, CARD_MENU);

        this.tooltips = new TooltipLayer(window.getLayeredPane(), TooltipDelays.standard());
        this.console.setTooltips(this.tooltips);
        this.header.setTooltips(this.tooltips);
        this.header.setRoundPopup(window.getLayeredPane(), this.console.getWaveInfo());
        this.settings.setTooltips(this.tooltips);
        this.toolbar.spells().setTooltips(this.tooltips);
        this.levelSelect.setTooltips(this.tooltips, this.settings::isOpen);
        this.levelSelect.onSettings(() -> this.settings.toggle(this.levelSelect.settingsSpot()));
        this.column.setTooltips(this.tooltips);
        this.bar().setTooltips(this.tooltips, this.settings::isOpen);
        this.bar().onMenu(this::toggleMenu);
        window.getLayeredPane().add(this.entrance, JLayeredPane.PALETTE_LAYER);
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
        return this.boardRoom.pointer();
    }

    /** What the window losing the focus does, besides hiding the dev panel's chips. */
    public void onWindowLeft(Runnable left) {
        this.windowLeft = left;
    }

    /** What the window getting the focus does, the first time and each time it comes back. */
    public void onWindowEntered(Runnable entered) {
        this.windowEntered = entered;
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
        return this.boardRoom.results();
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
        this.results().show(ResultsSheetText.of(result, name, level, lastWaveSent));
    }

    /**
     * Has the menu give way to {@code level} by and by, over whatever the window shows meanwhile. Where the menu is not
     * in sight, nothing covers the level.
     */
    public void leaveMenuFor(LevelDefinition level) {
        this.entrance.end();
        this.levelSelect.leaveFor(level).ifPresent(this.entrance::begin);
    }

    public void showGameCard() {
        this.cards.show(this.content, CARD_GAME);
    }

    /** Whether the level is over, so that nothing more is bought or sold in it. */
    public void setLevelEnded(boolean ended) {
        this.console.setLevelEnded(ended);
        this.bar().setLevelEnded(ended);
    }

    /** On the render pulse: what shows a round's enemies moves them. */
    public void moveRounds(int gameTime) {
        this.console.getWaveInfo().doTick(gameTime);
        this.header.moveRound(gameTime);
    }

    public void showMenuCard() {
        this.entrance.end();
        this.settings.showLevel(Optional.empty());
        this.settings.setVoice(Hud.FOREGROUND);
        this.cards.show(this.content, CARD_MENU);
    }

    /** Gives the window room for a game: it stays as and where the player has it, and only a smaller one is opened anew. */
    public void sizeForGame() {
        if (!this.size.holdsGame()) {
            this.entrance.end();
            this.size.open();
        }
        this.entrance.standAside(this.size.fitGame());
    }

    public void sizeForMenu() {
        this.size.openForMenu();
    }

    public void repaintBoard() {
        if (this.entrance.isVisible()) {
            this.entrance.layLevel(this.game, this.boardRoom);
        } else {
            this.boardRoom.repaintWhatChanges();
        }
    }

    /** Shows whose game it is: its name in the settings, its acts on what tells of its rounds, its voice on the panel titles, the lit controls and the XP bar. */
    public void showLevel(LevelDefinition level) {
        this.settings.showLevel(Optional.of(level.name()));
        RoundActs acts = RoundActs.of(level);
        this.header.setActs(acts);
        this.console.setActs(acts);
        this.column.setActs(acts);
        Color voice = Hud.voiceOf(level.cardColor());
        this.header.setVoice(voice);
        this.settings.setVoice(voice);
        this.console.setVoice(voice);
        HudControls.setPanelTitleColor(this.toolbar, voice);
        this.column.setVoice(voice);
    }
}
