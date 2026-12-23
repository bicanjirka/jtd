package td.tower;

import td.stat.StatBreakdown;
import td.stat.StatModifiers;
import td.term.Side;
import td.term.TermNumbers;
import td.term.TermText;
import td.tower.proc.Proc;
import td.tower.upgrade.UpgradeNode;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.function.Function;

/** The live part of a tower's sheet: every buff and debuff it carries now, and how far its counting nodes are. */
final class LiveSheet {

    private final InspectedStats stats;
    private final InspectedUpgrades upgrades;
    private final TowerSheetContent content;
    private final SheetRows rows;
    private final TowerStatParts parts;
    private final Function<TowerStat, StatBreakdown> live = this::liveBreakdown;

    LiveSheet(InspectedStats stats, InspectedUpgrades upgrades, TowerSheetContent content, SheetRows rows,
              TowerStatParts parts) {
        this.stats = stats;
        this.upgrades = upgrades;
        this.content = content;
        this.rows = rows;
        this.parts = parts;
    }

    /**
     * What it carries now and how far its counting nodes are, {@code shotsBegun} attacks begun, with its fight's own
     * read once.
     */
    FightReadout readout(List<TowerBuffState> held, List<Proc> procs, int shotsBegun) {
        FightReadout own = this.content.readout(this.live);
        return new FightReadout(this.conditions(held, procs, shotsBegun, own.conditions()),
                this.progress(shotsBegun, own.progress()), own.counts());
    }

    /**
     * Every buff and debuff it carries now, buffs first: {@code held}, the status a counted proc in {@code procs} grants
     * on the attack after the {@code shotsBegun} begun, its fight's {@code own}, what lights it and the jam.
     */
    private List<TowerBuffState> conditions(List<TowerBuffState> held, List<Proc> procs, int shotsBegun,
                                            List<TowerBuffState> own) {
        List<TowerBuffState> all = new ArrayList<>(held);
        for (Proc proc : procs) {
            int every = proc.trigger().shotInterval();
            Optional<TowerStatus> granted = proc.payload().grantedStatus();
            if (every > 0 && granted.isPresent() && (shotsBegun + 1) % every == 0) {
                all.add(TowerBuffState.of(granted.get().term(), granted.get().describe()));
            }
        }
        all.addAll(own);
        this.receivedCondition().ifPresent(all::add);
        this.jammedCondition().ifPresent(all::add);
        List<TowerBuffState> sorted = new ArrayList<>(all.stream().filter(s -> s.side() == Side.BUFF).toList());
        sorted.addAll(all.stream().filter(s -> s.side() == Side.DEBUFF).toList());
        return sorted;
    }

    /**
     * How far it is toward each count's next go, {@code shotsBegun} attacks begun, then its {@code own}. Nodes that count to
     * the same number count together, as the last of them.
     */
    private List<NodeProgress> progress(int shotsBegun, List<NodeProgress> own) {
        Map<Integer, NodeProgress> shots = new LinkedHashMap<>();
        for (UpgradeNode node : this.upgrades.heldNodes()) {
            for (Proc proc : node.effects().procs()) {
                int every = proc.trigger().shotInterval();
                if (every > 0) {
                    shots.put(every, new NodeProgress(node.id(), shotsBegun % every, every));
                }
            }
        }
        List<NodeProgress> all = new ArrayList<>(shots.values());
        all.addAll(own);
        return all;
    }

    /** {@code stat} as its row would read now, with what changed it. */
    private StatBreakdown liveBreakdown(TowerStat stat) {
        TowerStats now = this.stats.stats();
        StatModifiers<TowerStat> jam = TowerStatParts.jamOf(now);
        return this.rows.row(stat, now, changed -> this.parts.of(changed, jam)).breakdown();
    }

    private Optional<TowerBuffState> receivedCondition() {
        int givers = this.parts.givers();
        if (givers == 0) {
            return Optional.empty();
        }
        TowerBuffState state = TowerBuffState.of(TowerTerm.LIT, TowerTerm.LIT.describe())
                .withChanges(this.stats.stats().received());
        return Optional.of(givers > 1 ? state.withStacks(givers) : state);
    }

    /** The jam as it reaches the tower: the enemy's penalty times what its disruption taken lets through. */
    private Optional<TowerBuffState> jammedCondition() {
        TowerStats now = this.stats.stats();
        if (now.disruption().isNone()) {
            return Optional.empty();
        }
        TermText blinded = now.missChance() > 0f
                ? TermText.of(TermNumbers.percent(now.missChance()) + " of its hits miss")
                : TowerTerm.JAMMED.describe();
        return Optional.of(TowerBuffState.of(TowerTerm.JAMMED, blinded).withChanges(TowerStatParts.jamOf(now)));
    }
}
