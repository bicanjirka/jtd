package td;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import td.dev.DevControls;
import td.economy.EconomyListener;
import td.economy.EconomyState;
import td.level.BuiltInLevelCatalog;
import td.level.LevelDefinition;
import td.level.LevelOutcome;
import td.save.GameSave;
import td.tower.TowerFactory;
import td.ui.BoardRenderer;
import td.ui.GameBoard;
import td.ui.GameKey;
import td.ui.GameScreen;
import td.ui.Java2DFrameRenderer;
import td.ui.LevelQuestions;
import td.ui.PanelTowerInfo;
import td.ui.TooltipDelays;
import td.ui.TooltipLayer;
import td.ui.render.AsciiBoardRenderer;
import td.ui.render.InfoSheet;
import td.ui.render.RenderFrame;
import td.util.ThreadConfined;
import td.util.Threads;
import td.util.TickSpeed;
import td.world.GameHost;
import td.world.GameWorld;

import javax.swing.JFrame;
import javax.swing.KeyStroke;
import javax.swing.SwingUtilities;

import java.awt.Graphics2D;
import java.awt.KeyboardFocusManager;
import java.awt.Point;
import java.awt.event.InputEvent;
import java.awt.event.KeyAdapter;
import java.awt.event.KeyEvent;
import java.awt.event.WindowAdapter;
import java.awt.event.WindowEvent;
import java.io.IOException;
import java.io.InputStream;
import java.io.Serial;
import java.util.Optional;
import java.util.OptionalInt;
import java.util.Properties;
import java.util.function.BooleanSupplier;
import java.util.function.Consumer;
import java.util.function.Supplier;

// Inspired by HexTD

/**
 * The application window and the only class on both sides of the headless/Swing boundary: it builds
 * the game loop's pulses, turns input into engine calls, and is the engine's {@link GameHost}.
 * <p>
 * A {@link CardLayout} switches between the level-select menu and the game.
 * {@link #startSelectedLevel} is re-enterable on the same engine and loop.
 * <p>
 * {@link #economyChanged} and the pulses' reactions come from the {@code game-loop} thread, so their
 * Swing work goes through {@code invokeLater}. New gameplay rules belong in the engine, not here.
 */
@ThreadConfined(value = ThreadConfined.Owner.EVENT_DISPATCH_THREAD)
public class TowerDefense extends JFrame implements EconomyListener, GameHost {

    private static final Logger LOG = LoggerFactory.getLogger(TowerDefense.class);

    static final String VERSION = loadVersion();
    @Serial
    private static final long serialVersionUID = 1L;
    private static final String NAME = "Tower Defense";
    private static final KeyStroke DEV_PANEL_KEY = KeyStroke.getKeyStroke(KeyEvent.VK_D,
            InputEvent.CTRL_DOWN_MASK | InputEvent.SHIFT_DOWN_MASK);

    private final GameEngine engine;
    private final GameWorld gameWorld;
    private final DevControls devControls;
    private final DevSession devSession;
    private final TransportControl transport;
    private final GameBoard gameBoard;
    private final BoardRenderer boardRenderer;
    private final Java2DFrameRenderer frameRenderer = new Java2DFrameRenderer();
    private final String statusMessage = welcomeText();

    private final LoopDriver<RenderFrame> driver;
    private final LevelLifecycle lifecycle;
    private final GameScreen screen;
    private final BoardPointer pointer;
    private final LevelQuestions questions;
    private final KeyCommandRunner keys;
    private boolean painting = false;

    private TooltipLayer tooltips;
    private Optional<LevelDefinition> currentLevel = Optional.empty();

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
        AsciiBoardRenderer asciiBoard = new AsciiBoardRenderer();
        this.driver = new LoopDriver<>(this.engine, this.devControls::runPending, this.boardRenderer::buildFrame,
                time -> asciiBoard.render(this.boardRenderer.buildFrame(time, 0.0, 0.0)), SwingUtilities::invokeLater,
                new LoopDriver.Reactions(this::showNewWave, this::showRoundChange, this::showOutcome,
                        this::repaintPublishedFrame));
        this.lifecycle = new LevelLifecycle(this.driver.loop(), SwingUtilities::invokeLater);
        this.transport = new TransportControl(this::showPace, this.driver.loop()::requestStep,
                this.engine::isWaveReady, this.engine::requestNextWave);
        this.gameWorld.economy().addEconomyListener(this);
        this.gameWorld.playtestHooks().add(this.devControls::doTick);
        this.gameBoard = new GameBoard(this, this.gameWorld);
        this.screen = new GameScreen(this, this.gameBoard, new BuiltInLevelCatalog().levels(), this::startSelectedLevel,
                this::onBoardClicked, this::onBoardMouseMoved);
        this.addFrameKeyListener();
        this.pointer = new BoardPointer(this.engine, this.screen.dev(), this.screen.console()::selectTower,
                this.screen.shop()::stopPlacing, this.screen.shop()::showPlacingSheet);
        this.devSession = new DevSession(this.engine, this.devControls, this.screen.dev(), this::unSelectTower,
                this.screen.console()::selectTower, this::restoreGame);
        this.tooltips = new TooltipLayer(this.getLayeredPane(), TooltipDelays.standard());
        this.screen.console().setTooltips(this.tooltips);
        this.screen.header().setTooltips(this.tooltips);
        this.screen.dev().setTooltips(this.tooltips);
        this.questions = new LevelQuestions(this.getLayeredPane(), this.gameBoard, this.tooltips, this.transport::speed,
                this.transport::setSpeed);
        this.keys = new KeyCommandRunner(this.engine, this.lifecycle, this.transport, new KeyCommandRunner.LevelKeys() {
            @Override
            public boolean startLevel(char key) {
                return TowerDefense.this.screen.levelSelect().startByKey(key);
            }

            @Override
            public void returnToMenu() {
                TowerDefense.this.requestReturnToMenu();
            }

            @Override
            public void restartWave() {
                TowerDefense.this.requestRestartWave();
            }

            @Override
            public void toggleDevPanel() {
                TowerDefense.this.toggleDevPanel();
            }

            @Override
            public void revealDevChips(boolean revealed) {
                TowerDefense.this.screen.dev().revealChips(revealed);
            }
        }, new KeyCommandRunner.ShopKeys() {
            @Override
            public void buySingles(int tier) {
                TowerDefense.this.screen.console().buySingles(tier);
            }

            @Override
            public void placeTower(TowerFactory.Type type) {
                TowerDefense.this.screen.shop().doPlace(type.ordinal());
            }

            @Override
            public void placingCancelled() {
                TowerDefense.this.screen.shop().stopPlacing();
                TowerDefense.this.unSelectTower();
            }

            @Override
            public void sellSelected() {
                TowerDefense.this.screen.console().getTowerInfo().sellSelected();
            }
        });
        this.screen.console().setGameWorld(this.gameWorld);
        this.screen.header().onPause(this.transport::pausePressed);
        this.screen.header().onPlay(() -> this.transport.playAt(TickSpeed.NORMAL));
        this.screen.header().onFast(() -> this.transport.playAt(TickSpeed.FAST));
        this.screen.header().onSuperFast(() -> this.transport.playAt(TickSpeed.SUPER_FAST));
        this.screen.header().onMenu(this::requestReturnToMenu);
        this.screen.overlays().onBackToMenu(this::requestReturnToMenu);
        this.screen.header().onRestart(this::requestRestartWave);
        this.screen.overlays().onPlayAgain(this::requestRestartWave);
        this.screen.shop().doInit(this.gameWorld, this);
        this.screen.shop().setTooltips(this.tooltips);
        this.screen.dev().setGameWorld(this.gameWorld, this.devControls);
        this.screen.dev().onSkipWave(this.devSession::skipWave);
        this.screen.dev().onJumpToWave(this.devSession::jumpToWave);
        this.screen.dev().onRestart(this::restartLevel);
        this.screen.dev().onStep(this.transport::stepOneTick);
        this.screen.dev().onNudgeSpeed(this.transport::nudge);
        this.screen.dev().onResetTower(this.devSession::rebuildSelectedTower);
        this.screen.dev().onSaveGame(() -> this.currentLevel.ifPresent(level -> this.devSession.save(level.name())));
        this.screen.dev().onLoadGame(() -> this.currentLevel.ifPresent(level -> this.devSession.load(level.name())));
        this.screen.dev().onCellGrid(this.boardRenderer::setCellGridShown);
        this.screen.dev().onInfoText(this::setInfoText);
        this.screen.dev().onReleaseFocus(this::requestFocusInWindow);
        // A dispatcher, not a key binding: the frame itself usually holds the focus, and a
        // Window runs no bindings. It also sees keys while a dev panel field has the focus.
        KeyboardFocusManager.getCurrentKeyboardFocusManager().addKeyEventDispatcher(this::dispatchShortcut);
        // Alt released in another window never arrives here.
        this.addWindowListener(new WindowAdapter() {
            @Override
            public void windowDeactivated(WindowEvent evt) {
                TowerDefense.this.screen.dev().revealChips(false);
            }
        });

        this.screen.placeBoard(this.gameBoard);
        this.screen.sizeForMenu();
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

    /**
     * Repaints from the last published frame and refreshes the side panel's live tower stats,
     * skipping the repaint while one is still in flight.
     */
    private void repaintPublishedFrame() {
        this.screen.console().refreshSelected();
        this.updateInfo();
        this.screen.header().pulse();
        this.driver.frame().flatMap(RenderFrame::towerSheet).ifPresent(this.screen.console().getTowerInfo()::showTowerSheet);
        this.showEnemyInspection();
        // Cosmetic animation runs on the EDT render cadence, never in tick code.
        this.screen.console().getWaveInfo().doTick(this.driver.time());
        if (this.screen.dev().isVisible()) {
            this.screen.dev().doTick(this.driver.time());
        }
        if (!this.painting) {
            this.screen.repaintBoard();
        }
    }

    /**
     * The level-select callback. Safe to run any number of times and from a dirty state, including
     * a fast double-click.
     */
    private void startSelectedLevel(LevelDefinition level) {
        this.lifecycle.stopLoopThen(() -> this.installLevel(level));
    }

    private void installLevel(LevelDefinition level) {
        this.tooltips.closeAll();
        this.currentLevel = Optional.of(level);
        this.screen.console().setLevelEnded(false);
        this.screen.overlays().reset();
        this.unSelectTower();
        this.screen.shop().stopPlacing();
        this.driver.reset();
        this.screen.header().reset();
        this.screen.showVoiceOf(level);
        this.engine.loadLevel(level);
        this.screen.showGameCard();
        this.gameBoard.recalculateBoard(level.width(), level.height());
        this.screen.devPlacement().forgetSize();
        this.screen.sizeForGame();
        this.screen.dev().refresh();
        this.screen.devPlacement().fit();
        this.setLocationRelativeTo(null);
        this.setWavePreview();
        this.transport.setSpeed(TickSpeed.NORMAL);
        this.lifecycle.start();
        this.requestFocusInWindow();
    }

    /** The single route back to the menu. Confirms first while the level is still in progress. */
    private void requestReturnToMenu() {
        if (!this.lifecycle.isLevelLoaded()) {
            return;
        }
        if (this.engine.outcome().isOver()) {
            this.returnToMenu();
        } else if (!this.questions.isOpen()) {
            this.questions.askToAbandonLevel(this::returnToMenu);
        }
    }

    /**
     * Undoes only what {@link #startSelectedLevel} set up; the engine is reset by the next level
     * load.
     */
    private void returnToMenu() {
        this.lifecycle.stopLoopThen(this::showMenu);
    }

    private void showMenu() {
        // The loop is stopped, and the board left behind ends every trace on it.
        this.gameWorld.enemyObservation().endAll("level-ended");
        this.tooltips.closeAll();
        this.transport.setSpeed(TickSpeed.PAUSED);
        this.screen.overlays().reset();
        this.unSelectTower();
        this.screen.console().getWaveInfo().clearWaves();
        this.screen.header().reset();
        this.screen.shop().stopPlacing();
        this.screen.dev().setVisible(false);
        this.boardRenderer.setCellGridShown(false);
        this.screen.devPlacement().forgetSize();
        this.screen.showMenuCard();
        this.screen.sizeForMenu();
        this.setLocationRelativeTo(null);
    }

    /** Asks whether to put the last wave sent back as it was sent, if one was sent and nothing else is asking. */
    private void requestRestartWave() {
        OptionalInt sent = this.lastWaveSent();
        if (this.lifecycle.isLevelLoaded() && !this.questions.isOpen()) {
            sent.ifPresent(wave -> this.questions.askToRestartWave(wave, this::restartWave));
        }
    }

    /** Puts the last wave sent back, then plays on at {@code speed}, or at the last speed played if paused. */
    private void restartWave(TickSpeed speed) {
        this.rebuildThen(this.engine::restartWave, problem -> {
            this.transport.resumeAt(speed);
            problem.ifPresent(this.screen.dev()::showMessage);
        });
    }

    /**
     * Has {@code rebuild} put a game back with no tick running meanwhile, then shows the game it put back and hands
     * {@code report} what of it is missing.
     */
    private void rebuildThen(Supplier<Optional<String>> rebuild, Consumer<Optional<String>> report) {
        this.lifecycle.rebuildThen(rebuild, this::clearBoardUi, problem -> {
            this.setWavePreview();
            this.updateInfo();
            this.syncTransportButtons();
            report.accept(problem);
        });
    }

    /** What a rebuilt game starts with on screen: no tooltip, no selection, no placing, and no overlay unless over. */
    private void clearBoardUi() {
        this.tooltips.closeAll();
        if (!this.engine.outcome().isOver()) {
            this.screen.overlays().reset();
            this.screen.console().setLevelEnded(false);
        }
        this.unSelectTower();
        this.screen.shop().stopPlacing();
    }

    public void setInfoText(String s) {
        this.unSelectTower();
        this.screen.console().getTowerInfo().setExternalText(s);
    }

    public void showInfoSheet(InfoSheet sheet) {
        this.unSelectTower();
        this.screen.console().getTowerInfo().showSheet(sheet);
    }

    private void setWavePreview() {
        this.screen.console().getWaveInfo().show(this.engine.waveProgress(), this.engine.isWaveReady(),
                this.engine.outcome());
    }

    private void restoreGame(GameSave save) {
        this.rebuildThen(() -> this.engine.restore(save),
                problem -> this.screen.dev().showMessage(problem.orElse("Loaded: wave " + save.nextWave() + " is next")));
    }

    /** Opens or closes the dev panel. The cell grid shows only while the panel is open. */
    private void toggleDevPanel() {
        if (!this.lifecycle.isLevelLoaded()) {
            return;
        }
        boolean show = !this.screen.dev().isVisible();
        this.screen.dev().refresh();
        this.screen.dev().revealChips(false);
        this.screen.dev().setVisible(show);
        this.boardRenderer.setCellGridShown(show && this.screen.dev().isCellGridOn());
        if (!show) {
            this.requestFocusInWindow();
        }
        this.screen.devPlacement().fit();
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
        return this.keys.run(KeyInterpreter.shortcut(key, phaseOf(evt), this.isFocused(), this.screen.dev().isShowing()),
                this.offerToDevPanel(evt));
    }

    private BooleanSupplier offerToDevPanel(KeyEvent evt) {
        return () -> this.screen.dev().runShortcut(KeyStroke.getKeyStrokeForEvent(evt));
    }

    private static KeyInterpreter.Phase phaseOf(KeyEvent evt) {
        return switch (evt.getID()) {
            case KeyEvent.KEY_PRESSED -> KeyInterpreter.Phase.PRESSED;
            case KeyEvent.KEY_RELEASED -> KeyInterpreter.Phase.RELEASED;
            default -> KeyInterpreter.Phase.TYPED;
        };
    }

    private void restartLevel() {
        this.currentLevel.ifPresent(this::startSelectedLevel);
    }

    private void updateInfo() {
        this.screen.header().setCheats(this.gameWorld.playtestRules().livesUnlimited(), this.gameWorld.economy().freeBuild());
        this.screen.header().show(this.engine.waveProgress(), this.engine.isWaveReady(), this.engine.outcome(),
                this.gameWorld.economy().state());
    }

    /** Runs on the game-loop thread too. */
    public void economyChanged(EconomyState state) {
        SwingUtilities.invokeLater(this::updateInfo);
    }

    /** Any purchase refused for want of cash, a tower or an upgrade, by click or key, flashes the cash icon. */
    @Override
    public void paymentRefused() {
        SwingUtilities.invokeLater(this.screen.header()::cashRefused);
    }

    /** Callers pass an outcome only on the transition, so each overlay shows once. */
    private void showOutcome(LevelOutcome outcome) {
        this.syncTransportButtons();
        this.setWavePreview();
        switch (outcome) {
            case PLAYING -> {
            }
            case WON -> {
                this.screen.console().setLevelEnded(true);
                this.screen.overlays().showWon(this.lastWaveSent());
            }
            case LOST -> {
                this.screen.console().setLevelEnded(true);
                this.screen.overlays().showLost(this.lastWaveSent());
            }
        }
    }

    /** The wave a restart puts back: the last one sent, if the checkpoint still holds it. */
    private OptionalInt lastWaveSent() {
        return this.engine.checkpoint().map(sent -> OptionalInt.of(sent.nextWave())).orElse(OptionalInt.empty());
    }

    /** A new wave started, or one was skipped or jumped to. */
    private void showNewWave() {
        this.setWavePreview();
        this.updateInfo();
        this.syncTransportButtons();
    }

    /** The round moved on within its wave. */
    private void showRoundChange() {
        this.setWavePreview();
        this.syncTransportButtons();
    }

    /** Runs the loop at {@code speed}, keeping the speed buttons and the dev panel in step. */
    private void showPace(TickSpeed speed) {
        this.driver.loop().setSpeed(speed);
        this.syncTransportButtons();
        this.screen.dev().showTicksPerSecond(speed.ticksPerSecond());
    }

    /** The speed buttons show the speed, and go dim once the level is won or lost. */
    private void syncTransportButtons() {
        this.screen.header().showSpeed(this.transport.speed());
        this.screen.header().setSpeedEnabled(!this.lifecycle.isLevelLoaded() || !this.engine.outcome().isOver());
        this.screen.header().setRestartWave(this.lifecycle.isLevelLoaded() ? this.lastWaveSent() : OptionalInt.empty());
    }

    /** Paints the last published frame; reads no simulation state. */
    public void paintBoard(Graphics2D g2) {
        this.driver.frame().ifPresent(frame -> {
            this.painting = true;
            this.frameRenderer.paint(g2, frame);
            this.painting = false;
        });
    }

    public void startPlacing(TowerFactory.Type t, float r) {
        this.engine.startPlacing(t, r);
    }

    public void unSelectTower() {
        this.engine.unSelectTower();
        this.engine.clearEnemySelection();
        this.pointer.forgetEnemy();
        this.screen.console().unselectTower();
        this.screen.console().getTowerInfo().setExternalText(this.statusMessage);
    }

    public void clearCell(int x, int y) {
        this.engine.clearCell(x, y);
    }

    private void onBoardClicked(Point boardPixel) {
        if (!this.lifecycle.isLevelLoaded()) {
            return;
        }
        this.requestFocusInWindow();
        this.unSelectTower();
        this.pointer.click(boardPixel.x, boardPixel.y);
    }

    /**
     * Shows the selected enemy's inspector text from the published frame. Ignored until a click
     * requested a selection, so a frame built before a clear can't bring stale text back.
     */
    private void showEnemyInspection() {
        PanelTowerInfo info = this.screen.console().getTowerInfo();
        if (!this.pointer.isInspectingEnemy() || info.hasSelectedTower()) {
            return;
        }
        this.driver.frame().flatMap(RenderFrame::enemyInspection).ifPresent(info::showSheet);
    }

    private void onBoardMouseMoved(Point boardPixel) {
        if (!this.lifecycle.isLevelLoaded()) {
            return;
        }
        // Not away from a dev panel field: glancing at the board mid-typing must not eat the text.
        if (!this.screen.dev().holdsFocus()) {
            this.requestFocusInWindow();
        }
        this.pointer.move(boardPixel.x, boardPixel.y);
    }

    /** Where play stands, for what a key means. */
    private KeyContext keyContext() {
        return this.keys.context(this.screen.levelSelect().isShowing(), this.questions.isOpen());
    }

    private void addFrameKeyListener() {
        addKeyListener(new KeyAdapter() {
            public void keyTyped(KeyEvent evt) {
                onFrameKeyTyped(evt);
            }

            public void keyPressed(KeyEvent evt) {
                onFrameKeyPressed(evt);
            }
        });
    }

    private void onFrameKeyTyped(KeyEvent evt) {
        this.keys.run(KeyInterpreter.typed(evt.getKeyChar(), modifiersOf(evt), this.keyContext()),
                this.offerToDevPanel(evt));
    }

    /** Keys that type no character, such as Delete, arrive only as a press, so every {@link GameKey} is read here. */
    private void onFrameKeyPressed(KeyEvent evt) {
        GameKey.of(evt.getKeyCode())
                .ifPresent(key -> this.keys.run(KeyInterpreter.pressed(keyOf(key), modifiersOf(evt), this.keyContext()),
                        this.offerToDevPanel(evt)));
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
