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
import td.ui.board.BoardRenderer;
import td.ui.board.Java2DFrameRenderer;
import td.ui.board.PaintClock;
import td.ui.enemy.EndingLengths;
import td.ui.enemy.TurnLengths;
import td.ui.hud.GameBoard;
import td.ui.hud.GameScreen;
import td.ui.hud.KeyEventRouter;
import td.ui.hud.LevelQuestions;
import td.ui.hud.PanelTowerInfo;
import td.ui.hud.SoundSwitches;
import td.ui.render.AsciiBoardRenderer;
import td.ui.render.InfoSheet;
import td.ui.render.RenderFrame;
import td.util.ThreadConfined;
import td.util.Threads;
import td.util.TickSpeed;
import td.world.GameHost;
import td.world.GameWorld;

import javax.swing.JFrame;
import javax.swing.SwingUtilities;

import java.awt.Graphics2D;
import java.awt.Point;
import java.awt.event.FocusAdapter;
import java.awt.event.FocusEvent;
import java.io.Serial;
import java.util.List;
import java.util.Optional;
import java.util.OptionalInt;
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

    @Serial
    private static final long serialVersionUID = 1L;
    private static final String NAME = "Tower Defense";

    private final GameEngine engine;
    private final GameWorld gameWorld;
    private final DevControls devControls;
    private final DevSession devSession;
    private final TransportControl transport;
    private final GameBoard gameBoard;
    private final BoardRenderer boardRenderer;
    private final Java2DFrameRenderer frameRenderer = new Java2DFrameRenderer(PaintClock.none());
    private final String statusMessage = welcomeText();

    private final LoopDriver<RenderFrame> driver;
    private final GameSound sound;
    private final LevelLifecycle lifecycle;
    private final GameScreen screen;
    private final BoardPointer pointer;
    private final LevelQuestions questions;
    private final KeyCommandRunner keys;
    private boolean painting = false;

    private Optional<LevelDefinition> currentLevel = Optional.empty();

    /**
     * Builds the component tree on the EDT. The frame is shown last, so it is never realized before
     * its components exist.
     */
    public TowerDefense() {
        Threads.assertEventDispatchThread("TowerDefense construction");
        this.setLayout(null);
        this.setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        this.setTitle(NAME + " v" + AppVersion.VERSION);
        this.setFocusable(true);
        this.engine = new GameEngine(this);
        this.gameWorld = this.engine.getGameWorld();
        this.devControls = new DevControls(this.gameWorld, this.engine::cellHighlight);
        this.gameWorld.economy().addEconomyListener(this);
        this.gameWorld.playtestHooks().add(this.devControls::doTick);
        this.gameBoard = new GameBoard(this.gameWorld);
        this.gameBoard.onPaint(this::paintBoard);
        this.screen = new GameScreen(this, this.gameBoard, new BuiltInLevelCatalog().levels(), this::startSelectedLevel,
                this::onBoardClicked, this::onBoardMouseMoved);
        this.pointer = new BoardPointer(this.engine, this.screen.dev(), this.screen.console()::selectTower,
                this.screen.toolbar().shop()::stopPlacing, this.screen.toolbar().shop()::showPlacingSheet,
                this::unSelectTower, this.screen.toolbar().spells()::flash, this::endPlacing);
        // After the pointer, whose spell in hand the frame shows.
        this.boardRenderer = new BoardRenderer(this.gameWorld, this.engine::cellHighlight,
                this.pointer.spells()::shown, this.devControls::heldHexes, this.engine::getCurrentWaveIndex);
        AsciiBoardRenderer asciiBoard = new AsciiBoardRenderer();
        // The dump builds through a renderer of its own, so its frames at second zero move none of the board's clocks.
        BoardRenderer dumped = new BoardRenderer(this.gameWorld, this.engine::cellHighlight, Optional::empty,
                this.devControls::heldHexes, this.engine::getCurrentWaveIndex);
        this.driver = new LoopDriver<>(this.engine, this.devControls::runPending,
                new RenderPulse<>(this.engine, this.boardRenderer::buildFrame, RenderFrame::askedMood, TurnLengths::seconds),
                time -> asciiBoard.render(dumped.buildFrame(time, 0.0, 0.0)), SwingUtilities::invokeLater,
                new LoopDriver.Reactions(this::showNewWave, this::showRoundChange,
                        new LoopDriver.EndReactions(this::showDecided, this::showResults), this::repaintPublishedFrame),
                new ShowLengths<>(TurnLengths::seconds,
                        time -> EndingLengths.readTicks(List.of(this.gameWorld.enemies().getEnemies()), time),
                        frame -> frame.dark().isSettled()));
        PlayerSettings settings = PlayerSettings.inSaveFolder();
        this.sound = new GameSound(this.driver::scene, settings);
        this.lifecycle = new LevelLifecycle(this.driver.loop(), SwingUtilities::invokeLater);
        this.transport = new TransportControl(this::showPace, this.driver.loop()::requestStep,
                this.engine::isWaveReady, this.engine::requestNextWave, this.gameWorld.phaseTurn()::skip,
                this.driver::skipToResults);
        this.devSession = new DevSession(this.engine, this.devControls, this.screen.dev(), this::unSelectTower,
                this.screen.console()::selectTower, this::restoreGame);
        this.questions = new LevelQuestions(this.getLayeredPane(), this.gameBoard, this.screen.tooltips(),
                this.transport::speed, this.transport::setSpeed);
        this.keys = new KeyCommandRunner(this.engine, this.lifecycle, this.transport,
                new KeyCommandRunner.LevelKeys(this.screen.levelSelect()::startByKey, this::requestReturnToMenu,
                        this::requestRestartWave, new KeyCommandRunner.SwitchKeys(
                                this.screen.header().switches().damageNumbers()::cycle,
                                this.screen.header().switches().boardReadouts()::cycle, this.sound::toggleMuted)),
                new KeyCommandRunner.DevKeys(this::toggleDevPanel, this.screen.dev()::revealChips),
                new KeyCommandRunner.ShopKeys(this.screen.console()::buySingles,
                        type -> this.screen.toolbar().shop().doPlace(type.ordinal()), this::cancelPlacing,
                        this.screen.console().getTowerInfo()::sellSelected),
                new KeyCommandRunner.EndKeys(this.screen.results()::haveCome, this.driver::skipToResults,
                        this.screen.results()::toggle, this::restartLevel), this.pointer.spells());
        this.screen.console().setGameWorld(this.gameWorld);
        this.screen.header().onPause(this.transport::pausePressed);
        this.screen.header().onPlay(() -> this.transport.playAt(TickSpeed.NORMAL));
        this.screen.header().onFast(() -> this.transport.playAt(TickSpeed.FAST));
        this.screen.header().onSuperFast(() -> this.transport.playAt(TickSpeed.SUPER_FAST));
        this.screen.header().onMenu(this::requestReturnToMenu);
        this.screen.header().onRestart(this::requestRestartWave);
        this.screen.header().switches().damageNumbers().onChoice(mode -> {
            this.boardRenderer.damageNumbers().setMode(mode);
            settings.keep(PlayerSettings.DAMAGE_NUMBERS, mode.word());
        });
        this.screen.header().switches().damageNumbers().restore(settings.kept(PlayerSettings.DAMAGE_NUMBERS));
        this.screen.header().switches().boardReadouts().onChoice(readouts -> {
            this.boardRenderer.setReadouts(readouts);
            settings.keep(PlayerSettings.BOARD_READOUTS, readouts.word());
        });
        this.screen.header().switches().boardReadouts().restore(settings.kept(PlayerSettings.BOARD_READOUTS));
        SoundSwitches soundSwitches = this.screen.header().switches().sound();
        soundSwitches.onMute(this.sound::toggleMuted);
        soundSwitches.onMusicVolume(this.sound::setMusicVolume);
        soundSwitches.onEffectsVolume(this.sound::setEffectsVolume);
        soundSwitches.onVolumeSettled(this.sound::keepChoice);
        soundSwitches.onReleaseFocus(this::requestFocusInWindow);
        soundSwitches.showVolumes(this.sound.musicVolume(), this.sound.effectsVolume());
        this.sound.onMuted(soundSwitches::showMuted);
        this.screen.results().onPlayAgain(this::requestRestartWave);
        this.screen.results().onRestartLevel(this::restartLevel);
        this.screen.results().onBackToMenu(this::requestReturnToMenu);
        this.screen.toolbar().shop().doInit(this.gameWorld);
        this.screen.toolbar().shop().onStartPlacing((type, range) -> {
            this.pointer.spells().cancel();
            this.engine.startPlacing(type, range);
        });
        this.screen.toolbar().spells().onSpell(this.pointer.spells()::button);
        this.screen.pointer().onButtons((at, primary) -> this.pointer.press(at.x, at.y, primary),
                at -> this.pointer.drag(at.x, at.y), (at, primary) -> this.pointer.release(at.x, at.y, primary));
        this.screen.pointer().onLeft(this.pointer::leave);
        this.screen.onWindowLeft(() -> {
            this.pointer.spells().focusLost();
            this.sound.windowLeft();
        });
        this.screen.onWindowEntered(this.sound::windowEntered);
        this.addFocusListener(new FocusAdapter() {
            /** A control that takes the focus takes the release of a held spell key with it. */
            @Override
            public void focusLost(FocusEvent evt) {
                TowerDefense.this.pointer.spells().focusLost();
            }
        });
        this.screen.toolbar().shop().onShowSheet(this::showInfoSheet);
        this.screen.toolbar().shop().setTooltips(this.screen.tooltips());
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
        this.screen.dev().onNumbersTuning(this.boardRenderer.damageNumbers()::setTuning);
        this.screen.dev().setSounds(GameSound.names(), this.sound::heard, this.sound::lateBlocks);
        this.screen.dev().onPlaySound(this.sound::play);
        this.screen.dev().onReloadSounds(this.sound::reload);
        this.screen.dev().onWatchSounds(this.sound::setWatched);
        this.screen.dev().onInfoText(this::setInfoText);
        this.screen.dev().onReleaseFocus(this::requestFocusInWindow);
        new KeyEventRouter(
                (key, modifiers, offer) -> this.keys.run(KeyInterpreter.typed(key, modifiers, this.keyContext()), offer),
                (key, modifiers, offer) -> this.keys.run(KeyInterpreter.pressed(key, modifiers, this.keyContext()), offer),
                (digit, phase, modifiers, offer) -> this.keys.run(KeyInterpreter.spell(digit, phase, modifiers,
                        this.keyContext()), offer),
                (key, phase, offer) -> this.keys.run(KeyInterpreter.shortcut(key, phase, this.isFocused(),
                        this.screen.dev().isShowing()), offer),
                this.screen.dev()::runShortcut).listenOn(this);
        this.screen.placeBoard(this.gameBoard);
        this.screen.sizeForMenu();
        this.setLocationRelativeTo(null);
        this.setVisible(true);
    }

    /** The welcome text: only the keys no button in sight shows on its chip. */
    static String welcomeText() {
        return """
                Welcome to Tower Defense

                Every button with a key shows it in its corner.

                esc - cancel placing
                v - sound on or off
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
        this.screen.pointer().showAim(this.pointer.spells().aiming(), this.gameWorld.spells().aimBlocked());
        this.screen.toolbar().spells().show(this.gameWorld.spells().bar());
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
        this.lifecycle.stopLoopThen(() -> {
            this.installLevel(level);
            this.openGameWindow();
        });
    }

    /** Sizes the window for the level just installed, which {@link #restartLevel} leaves as the player has it. */
    private void openGameWindow() {
        this.screen.devPlacement().forgetSize();
        this.screen.sizeForGame();
        this.screen.devPlacement().fit();
        this.setLocationRelativeTo(null);
    }

    private void installLevel(LevelDefinition level) {
        this.screen.tooltips().closeAll();
        this.currentLevel = Optional.of(level);
        this.screen.console().setLevelEnded(false);
        this.screen.results().reset();
        this.unSelectTower();
        this.screen.toolbar().shop().stopPlacing();
        this.pointer.spells().cancel();
        this.driver.reset();
        this.screen.header().reset();
        this.screen.showVoiceOf(level);
        this.engine.loadLevel(level);
        this.screen.showGameCard();
        this.gameBoard.recalculateBoard(level.width(), level.height());
        this.screen.dev().refresh();
        this.setWavePreview();
        this.transport.setSpeed(TickSpeed.NORMAL);
        this.lifecycle.start();
        this.sound.start();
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
        this.driver.reset();
        this.screen.tooltips().closeAll();
        this.transport.setSpeed(TickSpeed.PAUSED);
        this.screen.results().reset();
        this.unSelectTower();
        this.screen.console().getWaveInfo().clearWaves();
        this.screen.header().reset();
        this.screen.toolbar().shop().stopPlacing();
        this.pointer.spells().cancel();
        this.screen.dev().setVisible(false);
        this.boardRenderer.setCellGridShown(false);
        this.screen.devPlacement().forgetSize();
        this.screen.showMenuCard();
        this.screen.sizeForMenu();
        this.setLocationRelativeTo(null);
    }

    /**
     * Puts the last wave sent back as it was sent, if one was. Asks first while the level is still in progress, unless
     * something else is asking.
     */
    private void requestRestartWave() {
        if (!this.lifecycle.isLevelLoaded()) {
            return;
        }
        OptionalInt sent = this.lastWaveSent();
        if (this.engine.outcome().isOver()) {
            sent.ifPresent(_ -> this.restartWave(this.transport.playSpeed()));
        } else if (!this.questions.isOpen()) {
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

    /** What a rebuilt game starts with on screen: no tooltip, no selection, no placing, and no results unless over. */
    private void clearBoardUi() {
        this.screen.tooltips().closeAll();
        if (!this.engine.outcome().isOver()) {
            this.driver.forgetEnd();
            this.screen.results().reset();
            this.screen.console().setLevelEnded(false);
        }
        this.unSelectTower();
        this.screen.toolbar().shop().stopPlacing();
        this.pointer.spells().cancel();
    }

    public void setInfoText(String s) {
        this.unSelectTower();
        this.screen.console().getTowerInfo().setExternalText(s);
    }

    private void showInfoSheet(InfoSheet sheet) {
        this.unSelectTower();
        this.screen.console().getTowerInfo().showSheet(sheet);
    }

    private void setWavePreview() {
        this.screen.console().getWaveInfo().show(this.engine.waveProgress(), this.engine.isWaveReady(),
                this.engine.outcome());
    }

    private void restoreGame(GameSave save) {
        this.rebuildThen(() -> this.restoreInPlay(save),
                problem -> this.screen.dev().showMessage(problem.orElse("Loaded: wave " + save.nextWave() + " is next")));
    }

    /** Restores {@code save}; a game that is over plays on at the player's speed, not at the one its end set. */
    private Optional<String> restoreInPlay(GameSave save) {
        boolean wasOver = this.engine.outcome().isOver();
        Optional<String> problem = this.engine.restore(save);
        if (wasOver && !this.engine.outcome().isOver()) {
            this.transport.setSpeed(this.transport.playSpeed());
        }
        return problem;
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

    /** Puts the level back to its first wave, in the window as it is. */
    private void restartLevel() {
        this.currentLevel.ifPresent(level -> this.lifecycle.stopLoopThen(() -> this.installLevel(level)));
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

    /** Any purchase refused for want of cash, a tower or an upgrade, by click or key, flashes the cash icon and is heard. */
    @Override
    public void paymentRefused() {
        this.sound.paymentRefused();
        SwingUtilities.invokeLater(this.screen.header()::cashRefused);
    }

    /**
     * The level was won or lost. The end sets the speed last, over the one a closing question puts back: a lost game
     * pauses itself, a won one plays its ending.
     */
    private void showDecided(LevelOutcome outcome) {
        this.questions.cancel();
        if (outcome == LevelOutcome.LOST) {
            this.transport.setSpeed(TickSpeed.PAUSED);
        } else {
            this.transport.runEnding();
        }
        this.endPlacing();
        this.pointer.spells().cancel();
        this.setWavePreview();
        this.screen.console().setLevelEnded(true);
    }

    private void showResults() {
        this.currentLevel.ifPresent(level -> this.engine.result().ifPresent(result ->
                this.screen.showResults(result, level.name(), this.gameWorld.level(), this.lastWaveSent())));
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

    /** The speed buttons show the speed, and go dim once the level is won. */
    private void syncTransportButtons() {
        this.screen.header().showSpeed(this.transport.speed());
        this.screen.header().setSpeedEnabled(!this.lifecycle.isLevelLoaded() || this.engine.outcome() != LevelOutcome.WON);
        this.screen.header().setRestartWave(this.lifecycle.isLevelLoaded() ? this.lastWaveSent() : OptionalInt.empty());
    }

    /** Paints the last published frame; reads no simulation state. */
    private void paintBoard(Graphics2D g2) {
        this.driver.frame().ifPresent(frame -> {
            this.painting = true;
            try {
                this.frameRenderer.paintBoard(g2, frame);
            } finally {
                this.painting = false;
            }
        });
    }

    /** Ends the placing of a tower, if one is being placed: a spell taken in hand, or the level's end, takes over. */
    private void endPlacing() {
        if (this.engine.isPlacingTower()) {
            this.engine.cancelPlacing();
            this.cancelPlacing();
        }
    }

    /** The shop and the selection let go of a placing the player cancelled. */
    private void cancelPlacing() {
        this.screen.toolbar().shop().stopPlacing();
        this.unSelectTower();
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
        // Not away from a dev panel field, whose text it would eat mid-typing, nor from the sound panel: it would close.
        if (!this.screen.dev().holdsFocus() && !this.screen.header().switches().sound().isOpen()) {
            this.requestFocusInWindow();
        }
        this.pointer.move(boardPixel.x, boardPixel.y);
    }

    /** Where play stands, for what a key means. */
    private KeyContext keyContext() {
        return this.keys.context(this.screen.levelSelect().isShowing(), this.questions.isOpen());
    }
}
