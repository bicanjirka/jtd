package td;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import td.board.BoardGeometry;
import td.dev.DevControls;
import td.economy.EconomyListener;
import td.economy.EconomyState;
import td.level.BuiltInLevelCatalog;
import td.level.LevelCatalog;
import td.level.LevelDefinition;
import td.level.LevelOutcome;
import td.save.GameSave;
import td.term.TermText;
import td.tower.Tower;
import td.tower.TowerFactory;
import td.ui.BoardFitLayout;
import td.ui.BoardOverlays;
import td.ui.BoardRenderer;
import td.ui.ConfirmPopup;
import td.ui.GameBoard;
import td.ui.GameKey;
import td.ui.Hud;
import td.ui.Java2DFrameRenderer;
import td.ui.PanelDev;
import td.ui.PanelGameConsole;
import td.ui.PanelHeader;
import td.ui.PanelLevelSelect;
import td.ui.PanelTowerInfo;
import td.ui.PanelTowerSelector;
import td.ui.TooltipDelays;
import td.ui.TooltipLayer;
import td.ui.render.AsciiBoardRenderer;
import td.ui.render.InfoSheet;
import td.ui.render.Palette;
import td.ui.render.RenderFrame;
import td.ui.render.SheetLine;
import td.util.ThreadConfined;
import td.util.Threads;
import td.util.TickSpeed;
import td.world.GameHost;
import td.world.GameWorld;

import javax.swing.JFrame;
import javax.swing.JPanel;
import javax.swing.KeyStroke;
import javax.swing.SwingUtilities;
import javax.swing.UIManager;

import java.awt.CardLayout;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.Graphics2D;
import java.awt.GraphicsConfiguration;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.Insets;
import java.awt.KeyboardFocusManager;
import java.awt.Point;
import java.awt.Rectangle;
import java.awt.Toolkit;
import java.awt.event.InputEvent;
import java.awt.event.KeyAdapter;
import java.awt.event.KeyEvent;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.awt.event.MouseMotionAdapter;
import java.awt.event.WindowAdapter;
import java.awt.event.WindowEvent;
import java.io.IOException;
import java.io.InputStream;
import java.io.Serial;
import java.util.List;
import java.util.Optional;
import java.util.OptionalInt;
import java.util.Properties;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.function.Consumer;
import java.util.function.Supplier;

// Inspired by HexTD

/**
 * The application window and the only class on both sides of the headless/Swing boundary: it owns
 * the {@link GameLoop}, turns input into engine calls, and is the engine's {@link GameHost}.
 * <p>
 * A {@link CardLayout} switches between the level-select menu and the game.
 * {@link #startSelectedLevel} is re-enterable on the same engine and loop.
 * <p>
 * {@link #doTick} and {@link #economyChanged} run on the {@code game-loop} thread, so their Swing
 * work goes through {@code invokeLater}. New gameplay rules belong in the engine, not here.
 */
@ThreadConfined(value = ThreadConfined.Owner.EVENT_DISPATCH_THREAD)
public class TowerDefense extends JFrame implements EconomyListener, GameHost {

    private static final Logger LOG = LoggerFactory.getLogger(TowerDefense.class);

    static final String VERSION = loadVersion();
    @Serial
    private static final long serialVersionUID = 1L;
    private static final String NAME = "Tower Defense";
    private static final String CARD_MENU = "menu";
    private static final String CARD_GAME = "game";
    private static final int MENU_WIDTH = 1100;
    private static final int MENU_HEIGHT = 700;
    /** The board's room across in a game window opened at its size. */
    private static final int BOARD_WIDTH = 850;
    private static final int GAME_WIDTH = BOARD_WIDTH + PanelGameConsole.WIDTH;
    /** The height a game window opens at, and the least it can be: the column's panels never shrink to fit. */
    private static final int GAME_HEIGHT = 740;
    private static final KeyStroke DEV_PANEL_KEY = KeyStroke.getKeyStroke(KeyEvent.VK_D,
            InputEvent.CTRL_DOWN_MASK | InputEvent.SHIFT_DOWN_MASK);

    private final LevelCatalog levelCatalog = new BuiltInLevelCatalog();

    private final GameEngine engine;
    private final GameWorld gameWorld;
    private final DevControls devControls;
    private final DevSession devSession;
    private final GameBoard gameBoard;
    private final BoardRenderer boardRenderer;
    private final Java2DFrameRenderer frameRenderer = new Java2DFrameRenderer();
    private final AsciiBoardRenderer asciiBoardRenderer = new AsciiBoardRenderer();
    private final PanelHeader header = new PanelHeader();
    private final PanelGameConsole gameConsole = new PanelGameConsole();
    private final BoardOverlays boardOverlays = new BoardOverlays();
    private final String statusMessage = welcomeText();

    private final GameLoop gameLoop = new GameLoop(this::doGameTick, this::buildAndPublishFrame);
    /**
     * Runs {@link GameLoop#stop()}, which must not block the EDT. Single-threaded so two level
     * changes cannot interleave their teardowns.
     */
    private final ExecutorService lifecycleExecutor = Executors.newSingleThreadExecutor(r -> {
        Thread t = new Thread(r, "game-lifecycle");
        t.setDaemon(true);
        return t;
    });
    /** Bumped on the EDT per level change, so a superseded install drops itself. */
    private final AtomicInteger levelGeneration = new AtomicInteger();
    // Reset on the EDT only while the loop is stopped, so there is one writer at a time.
    private volatile int gameTime;
    private volatile RenderFrame latestFrame;
    private boolean painting = false;
    // Set by a board click that asked for an enemy; cleared with every deselection.
    private boolean inspectingEnemy = false;
    private TickSpeed currentSpeed = TickSpeed.NORMAL;
    /** What pause resumes at: the last speed the game ran at, normal when a level starts. */
    private TickSpeed lastPlaySpeed = TickSpeed.NORMAL;
    // Input and the loop can fire before a level exists and after one is torn down.
    private volatile boolean levelLoaded = false;

    private TooltipLayer tooltips;
    private Optional<ConfirmPopup> openQuestion = Optional.empty();
    private CardLayout contentCardLayout;
    private JPanel gamePanel;
    private PanelLevelSelect panelLevelSelect;
    private PanelTowerSelector panelTowerSelector;
    private PanelDev panelDev;
    /** The window's size before the dev panel opened; {@code null} while it is closed. */
    private Dimension sizeWithoutDevPanel;
    private LevelDefinition currentLevel;
    private JPanel boardPanel;

    /**
     * Builds the component tree on the EDT. The frame is shown last, so it is never realized before
     * its components exist.
     */
    public TowerDefense() {
        Threads.assertEventDispatchThread("TowerDefense construction");
        this.setLayout(null);
        this.setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        this.setTitle(NAME + " v" + VERSION);
        this.setFocusable(true);
        this.engine = new GameEngine(this);
        this.gameWorld = this.engine.getGameWorld();
        this.devControls = new DevControls(this.gameWorld);
        this.boardRenderer = new BoardRenderer(this.gameWorld, this.engine::cellHighlight);
        this.gameWorld.economy().addEconomyListener(this);
        this.gameWorld.playtestHooks().add(this.devControls::doTick);
        this.gameBoard = new GameBoard(this, this.gameWorld);
        initComponents();
        this.devSession = new DevSession(this.engine, this.devControls, this.panelDev, this::unSelectTower,
                this.gameConsole::selectTower, this::restoreGame);
        this.tooltips = new TooltipLayer(this.getLayeredPane(), TooltipDelays.standard());
        this.gameConsole.setTooltips(this.tooltips);
        this.header.setTooltips(this.tooltips);
        this.panelDev.setTooltips(this.tooltips);
        this.gameConsole.setGameWorld(this.gameWorld);
        this.header.onPause(this::pausePressed);
        this.header.onPlay(() -> this.playAt(TickSpeed.NORMAL));
        this.header.onFast(() -> this.playAt(TickSpeed.FAST));
        this.header.onSuperFast(() -> this.playAt(TickSpeed.SUPER_FAST));
        this.header.onMenu(this::requestReturnToMenu);
        this.boardOverlays.onBackToMenu(this::requestReturnToMenu);
        this.header.onRestart(this::requestRestartWave);
        this.boardOverlays.onPlayAgain(this::requestRestartWave);
        this.panelTowerSelector.doInit(this.gameWorld, this);
        this.panelTowerSelector.setTooltips(this.tooltips);
        this.panelDev.setGameWorld(this.gameWorld, this.devControls);
        this.panelDev.onSkipWave(this.devSession::skipWave);
        this.panelDev.onJumpToWave(this.devSession::jumpToWave);
        this.panelDev.onRestart(this::restartLevel);
        this.panelDev.onStep(this::stepOneTick);
        this.panelDev.onNudgeSpeed(delta -> this.setSpeed(this.currentSpeed.nudged(delta)));
        this.panelDev.onResetTower(this.devSession::rebuildSelectedTower);
        this.panelDev.onSaveGame(() -> this.devSession.save(this.currentLevel.name()));
        this.panelDev.onLoadGame(() -> this.devSession.load(this.currentLevel.name()));
        this.panelDev.onCellGrid(this.boardRenderer::setCellGridShown);
        this.panelDev.onInfoText(this::setInfoText);
        this.panelDev.onReleaseFocus(this::requestFocusInWindow);
        // A dispatcher, not a key binding: the frame itself usually holds the focus, and a
        // Window runs no bindings. It also sees keys while a dev panel field has the focus.
        KeyboardFocusManager.getCurrentKeyboardFocusManager().addKeyEventDispatcher(this::dispatchShortcut);
        // Alt released in another window never arrives here.
        this.addWindowListener(new WindowAdapter() {
            @Override
            public void windowDeactivated(WindowEvent evt) {
                TowerDefense.this.panelDev.revealChips(false);
            }
        });

        // Same cell as the win/lose overlays so they stack; in a cell of its own the board gets
        // pushed out of view when an overlay appears.
        GridBagConstraints boardConstraints = new GridBagConstraints();
        boardConstraints.gridx = 0;
        boardConstraints.gridy = 0;
        boardConstraints.fill = GridBagConstraints.BOTH;
        boardConstraints.weightx = 0.1;
        boardConstraints.weighty = 0.1;
        this.boardPanel.add(this.gameBoard, boardConstraints);

        this.setSize(MENU_WIDTH, MENU_HEIGHT);
        this.setLocationRelativeTo(null);
        this.setVisible(true);
    }

    /**
     * Reads the version Maven filters into {@code version.properties}, so it always matches the
     * pom.
     */
    private static String loadVersion() {
        try (InputStream in = TowerDefense.class.getResourceAsStream("/version.properties")) {
            Properties props = new Properties();
            props.load(in);
            return props.getProperty("version");
        } catch (IOException e) {
            LOG.error("Failed to load version.properties", e);
            return "unknown";
        }
    }

    /** The welcome text: only the keys no button shows on its chip. */
    static String welcomeText() {
        return """
                Welcome to Tower Defense

                Every button shows its key in its corner.

                esc - cancel placing
                ctrl+shift+d - dev panel""";
    }

    private void doGameTick() {
        if (this.engine.outcome().isOver()) {
            return;
        }
        int time = ++this.gameTime;
        this.doTick(time);
        // Alpha 0: a tick-boundary dump wants the tick's result, not an interpolation.
        if (LOG.isDebugEnabled()) {
            LOG.debug("Board state after tick {}:\n{}", time,
                    this.asciiBoardRenderer.render(this.boardRenderer.buildFrame(time, 0.0, 0.0)));
        }
    }

    /**
     * The render pulse, on the {@code game-loop} thread: builds an immutable {@link RenderFrame},
     * publishes it and asks the EDT to paint it, so the EDT never reads live simulation state.
     * <p>
     * Keeps running after the game ends, so the final board can still be inspected.
     */
    private void buildAndPublishFrame() {
        this.devControls.runPending();
        this.reportRoundChange(this.engine::applyRequests);
        int time = this.gameTime;
        this.latestFrame = this.boardRenderer.buildFrame(time,
                this.gameLoop.tickInterpolationAlpha(), this.gameLoop.animationSeconds(),
                this.engine.inspectSelectedEnemy());
        SwingUtilities.invokeLater(this::repaintPublishedFrame);
    }

    /**
     * Repaints from the last published frame and refreshes the side panel's live tower stats,
     * skipping the repaint while one is still in flight.
     */
    private void repaintPublishedFrame() {
        this.gameConsole.refreshSelected();
        this.updateInfo();
        this.header.pulse();
        RenderFrame published = this.latestFrame;
        if (published != null) {
            published.towerSheet().ifPresent(this.gameConsole.getTowerInfo()::showTowerSheet);
        }
        this.showEnemyInspection();
        // Cosmetic animation runs on the EDT render cadence, never in tick code.
        this.gameConsole.getWaveInfo().doTick(this.gameTime);
        if (this.panelDev.isVisible()) {
            this.panelDev.doTick(this.gameTime);
        }
        if (!this.painting) {
            // The container, not the board: repainting the board alone paints over the stacked
            // overlay without repainting it.
            this.boardPanel.repaint();
        }
    }

    /**
     * The level-select callback. Safe to run any number of times and from a dirty state, including
     * a fast double-click.
     */
    private void startSelectedLevel(LevelDefinition level) {
        this.stopLoopThen(() -> this.installLevel(level));
    }

    /**
     * Stops the loop off the EDT, then runs {@code installOnEdt} on the EDT. Because that is
     * asynchronous, {@link #levelGeneration} is bumped here so an install for a superseded request
     * drops itself.
     */
    private void stopLoopThen(Runnable installOnEdt) {
        Threads.assertEventDispatchThread("Level lifecycle change");
        int generation = this.levelGeneration.incrementAndGet();
        this.levelLoaded = false;
        this.lifecycleExecutor.execute(() -> {
            this.gameLoop.stop();
            SwingUtilities.invokeLater(() -> {
                if (this.levelGeneration.get() == generation) {
                    installOnEdt.run();
                }
            });
        });
    }

    private void installLevel(LevelDefinition level) {
        this.tooltips.closeAll();
        this.currentLevel = level;
        this.gameConsole.setLevelEnded(false);
        this.boardOverlays.reset();
        this.unSelectTower();
        this.panelTowerSelector.stopPlacing();
        this.latestFrame = null;
        this.header.reset();
        this.showVoiceOf(level);
        this.engine.loadLevel(level);
        this.contentCardLayout.show(getContentPane(), CARD_GAME);
        this.gameBoard.recalculateBoard(level.width(), level.height());
        this.sizeWithoutDevPanel = null;
        this.setMinimumSize(new Dimension(0, GAME_HEIGHT));
        this.setSize(GAME_WIDTH, GAME_HEIGHT);
        this.panelDev.refresh();
        this.fitDevPanel();
        this.setLocationRelativeTo(null);
        this.setWavePreview();
        this.gameTime = 0;
        this.levelLoaded = true;
        this.setSpeed(TickSpeed.NORMAL);
        this.gameLoop.start();
        this.requestFocusInWindow();
    }

    private void showVoiceOf(LevelDefinition level) {
        Color voice = Hud.voiceOf(level.cardColor());
        this.header.setVoice(voice);
        this.gameConsole.setVoice(voice);
        Hud.setPanelTitleColor(this.panelTowerSelector, voice);
        Hud.setPanelTitleColor(this.panelDev, voice);
    }

    /** The single route back to the menu. Confirms first while the level is still in progress. */
    private void requestReturnToMenu() {
        if (!this.levelLoaded) {
            return;
        }
        if (this.engine.outcome().isOver()) {
            this.returnToMenu();
        } else if (this.openQuestion.filter(ConfirmPopup::isOpen).isEmpty()) {
            this.askToAbandonLevel();
        }
    }

    /**
     * Undoes only what {@link #startSelectedLevel} set up; the engine is reset by the next level
     * load.
     */
    private void returnToMenu() {
        this.stopLoopThen(this::showMenu);
    }

    private void showMenu() {
        // The loop is stopped, and the board left behind ends every trace on it.
        this.gameWorld.enemyObservation().endAll("level-ended");
        this.tooltips.closeAll();
        this.setSpeed(TickSpeed.PAUSED);
        this.boardOverlays.reset();
        this.unSelectTower();
        this.gameConsole.getWaveInfo().clearWaves();
        this.header.reset();
        this.panelTowerSelector.stopPlacing();
        this.panelDev.setVisible(false);
        this.boardRenderer.setCellGridShown(false);
        this.sizeWithoutDevPanel = null;
        this.contentCardLayout.show(getContentPane(), CARD_MENU);
        this.setMinimumSize(null);
        this.setSize(MENU_WIDTH, MENU_HEIGHT);
        this.setLocationRelativeTo(null);
    }

    /** Pauses while the question is open, and restores the speed on Cancel. */
    private void askToAbandonLevel() {
        this.ask(new InfoSheet(List.of(
                new SheetLine.Title(SheetLine.Glyph.CROSS, Palette.UPGRADE_GATE_UNMET, "Back to menu", ""),
                new SheetLine.Prose(TermText.of("Abandon this level and return to the menu?")))),
                "Abandon", speed -> this.returnToMenu());
    }

    /**
     * Pauses while {@code question} is open over the board. Confirming runs {@code onConfirm} with the speed the game
     * had; Cancel plays on at it.
     */
    private void ask(InfoSheet question, String confirm, Consumer<TickSpeed> onConfirm) {
        TickSpeed previousSpeed = this.currentSpeed;
        this.setSpeed(TickSpeed.PAUSED);
        this.tooltips.closeAll();
        this.openQuestion = Optional.of(ConfirmPopup.open(this.getLayeredPane(), this.boardCentre(), question, confirm,
                ConfirmPopup.IRREVERSIBLE, () -> onConfirm.accept(previousSpeed), () -> this.setSpeed(previousSpeed)));
    }

    /** Asks whether to put the last wave sent back as it was sent, if one was sent and nothing else is asking. */
    private void requestRestartWave() {
        OptionalInt wave = this.lastWaveSent();
        if (this.levelLoaded && wave.isPresent() && this.openQuestion.filter(ConfirmPopup::isOpen).isEmpty()) {
            this.ask(new InfoSheet(List.of(
                    new SheetLine.Title(SheetLine.Glyph.CHEVRON, Palette.TERM_STATUS_WAVE,
                            "Restart wave " + wave.getAsInt(), ""),
                    new SheetLine.Prose(TermText.of("Put the game back as it was when wave " + wave.getAsInt()
                            + " was sent? What was bought since is refunded.")))),
                    "Restart", this::restartWave);
        }
    }

    /** Puts the last wave sent back, then plays on at {@code speed}, or at the last speed played if paused. */
    private void restartWave(TickSpeed speed) {
        this.rebuildThen(this.engine::restartWave, problem -> {
            this.setSpeed(speed.isPaused() ? this.lastPlaySpeed : speed);
            problem.ifPresent(this.panelDev::showMessage);
        });
    }

    /**
     * Tears the level down for {@code rebuild} to put a game back, with no tick running meanwhile, then shows the game
     * it put back and hands {@code report} what of it is missing.
     */
    private void rebuildThen(Supplier<Optional<String>> rebuild, Consumer<Optional<String>> report) {
        this.stopLoopThen(() -> {
            Optional<String> problem = rebuild.get();
            this.levelLoaded = true;
            this.tooltips.closeAll();
            if (!this.engine.outcome().isOver()) {
                this.boardOverlays.reset();
                this.gameConsole.setLevelEnded(false);
            }
            this.unSelectTower();
            this.panelTowerSelector.stopPlacing();
            this.gameLoop.start();
            this.setWavePreview();
            this.updateInfo();
            this.syncTransportButtons();
            report.accept(problem);
        });
    }

    private Rectangle boardCentre() {
        Rectangle board = SwingUtilities.convertRectangle(this.gameBoard.getParent(), this.gameBoard.getBounds(),
                this.getLayeredPane());
        return new Rectangle((int) board.getCenterX(), (int) board.getCenterY() - 60, 1, 1);
    }

    public void setInfoText(String s) {
        this.unSelectTower();
        this.gameConsole.getTowerInfo().setExternalText(s);
    }

    public void showInfoSheet(InfoSheet sheet) {
        this.unSelectTower();
        this.gameConsole.getTowerInfo().showSheet(sheet);
    }

    private void setWavePreview() {
        this.gameConsole.getWaveInfo().show(this.engine.waveProgress(), this.engine.isWaveReady(),
                this.engine.outcome());
    }

    private void restoreGame(GameSave save) {
        this.rebuildThen(() -> this.engine.restore(save),
                problem -> this.panelDev.showMessage(problem.orElse("Loaded: wave " + save.nextWave() + " is next")));
    }

    /** Opens or closes the dev panel. The cell grid shows only while the panel is open. */
    private void toggleDevPanel() {
        if (!this.levelLoaded) {
            return;
        }
        boolean show = !this.panelDev.isVisible();
        this.panelDev.refresh();
        this.panelDev.revealChips(false);
        this.panelDev.setVisible(show);
        this.boardRenderer.setCellGridShown(show && this.panelDev.isCellGridOn());
        if (!show) {
            this.requestFocusInWindow();
        }
        this.fitDevPanel();
    }

    /**
     * Grows the window to fit the open dev panel, wider too when the board is narrower than the
     * panel, and keeps it on screen; closing the panel restores the size it had.
     * <p>
     * At least the game card's preferred size: below it, {@link GridBagLayout} falls back to
     * minimum sizes and the board collapses.
     */
    private void fitDevPanel() {
        if (this.panelDev.isVisible()) {
            if (this.sizeWithoutDevPanel == null) {
                this.sizeWithoutDevPanel = this.getSize();
            }
            Dimension game = this.gamePanel.getPreferredSize();
            Insets frame = this.getInsets();
            this.setSize(Math.max(this.sizeWithoutDevPanel.width, game.width + frame.left + frame.right),
                    Math.max(this.sizeWithoutDevPanel.height + this.panelDev.getPreferredSize().height,
                            game.height + frame.top + frame.bottom));
        } else if (this.sizeWithoutDevPanel != null) {
            this.setSize(this.sizeWithoutDevPanel);
            this.sizeWithoutDevPanel = null;
        }
        this.keepOnScreen();
        this.validate();
    }

    private void keepOnScreen() {
        GraphicsConfiguration screen = this.getGraphicsConfiguration();
        Rectangle bounds = screen.getBounds();
        Insets taskbar = Toolkit.getDefaultToolkit().getScreenInsets(screen);
        int bottom = bounds.y + bounds.height - taskbar.bottom;
        int y = Math.max(bounds.y + taskbar.top, Math.min(this.getY(), bottom - this.getHeight()));
        this.setLocation(this.getX(), y);
    }

    /**
     * Ctrl+Shift+D anywhere in this window, and the dev panel's own shortcuts while it shows: what each means is
     * {@link KeyInterpreter#shortcut}'s.
     *
     * @return whether the key was used up
     */
    private boolean dispatchShortcut(KeyEvent evt) {
        KeyInterpreter.Shortcut key = KeyInterpreter.Shortcut.OTHER;
        if (evt.getKeyCode() == KeyEvent.VK_ALT) {
            key = KeyInterpreter.Shortcut.ALT;
        } else if (KeyStroke.getKeyStrokeForEvent(evt).equals(DEV_PANEL_KEY)) {
            key = KeyInterpreter.Shortcut.DEV_PANEL;
        }
        return this.run(KeyInterpreter.shortcut(key, phaseOf(evt), this.isFocused(), this.panelDev.isShowing()), evt);
    }

    private static KeyInterpreter.Phase phaseOf(KeyEvent evt) {
        return switch (evt.getID()) {
            case KeyEvent.KEY_PRESSED -> KeyInterpreter.Phase.PRESSED;
            case KeyEvent.KEY_RELEASED -> KeyInterpreter.Phase.RELEASED;
            default -> KeyInterpreter.Phase.TYPED;
        };
    }

    private void restartLevel() {
        if (this.currentLevel != null) {
            this.startSelectedLevel(this.currentLevel);
        }
    }

    /** Pauses if needed, then has the loop run exactly one tick. */
    private void stepOneTick() {
        if (!this.currentSpeed.isPaused()) {
            this.setSpeed(TickSpeed.PAUSED);
        }
        this.gameLoop.requestStep();
    }


    private void updateInfo() {
        this.header.setCheats(this.gameWorld.playtestRules().livesUnlimited(), this.gameWorld.economy().freeBuild());
        this.header.show(this.engine.waveProgress(), this.engine.isWaveReady(), this.engine.outcome(),
                this.gameWorld.economy().state());
    }

    /** Runs on the game-loop thread too. */
    public void economyChanged(EconomyState state) {
        SwingUtilities.invokeLater(this::updateInfo);
    }

    /** Any purchase refused for want of cash, a tower or an upgrade, by click or key, flashes the cash icon. */
    @Override
    public void paymentRefused() {
        SwingUtilities.invokeLater(this.header::cashRefused);
    }

    /** Callers pass an outcome only on the transition, so each overlay shows once. */
    private void showOutcome(LevelOutcome outcome) {
        this.syncTransportButtons();
        this.setWavePreview();
        switch (outcome) {
            case PLAYING -> {
            }
            case WON -> {
                this.gameConsole.setLevelEnded(true);
                this.boardOverlays.showWon(this.lastWaveSent());
            }
            case LOST -> {
                this.gameConsole.setLevelEnded(true);
                this.boardOverlays.showLost(this.lastWaveSent());
            }
        }
    }

    /** The wave a restart puts back: the last one sent, if the checkpoint still holds it. */
    private OptionalInt lastWaveSent() {
        return this.engine.checkpoint().map(sent -> OptionalInt.of(sent.nextWave())).orElse(OptionalInt.empty());
    }

    /** One logic tick, on the game-loop thread, a single step included. */
    public void doTick(int time) {
        this.reportRoundChange(() -> this.engine.doTick(time));
    }

    /** Runs {@code change} and has the EDT show what it did to the round. */
    private void reportRoundChange(Runnable change) {
        RoundState before = this.engine.round();
        change.run();
        RoundState after = this.engine.round();
        if (after.wave() != before.wave()) {
            SwingUtilities.invokeLater(() -> {
                this.setWavePreview();
                this.updateInfo();
                this.syncTransportButtons();
            });
        } else if (!after.equals(before)) {
            SwingUtilities.invokeLater(() -> {
                this.setWavePreview();
                this.syncTransportButtons();
            });
        }
        LevelOutcome outcome = after.outcome();
        if (outcome.isOver() && !before.outcome().isOver()) {
            SwingUtilities.invokeLater(() -> this.showOutcome(outcome));
        }
    }

    /** The single place tick speed changes, keeping the speed buttons and the dev panel in step. */
    private void setSpeed(TickSpeed speed) {
        this.currentSpeed = speed;
        if (!speed.isPaused()) {
            this.lastPlaySpeed = speed;
        }
        this.gameLoop.setSpeed(speed);
        this.syncTransportButtons();
        this.panelDev.showTicksPerSecond(speed.ticksPerSecond());
    }

    /** The speed buttons show the speed, and go dim once the level is won or lost. */
    private void syncTransportButtons() {
        this.header.showSpeed(this.currentSpeed);
        this.header.setSpeedEnabled(!this.levelLoaded || !this.engine.outcome().isOver());
        this.header.setRestartWave(this.levelLoaded ? this.lastWaveSent() : OptionalInt.empty());
    }

    /** Paints the last published frame; reads no simulation state. */
    public void paintBoard(Graphics2D g2) {
        RenderFrame frame = this.latestFrame;
        if (frame == null) {
            return;
        }
        this.painting = true;
        this.frameRenderer.paint(g2, frame);
        this.painting = false;
    }

    public void startPlacing(TowerFactory.Type t, float r) {
        this.engine.startPlacing(t, r);
    }

    public void unSelectTower() {
        this.engine.unSelectTower();
        this.engine.clearEnemySelection();
        this.inspectingEnemy = false;
        this.gameConsole.unselectTower();
        this.gameConsole.getTowerInfo().setExternalText(this.statusMessage);
    }

    public void clearCell(int x, int y) {
        this.engine.clearCell(x, y);
    }

    private void onBoardClicked(MouseEvent evt) {
        if (!this.levelLoaded) {
            return;
        }
        this.requestFocusInWindow();
        Point boardPixel = this.gameBoard.boardPixelAt(evt);
        int boardX = boardPixel.x;
        int boardY = boardPixel.y;
        this.unSelectTower();
        boolean wasPlacing = this.engine.isPlacingTower();
        BoardGeometry board = this.gameWorld.getBoard();
        if (board.containsPixel(boardX, boardY)) {
            this.panelDev.showClickedCell(board.cellX(boardX), board.cellY(boardY));
        }
        Optional<Tower> clicked = this.engine.mouseClicked(boardX, boardY);
        clicked.ifPresent(this.gameConsole::selectTower);
        if (clicked.isEmpty() && !wasPlacing) {
            this.engine.requestEnemySelectionAt(boardX, boardY);
            this.inspectingEnemy = true;
        }
        if (wasPlacing && !this.engine.isPlacingTower()) {
            this.panelTowerSelector.stopPlacing();
        } else if (this.engine.isPlacingTower()) {
            // Refused for want of cash: the shop sheet and the ghost stay up for the next try. The sheet first, since
            // showing it clears the highlight.
            this.panelTowerSelector.showPlacingSheet();
            this.engine.highlightCell(boardX, boardY);
        }
    }

    /**
     * Shows the selected enemy's inspector text from the published frame. Ignored until a click
     * requested a selection, so a frame built before a clear can't bring stale text back.
     */
    private void showEnemyInspection() {
        RenderFrame frame = this.latestFrame;
        PanelTowerInfo info = this.gameConsole.getTowerInfo();
        if (!this.inspectingEnemy || frame == null || info.hasSelectedTower()) {
            return;
        }
        frame.enemyInspection().ifPresent(info::showSheet);
    }

    private void onBoardMouseMoved(MouseEvent evt) {
        if (!this.levelLoaded) {
            return;
        }
        // Not away from a dev panel field: glancing at the board mid-typing must not eat the text.
        if (!this.panelDev.holdsFocus()) {
            this.requestFocusInWindow();
        }
        Point boardPixel = this.gameBoard.boardPixelAt(evt);
        int boardX = boardPixel.x;
        int boardY = boardPixel.y;
        if (this.engine.isPlacingTower()) {
            this.engine.highlightCell(boardX, boardY);
        }
        BoardGeometry board = this.gameWorld.getBoard();
        if (board.containsPixel(boardX, boardY)) {
            this.panelDev.showPointerCell(board.cellX(boardX), board.cellY(boardY));
        } else {
            this.panelDev.clearPointerCell();
        }
    }

    /** Where play stands, for what a key means. */
    private KeyContext keyContext() {
        KeyContext.Level level = KeyContext.Level.NONE;
        if (this.levelLoaded) {
            level = this.engine.outcome().isOver() ? KeyContext.Level.OVER : KeyContext.Level.PLAYING;
        }
        return new KeyContext(this.panelLevelSelect.isShowing(), level,
                this.openQuestion.filter(ConfirmPopup::isOpen).isPresent(), this.engine.isPlacingTower());
    }

    /**
     * Runs what a key means.
     *
     * @return whether the key was used up
     */
    private boolean run(KeyCommand command, KeyEvent evt) {
        return switch (command) {
            case KeyCommand.Act act -> this.run(act, evt);
            case KeyCommand.StartLevel(char key) -> this.panelLevelSelect.startByKey(key);
            case KeyCommand.BuySingles(int tier) -> {
                this.gameConsole.buySingles(tier);
                yield true;
            }
            case KeyCommand.PlaceTower(TowerFactory.Type type) -> {
                this.panelTowerSelector.doPlace(type.ordinal());
                yield true;
            }
            case KeyCommand.Play(TickSpeed speed) -> {
                this.playAt(speed);
                yield true;
            }
        };
    }

    private boolean run(KeyCommand.Act act, KeyEvent evt) {
        switch (act) {
            case PASS -> {
                return false;
            }
            case OFFER_TO_DEV_PANEL -> {
                return this.panelDev.runShortcut(KeyStroke.getKeyStrokeForEvent(evt));
            }
            case SWALLOW -> {
            }
            case RETURN_TO_MENU -> this.requestReturnToMenu();
            case RESTART_WAVE -> this.requestRestartWave();
            case CANCEL_PLACING -> {
                this.engine.cancelPlacing();
                this.panelTowerSelector.stopPlacing();
                this.unSelectTower();
            }
            case PAUSE -> this.pausePressed();
            case SELL_SELECTED -> this.gameConsole.getTowerInfo().sellSelected();
            case TOGGLE_DEV_PANEL -> this.toggleDevPanel();
            case SHOW_DEV_CHIPS -> this.panelDev.revealChips(true);
            case HIDE_DEV_CHIPS -> this.panelDev.revealChips(false);
        }
        return true;
    }

    private void initComponents() {
        try {
            UIManager.setLookAndFeel(UIManager.getSystemLookAndFeelClassName());
        } catch (Exception e) {
            LOG.warn("Could not set native look-and-feel, falling back to default", e);
        }

        addKeyListener(new KeyAdapter() {
            public void keyTyped(KeyEvent evt) {
                onFrameKeyTyped(evt);
            }

            public void keyPressed(KeyEvent evt) {
                onFrameKeyPressed(evt);
            }
        });

        GridBagConstraints gridBagConstraints;

        this.boardPanel = new JPanel();
        this.gamePanel = new JPanel();
        this.panelTowerSelector = new PanelTowerSelector();
        this.panelDev = new PanelDev();
        this.panelDev.setVisible(false);
        this.panelLevelSelect = new PanelLevelSelect(this.levelCatalog.levels(), this::startSelectedLevel);

        this.contentCardLayout = new CardLayout();
        getContentPane().setLayout(this.contentCardLayout);
        this.gamePanel.setLayout(new GridBagLayout());
        this.gamePanel.setBackground(Hud.BACKGROUND);

        this.boardPanel.setLayout(new GridBagLayout());

        this.boardPanel.setBackground(Hud.BACKGROUND);
        this.boardPanel.setForeground(Hud.FOREGROUND);
        this.boardPanel.addMouseListener(new MouseAdapter() {
            public void mouseClicked(MouseEvent evt) {
                onBoardClicked(evt);
            }

            public void mouseExited(MouseEvent evt) {
                TowerDefense.this.panelDev.clearPointerCell();
            }
        });
        this.boardPanel.addMouseMotionListener(new MouseMotionAdapter() {
            public void mouseMoved(MouseEvent evt) {
                onBoardMouseMoved(evt);
            }
        });

        gridBagConstraints = new GridBagConstraints();
        gridBagConstraints.gridx = 0;
        gridBagConstraints.gridy = 0;
        gridBagConstraints.fill = GridBagConstraints.BOTH;
        gridBagConstraints.weightx = 0.1;
        gridBagConstraints.weighty = 0.1;
        this.boardOverlays.addTo(this.boardPanel, gridBagConstraints);

        gridBagConstraints = new GridBagConstraints();
        gridBagConstraints.gridx = 0;
        gridBagConstraints.gridy = 0;
        gridBagConstraints.gridwidth = 2;
        gridBagConstraints.fill = GridBagConstraints.HORIZONTAL;
        this.gamePanel.add(this.header, gridBagConstraints);

        gridBagConstraints = new GridBagConstraints();
        gridBagConstraints.gridx = 0;
        gridBagConstraints.gridy = 1;
        gridBagConstraints.fill = GridBagConstraints.BOTH;
        gridBagConstraints.weightx = 0.1;
        gridBagConstraints.weighty = 0.1;
        JPanel boardRoom = new JPanel(new BoardFitLayout(this.boardPanel));
        boardRoom.setBackground(Hud.BACKGROUND);
        boardRoom.add(this.boardPanel);
        this.gamePanel.add(boardRoom, gridBagConstraints);

        gridBagConstraints = new GridBagConstraints();
        gridBagConstraints.gridx = 1;
        gridBagConstraints.gridy = 1;
        gridBagConstraints.gridheight = 3;
        gridBagConstraints.fill = GridBagConstraints.VERTICAL;
        gridBagConstraints.anchor = GridBagConstraints.PAGE_END;
        gridBagConstraints.weighty = 1.0;
        this.gamePanel.add(this.gameConsole, gridBagConstraints);

        gridBagConstraints = new GridBagConstraints();
        gridBagConstraints.gridx = 0;
        gridBagConstraints.gridy = 3;
        gridBagConstraints.fill = GridBagConstraints.HORIZONTAL;
        gridBagConstraints.anchor = GridBagConstraints.PAGE_END;
        this.gamePanel.add(this.panelTowerSelector, gridBagConstraints);

        // Between the board and the tower buttons, but added last, so the run-jtd Driver's
        // component indices for everything else stay as they were.
        gridBagConstraints = new GridBagConstraints();
        gridBagConstraints.gridx = 0;
        gridBagConstraints.gridy = 2;
        gridBagConstraints.fill = GridBagConstraints.HORIZONTAL;
        this.gamePanel.add(this.panelDev, gridBagConstraints);

        getContentPane().add(this.panelLevelSelect, CARD_MENU);
        getContentPane().add(this.gamePanel, CARD_GAME);
        this.contentCardLayout.show(getContentPane(), CARD_MENU);
    }

    /** Runs at {@code speed} and sends the next wave if one is ready, whether or not the game was paused. */
    private void playAt(TickSpeed speed) {
        this.setSpeed(speed);
        if (this.engine.isWaveReady()) {
            this.engine.requestNextWave();
        }
    }

    /**
     * Pauses, unless the game is already paused or a wave waits: then it plays on at the last speed and sends the
     * wave, since between waves there is nothing to pause.
     */
    private void pausePressed() {
        if (this.currentSpeed.isPaused() || this.engine.isWaveReady()) {
            this.playAt(this.lastPlaySpeed);
        } else {
            this.setSpeed(TickSpeed.PAUSED);
        }
    }

    private void onFrameKeyTyped(KeyEvent evt) {
        this.run(KeyInterpreter.typed(evt.getKeyChar(), modifiersOf(evt), this.keyContext()), evt);
    }

    /** Keys that type no character, such as Delete, arrive only as a press, so every {@link GameKey} is read here. */
    private void onFrameKeyPressed(KeyEvent evt) {
        GameKey.of(evt.getKeyCode())
                .ifPresent(key -> this.run(KeyInterpreter.pressed(keyOf(key), modifiersOf(evt), this.keyContext()), evt));
    }

    private static KeyInterpreter.Modifiers modifiersOf(KeyEvent evt) {
        return new KeyInterpreter.Modifiers(evt.isAltDown(), evt.isControlDown(), evt.isMetaDown());
    }

    private static KeyInterpreter.Key keyOf(GameKey key) {
        return switch (key) {
            case PAUSE -> KeyInterpreter.Key.PAUSE;
            case PLAY -> KeyInterpreter.Key.PLAY;
            case FAST -> KeyInterpreter.Key.FAST;
            case SUPER_FAST -> KeyInterpreter.Key.SUPER_FAST;
            case SELL -> KeyInterpreter.Key.SELL;
            case MENU -> KeyInterpreter.Key.MENU;
            case RESTART -> KeyInterpreter.Key.RESTART;
            case CONFIRM -> KeyInterpreter.Key.CONFIRM;
            case CANCEL -> KeyInterpreter.Key.CANCEL;
        };
    }

}
