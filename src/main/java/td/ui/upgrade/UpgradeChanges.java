package td.ui.upgrade;

import td.tower.Tower;
import td.tower.upgrade.UpgradeNode;
import td.ui.render.InfoSheet;
import td.ui.sheet.ConfirmPopup;
import td.ui.sheet.TooltipLayer;
import td.util.ThreadConfined;
import td.world.GameWorld;

import java.awt.Component;
import java.awt.Rectangle;
import java.util.Optional;
import java.util.function.BooleanSupplier;

/**
 * Takes back what a tower owns, by a downgrade or a switch, and asks first, beside the node, whenever something is lost
 * by it. The list and the refund are worked out again when the question is confirmed.
 */
@ThreadConfined(value = ThreadConfined.Owner.EVENT_DISPATCH_THREAD)
final class UpgradeChanges {

    private final TooltipLayer layer;
    private final Component tree;
    private final BooleanSupplier levelEnded;
    private final Runnable onAnswered;

    private Optional<ConfirmPopup> question = Optional.empty();

    /**
     * @param layer      what a question opens on
     * @param tree       the component the nodes are on
     * @param levelEnded whether the level is over, when a question still open changes nothing
     * @param onAnswered runs after each change, and after a question confirmed too late to make one
     */
    UpgradeChanges(TooltipLayer layer, Component tree, BooleanSupplier levelEnded, Runnable onAnswered) {
        this.layer = layer;
        this.tree = tree;
        this.levelEnded = levelEnded;
        this.onAnswered = onAnswered;
    }

    /** Downgrades {@code node}, which stands at {@code at}; what all refunds in full is nothing to ask about. */
    void downgrade(UpgradeNode node, Tower tower, GameWorld world, Rectangle at) {
        switch (UpgradeHover.of(node, tower, world)) {
            case UpgradeHover.Downgrading downgrading when downgrading.refund().isFull() -> this.make(() -> tower.downgrade(node));
            case UpgradeHover.Downgrading downgrading -> this.ask(at,
                    UpgradeSheetText.downgradeConfirmation(downgrading, tower.upgradeTree()),
                    UpgradeSheetText.downgradeButton(downgrading), () -> tower.downgrade(node));
            case UpgradeHover.Buying buying -> {
            }
            case UpgradeHover.Switching switching -> {
            }
        }
    }

    /**
     * Switches to {@code member}, which stands at {@code at}. A switch that only swaps the clicked pick is nothing to
     * ask about; one that asks names what it carries and sells.
     */
    void switchTo(UpgradeNode member, Tower tower, GameWorld world, Rectangle at) {
        switch (UpgradeHover.of(member, tower, world)) {
            case UpgradeHover.Switching switching when !switching.change().asksFirst() -> this.make(() -> tower.switchTo(member));
            case UpgradeHover.Switching switching -> this.ask(at, UpgradeSheetText.switchConfirmation(switching),
                    UpgradeSheetText.switchButton(switching), () -> tower.switchTo(member));
            case UpgradeHover.Buying buying -> {
            }
            case UpgradeHover.Downgrading downgrading -> {
            }
        }
    }

    /** Takes back a question still open, as its Cancel would. */
    void cancelQuestion() {
        this.question.ifPresent(ConfirmPopup::cancel);
    }

    private void ask(Rectangle at, InfoSheet sheet, String confirm, Runnable change) {
        this.cancelQuestion();
        this.question = Optional.of(this.layer.ask(this.tree, at, sheet, confirm, () -> this.make(change)));
    }

    private void make(Runnable change) {
        if (!this.levelEnded.getAsBoolean()) {
            change.run();
        }
        this.onAnswered.run();
    }
}
