package td.tower.sniper;

import td.stat.StatModifier;
import td.term.TermText;
import td.tower.HeldCount;
import td.tower.NodeWords;
import td.tower.TowerBuffState;
import td.tower.TowerStat;
import td.tower.TowerStatPublisher;
import td.tower.TowerTerm;
import td.tower.proc.HitAdjustment;
import td.tower.proc.HitBonus;
import td.tower.upgrade.UpgradeNode;
import td.tower.upgrade.UpgradeState;
import td.tower.upgrade.UpgradeTree;
import td.util.ThreadConfined;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

/**
 * The Sniper's Steady Aim: the focus its shots build and lose, held in its published stats, and what a stack of it
 * gives. The focus is fight state, which {@link #endFight()} replaces whole.
 */
@ThreadConfined(value = ThreadConfined.Owner.GAME_LOOP)
final class SteadyAim {

    private final TowerStatPublisher published;
    private final UpgradeTree tree;
    private AimFocus focus = new AimFocus();

    SteadyAim(TowerStatPublisher published, UpgradeTree tree) {
        this.published = published;
        this.tree = tree;
    }

    /** Whether {@code bonus} grows with every stack of Steady Aim. */
    static boolean growsWith(HitBonus bonus) {
        return bonus.scaling().focusCounter().equals(Optional.of(TowerTerm.STEADY_AIM));
    }

    /** One tick passes, and the stats hold the stacks it leaves. */
    void advance() {
        this.focus.advance();
        this.published.holdFocus(this.stacks());
    }

    /** Locks in the focus of one shot, which is fired under the stacks it returns; the stats hold the stacks it built. */
    int lock() {
        int stacks = this.focus.lock(this.cap(), this.perShot());
        this.published.holdFocus(this.stacks());
        return stacks;
    }

    /** A wave's end: no focus, and the stats hold none. */
    void endFight() {
        this.focus = new AimFocus();
        this.published.holdFocus(0);
    }

    /** How many stacks the next shot has, whichever enemy it hits. */
    int stacks() {
        return Math.min(this.cap(), this.focus.stacks());
    }

    /** How far the stack that fades next is through its wait, 0 to 1. */
    float fadeShare() {
        return this.focus.fadeShare();
    }

    /**
     * Whether its focus is full and a hit bonus beyond the one that comes with the focus grows with every stack of it.
     */
    boolean keenAtFullFocus() {
        return this.focus.stacks() >= this.cap()
                && this.published.upgrades().hitBonuses().stream().filter(SteadyAim::growsWith).count() > 1;
    }

    /**
     * Its stacks in their places, with what a stack gives and how long until the next fades; none while it can hold
     * none, so a Sniper without the focus shows no count.
     */
    Optional<HeldCount> count() {
        int cap = this.cap();
        if (cap <= 0) {
            return Optional.empty();
        }
        int stacks = this.stacks();
        List<TermText> parts = new ArrayList<>(this.published.upgrades().hitBonuses().stream()
                .filter(SteadyAim::growsWith)
                .map(bonus -> bonus.adjustment().describe())
                .toList());
        parts.add(TermText.of("up to " + cap + " stacks"));
        TowerBuffState state = TowerBuffState.of(TowerTerm.STEADY_AIM, TermText.join("; ", parts)).withStacks(stacks);
        return Optional.of(HeldCount.stacks(stacks > 0
                ? state.withClock(this.focus.ticksUntilFade(), AimFocus.STACK_TICKS) : state, stacks, cap));
    }

    /**
     * A node that deepens Steady Aim also says what a stack of it then gives in all and how many it holds, the line's
     * whole rhythm rather than the node's own share of it. The node that starts the focus says it in its own words.
     */
    NodeWords wordsOf(UpgradeNode node, NodeWords words) {
        boolean deepens = node.effects().hitBonuses().stream().anyMatch(SteadyAim::growsWith)
                || !node.effects().modifiers().get(TowerStat.AIM_STACKS).equals(StatModifier.none());
        boolean starts = !node.effects().modifiers().get(TowerStat.AIM_STACKS_PER_SHOT).equals(StatModifier.none());
        if (starts || !deepens) {
            return words;
        }
        List<UpgradeNode> with = this.tree.pathTo(node);
        UpgradeState owned = this.published.upgrades();
        for (UpgradeNode added : with) {
            owned = owned.owned().contains(added) ? owned : owned.with(added);
        }
        HitAdjustment perStack = owned.hitBonuses().stream()
                .filter(SteadyAim::growsWith).map(HitBonus::adjustment)
                .reduce(HitAdjustment.none(), HitAdjustment::plus);
        int cap = Math.round(this.published.lasting(with).value(TowerStat.AIM_STACKS));
        return words.withTotals(List.of(TermText.of(TowerTerm.STEADY_AIM).plus(" with it: ")
                .plus(perStack.describe()).plus(" per stack, up to " + cap + " stacks")));
    }

    private int cap() {
        return Math.round(this.published.stats().value(TowerStat.AIM_STACKS));
    }

    private int perShot() {
        return Math.round(this.published.stats().value(TowerStat.AIM_STACKS_PER_SHOT));
    }
}
