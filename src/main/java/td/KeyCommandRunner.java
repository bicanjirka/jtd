package td;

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

    KeyCommandRunner(GameEngine engine, LevelLifecycle lifecycle, TransportControl transport, LevelKeys level,
            DevKeys dev, ShopKeys shop) {
        this.engine = engine;
        this.lifecycle = lifecycle;
        this.transport = transport;
        this.level = level;
        this.dev = dev;
        this.shop = shop;
    }

    /**
     * What a key asks of the menu and of the level around play.
     *
     * @param startLevel starts the level a card's key names, and answers whether one did
     * @param switches   what the keys of the header's switches do
     */
    record LevelKeys(Predicate<Character> startLevel, Runnable returnToMenu, Runnable restartWave,
            SwitchKeys switches) {
    }

    /**
     * What a key asks of the header's switches.
     *
     * @param cycleDamageNumbers switches the damage numbers to the next of Off, Auto and All
     * @param cycleReadouts      switches the board readouts to their next mode
     */
    record SwitchKeys(Runnable cycleDamageNumbers, Runnable cycleReadouts) {
    }

    /** What a key asks of the dev panel: opening or closing it, and showing its key chips or not. */
    record DevKeys(Runnable togglePanel, Consumer<Boolean> revealChips) {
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
        KeyContext.Level now = KeyContext.Level.NONE;
        if (this.lifecycle.isLevelLoaded()) {
            now = this.engine.outcome().isOver() ? KeyContext.Level.OVER : KeyContext.Level.PLAYING;
        }
        return new KeyContext(levelSelectShowing, now, questionOpen, this.engine.isPlacingTower());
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
            case RETURN_TO_MENU -> this.level.returnToMenu().run();
            case RESTART_WAVE -> this.level.restartWave().run();
            case CANCEL_PLACING -> {
                this.engine.cancelPlacing();
                this.shop.placingCancelled().run();
            }
            case PAUSE -> this.transport.pausePressed();
            case SELL_SELECTED -> this.shop.sellSelected().run();
            case TOGGLE_DEV_PANEL -> this.dev.togglePanel().run();
            case SHOW_DEV_CHIPS -> this.dev.revealChips().accept(true);
            case HIDE_DEV_CHIPS -> this.dev.revealChips().accept(false);
            case CYCLE_DAMAGE_NUMBERS -> this.level.switches().cycleDamageNumbers().run();
            case CYCLE_READOUTS -> this.level.switches().cycleReadouts().run();
        }
        return true;
    }
}
