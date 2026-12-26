package td;

import td.key.Phase;
import td.tower.TowerFactory;
import td.util.ThreadConfined;
import td.util.TickSpeed;

import java.util.function.BooleanSupplier;
import java.util.function.Consumer;
import java.util.function.IntConsumer;
import java.util.function.Predicate;

/**
 * Runs what a key means: the transport's and the engine's commands itself, the rest through the calls on the screen
 * it is handed. Where play stands, for what a key means, is its {@link #context} too.
 */
@ThreadConfined(value = ThreadConfined.Owner.EVENT_DISPATCH_THREAD)
final class KeyCommandRunner {

    private final GameEngine engine;
    private final LevelLifecycle lifecycle;
    private final TransportControl transport;
    private final LevelKeys level;
    private final DevKeys dev;
    private final ShopKeys shop;
    private final EndKeys end;
    private final SpellInput spells;

    KeyCommandRunner(GameEngine engine, LevelLifecycle lifecycle, TransportControl transport, LevelKeys level,
            DevKeys dev, ShopKeys shop, EndKeys end, SpellInput spells) {
        this.engine = engine;
        this.lifecycle = lifecycle;
        this.transport = transport;
        this.level = level;
        this.dev = dev;
        this.shop = shop;
        this.end = end;
        this.spells = spells;
    }

    /**
     * What a key asks of the menu and of the level around play.
     *
     * @param startLevel starts the level a card's key names, and answers whether one did
     * @param ways       the ways out of the level, as their buttons ask for them
     * @param switches   what the keys of the settings do
     */
    record LevelKeys(Predicate<Character> startLevel, ControlsWiring.Ways ways, SwitchKeys switches) {
    }

    /**
     * What a key asks of what the player sets.
     *
     * @param toggleSettings     opens the settings, or closes them
     * @param cycleDamageNumbers switches the damage numbers to the next of Off, Auto and All
     * @param cycleReadouts      switches the board readouts to their next mode
     * @param toggleSound        turns the sound off, or on again
     */
    record SwitchKeys(Runnable toggleSettings, Runnable cycleDamageNumbers, Runnable cycleReadouts, Runnable toggleSound) {
    }

    /**
     * What a key asks of a level that is over.
     *
     * @param resultsCame   whether its results have come, lifted off the board or not
     * @param skipToResults has them come at once
     * @param toggleResults lifts them off the board, or brings them back
     */
    record EndKeys(BooleanSupplier resultsCame, Runnable skipToResults, Runnable toggleResults) {
    }

    /** What a key asks of the developer's panels: opening or closing each, and showing the dev panel's key chips or not. */
    record DevKeys(Runnable togglePanel, Runnable toggleWaves, Consumer<Boolean> revealChips) {
    }

    /**
     * What a key asks of the shop and the selection.
     *
     * @param placingCancelled has the shop and the selection let go of a cancelled placing
     */
    record ShopKeys(IntConsumer buySingles, Consumer<TowerFactory.Type> placeTower, Runnable placingCancelled,
            Runnable sellSelected) {
    }

    /** Where play stands, for what a key means. */
    KeyContext context(boolean levelSelectShowing, boolean questionOpen) {
        return KeyContext.of(levelSelectShowing, this.level(), questionOpen, this.engine.isPlacingTower())
                .withAiming(this.spells.aiming());
    }

    private KeyContext.Level level() {
        if (!this.lifecycle.isLevelLoaded()) {
            return KeyContext.Level.NONE;
        }
        return switch (this.engine.outcome()) {
            case PLAYING -> KeyContext.Level.PLAYING;
            case WON -> this.end.resultsCame().getAsBoolean() ? KeyContext.Level.WON : KeyContext.Level.ENDING;
            case LOST -> KeyContext.Level.LOST;
        };
    }

    /**
     * Runs what a key means.
     *
     * @param offerToDevPanel offers the key to the dev panel's shortcuts, and answers whether one took it
     * @return whether the key was used up
     */
    boolean run(KeyCommand command, BooleanSupplier offerToDevPanel) {
        return switch (command) {
            case KeyCommand.Act act -> this.run(act, offerToDevPanel);
            case KeyCommand.StartLevel(char key) -> this.level.startLevel().test(key);
            case KeyCommand.BuySingles(int tier) -> {
                this.shop.buySingles().accept(tier);
                yield true;
            }
            case KeyCommand.PlaceTower(TowerFactory.Type type) -> {
                this.shop.placeTower().accept(type);
                yield true;
            }
            case KeyCommand.SpellKey(int digit, Phase phase) -> {
                if (phase == Phase.PRESSED) {
                    this.spells.keyDown(digit);
                } else {
                    this.spells.keyUp(digit);
                }
                yield true;
            }
            case KeyCommand.Play(TickSpeed speed) -> {
                this.transport.playAt(speed);
                yield true;
            }
        };
    }

    private boolean run(KeyCommand.Act act, BooleanSupplier offerToDevPanel) {
        switch (act) {
            case PASS -> {
                return false;
            }
            case OFFER_TO_DEV_PANEL -> {
                return offerToDevPanel.getAsBoolean();
            }
            case SWALLOW -> {
            }
            case RETURN_TO_MENU -> this.level.ways().toMenu().run();
            case RESTART_WAVE -> this.level.ways().restartWave().run();
            case CANCEL_AIM -> this.spells.cancel();
            case CANCEL_PLACING -> {
                this.engine.cancelPlacing();
                this.shop.placingCancelled().run();
            }
            case PAUSE -> this.transport.pausePressed();
            case SKIP_ENDING -> this.end.skipToResults().run();
            case TOGGLE_RESULTS -> this.end.toggleResults().run();
            case RESTART_LEVEL -> this.level.ways().restartLevel().run();
            case SELL_SELECTED -> this.shop.sellSelected().run();
            case TOGGLE_DEV_PANEL -> this.dev.togglePanel().run();
            case TOGGLE_WAVE_PANEL -> this.dev.toggleWaves().run();
            case SHOW_DEV_CHIPS -> this.dev.revealChips().accept(true);
            case HIDE_DEV_CHIPS -> this.dev.revealChips().accept(false);
            case TOGGLE_SETTINGS -> this.level.switches().toggleSettings().run();
            case CYCLE_DAMAGE_NUMBERS -> this.level.switches().cycleDamageNumbers().run();
            case CYCLE_READOUTS -> this.level.switches().cycleReadouts().run();
            case TOGGLE_SOUND -> this.level.switches().toggleSound().run();
        }
        return true;
    }
}
