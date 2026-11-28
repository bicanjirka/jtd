package td.tower;

import td.stat.DisruptionPenalty;
import td.stat.StatModifier;
import td.stat.StatModifiers;
import td.stat.StatPart;
import td.term.Term;
import td.term.TermText;
import td.tower.upgrade.UpgradeNode;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * What changes each of a tower's stats now, by kind of source: its nodes, its statuses, its focus, the towers that
 * give it something and the jam.
 */
final class TowerStatParts {

    private final InspectedStats stats;
    private final InspectedUpgrades upgrades;
    private final TowerRoster towers;

    TowerStatParts(InspectedStats stats, InspectedUpgrades upgrades, TowerRoster towers) {
        this.stats = stats;
        this.upgrades = upgrades;
        this.towers = towers;
    }

    /**
     * Each kind of source that changes {@code stat} now, once with how many of it there are: every held node, every
     * held status, its focus, what the towers around it give, and {@code jam}.
     */
    List<StatPart> of(TowerStat stat, StatModifiers<TowerStat> jam) {
        List<StatPart> parts = new ArrayList<>();
        for (UpgradeNode node : this.upgrades.heldNodes()) {
            StatModifier modifier = node.effects().modifiers().get(stat);
            if (!modifier.equals(StatModifier.none())) {
                parts.add(new StatPart(TermText.of(node.displayName()), 1, stat, modifier));
            }
        }
        Map<Term, List<TowerStatus>> byTerm = new LinkedHashMap<>();
        this.stats.heldStatuses().forEach(status -> byTerm.computeIfAbsent(status.term(), t -> new ArrayList<>())
                .add(status));
        byTerm.forEach((term, held) -> {
            StatModifier modifier = held.stream().map(status -> status.modifiers().get(stat))
                    .reduce(StatModifier.none(), StatModifier::plus);
            if (!modifier.equals(StatModifier.none())) {
                parts.add(new StatPart(TermText.of(term), held.size(), stat, modifier));
            }
        });
        this.stats.focusPart(stat).ifPresent(parts::add);
        StatModifier received = this.stats.stats().received().get(stat);
        if (!received.equals(StatModifier.none())) {
            int givers = (int) this.towers.all().stream()
                    .filter(other -> !this.stats.givenBy(other).get(stat).equals(StatModifier.none())).count();
            parts.add(new StatPart(TermText.of(TowerTerm.LIT), Math.max(1, givers), stat, received));
        }
        StatModifier jammed = jam.get(stat);
        if (!jammed.equals(StatModifier.none())) {
            parts.add(new StatPart(TermText.of(TowerTerm.JAMMED), 1, stat, jammed));
        }
        return parts;
    }

    /** How many towers give it anything now. */
    int givers() {
        return (int) this.towers.all().stream().filter(other -> !this.stats.givenBy(other).isNone()).count();
    }

    /** The jam as it reaches a tower at {@code stats}: the enemy's penalty times what its disruption taken lets through. */
    static StatModifiers<TowerStat> jamOf(TowerStats stats) {
        DisruptionPenalty jam = stats.disruption();
        float taken = stats.value(TowerStat.DISRUPTION_TAKEN);
        StatModifiers<TowerStat> changes = StatModifiers.none();
        if (jam.attackSpeed() != 0f) {
            changes = changes.plus(TowerModifiers.attackSpeed(-jam.attackSpeed() * taken));
        }
        if (jam.rangeCells() != 0f) {
            changes = changes.plus(TowerModifiers.range(-jam.rangeCells() * taken));
        }
        return changes;
    }
}
