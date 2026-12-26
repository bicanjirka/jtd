package td.tower;

import td.stat.StatPart;
import td.stat.StatPreview;
import td.stat.StatUnit;
import td.term.TermText;
import td.tower.upgrade.Mechanic;
import td.tower.upgrade.OwnedMechanics;
import td.tower.upgrade.UpgradeBonus;
import td.tower.upgrade.UpgradeNode;
import td.world.GameWorld;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.function.Function;
import java.util.function.Supplier;

/**
 * What a node says to the player: its value rows, each bonus with the sheet row it would move on this tower, then
 * its own sentences and its mechanics' words at the tower's stats.
 */
final class NodeWording {

    private final UpgradeHolder owner;
    private final GameWorld world;
    private final TowerStatPublisher published;
    private final SheetRows rows;
    private final Supplier<OwnedMechanics<? extends Mechanic>> mechanics;

    NodeWording(UpgradeHolder owner, GameWorld world, TowerStatPublisher published, SheetRows rows,
                Supplier<OwnedMechanics<? extends Mechanic>> mechanics) {
        this.owner = owner;
        this.world = world;
        this.published = published;
        this.rows = rows;
        this.mechanics = mechanics;
    }

    NodeWords of(UpgradeNode node) {
        List<TermText> sentences = new ArrayList<>(node.effects().sentences());
        sentences.addAll(this.mechanics.get().catalogue().describe(node, this.published.stats()));
        return NodeWords.of(node.displayName(), this.previewed(node.effects().statRows(), node), sentences);
    }

    private boolean isHeld(UpgradeNode node) {
        return this.owner.upgradeTree().isHeld(node, this.owner.experience().tierXp(), this.owner.upgrades());
    }

    /**
     * Each of the tower's own bonuses with the row it moves, as its lasting stats have it now and would with
     * {@code node}, in place of the pick it switches from: the first row whose source is the bonus's stat. A node already held moves nothing, so its
     * bonuses carry no preview, except on a stat read as a multiple, whose bonus always says the total it comes to.
     */
    private List<UpgradeBonus> previewed(List<UpgradeBonus> bonuses, UpgradeNode node) {
        Function<TowerStat, List<StatPart>> noParts = _ -> List.of();
        TowerStats now = this.published.lasting(List.of());
        TowerStats with = this.owner.upgradeTree().switchFor(node, this.owner, this.world)
                .map(change -> this.published.lastingAt(change.kept()))
                .orElseGet(() -> this.published.lasting(this.isHeld(node) ? List.of() : List.of(node)));
        List<TowerStatLine> before = this.rows.at(now, now, noParts);
        List<TowerStatLine> after = this.rows.at(with, with, noParts);
        return bonuses.stream().map(bonus -> {
            if (bonus.given()) {
                return bonus;
            }
            if (bonus.stat().unit() == StatUnit.MULTIPLE) {
                // Its row may not show yet: a crit multiple waits on a crit chance.
                return bonus.withPreview(new StatPreview(now.value(bonus.stat()),
                        with.value(bonus.stat()), now.value(bonus.stat())));
            }
            Optional<TowerStatLine> was = before.stream().filter(row -> row.source() == bonus.stat()).findFirst();
            Optional<TowerStatLine> will = after.stream().filter(row -> row.source() == bonus.stat()).findFirst();
            UpgradeBonus placed = will.map(row -> bonus.withRow(row.stat())).orElse(bonus);
            return was.isPresent() && will.isPresent() && was.get().stat() == will.get().stat()
                    && was.get().current() != will.get().current()
                    ? placed.withPreview(new StatPreview(was.get().current(), will.get().current(),
                            was.get().breakdown().base()))
                    : placed;
        }).toList();
    }
}
