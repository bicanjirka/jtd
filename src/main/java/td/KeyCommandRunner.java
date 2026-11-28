package td;

import td.tower.TowerFactory;
import td.util.ThreadConfined;
import td.util.TickSpeed;

import java.util.function.BooleanSupplier;

/**
 * Runs what a key means: the transport's and the engine's commands itself, the rest on the screen through the two
 * faces it is handed. Where play stands, for what a key means, is its {@link #context} too.
 */
@ThreadConfined(value = ThreadConfined.Owner.EVENT_DISPATCH_THREAD)
final class KeyCommandRunner {

    private final GameEngine engine;
    private final LevelLifecycle lifecycle;
    private final TransportControl transport;
    private final LevelKeys level;
    private final ShopKeys shop;

    KeyCommandRunner(GameEngine engine, LevelLifecycle lifecycle, TransportControl transport, LevelKeys level,
            ShopKeys shop) {
        this.engine = engine;
        this.lifecycle = lifecycle;
        this.transport = transport;
        this.level = level;
        this.shop = shop;
    }

    /** What a key asks of the menu and of the level around play. */
    interface LevelKeys {

        /** @return whether a level card answered the key */
        boolean startLevel(char key);

        void returnToMenu();

        void restartWave();

        void toggleDevPanel();

        void revealDevChips(boolean revealed);
    }

    /** What a key asks of the shop and the selection. */
    interface ShopKeys {

        void buySingles(int tier);

        void placeTower(TowerFactory.Type type);

        /** Placing was cancelled: the shop and the selection let go of it. */
        void placingCancelled();

        void sellSelected();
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
            case KeyCommand.StartLevel(char key) -> this.level.startLevel(key);
            case KeyCommand.BuySingles(int tier) -> {
                this.shop.buySingles(tier);
                yield true;
            }
            case KeyCommand.PlaceTower(TowerFactory.Type type) -> {
                this.shop.placeTower(type);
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
            case RETURN_TO_MENU -> this.level.returnToMenu();
            case RESTART_WAVE -> this.level.restartWave();
            case CANCEL_PLACING -> {
                this.engine.cancelPlacing();
                this.shop.placingCancelled();
            }
            case PAUSE -> this.transport.pausePressed();
            case SELL_SELECTED -> this.shop.sellSelected();
            case TOGGLE_DEV_PANEL -> this.level.toggleDevPanel();
            case SHOW_DEV_CHIPS -> this.level.revealDevChips(true);
            case HIDE_DEV_CHIPS -> this.level.revealDevChips(false);
        }
        return true;
    }
}
