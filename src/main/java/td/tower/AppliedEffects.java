package td.tower;

import td.term.Term;
import td.tower.proc.Proc;
import td.tower.proc.ProcPayload;
import td.tower.upgrade.MechanicWords;
import td.tower.upgrade.UpgradeNode;
import td.tower.upgrade.UpgradeTree;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;

/** Every effect a tower puts on enemies or gives towers, each with what applies it; and what its tiers give free. */
final class AppliedEffects {

    private final InspectedStats stats;
    private final InspectedUpgrades upgrades;

    AppliedEffects(InspectedStats stats, InspectedUpgrades upgrades) {
        this.stats = stats;
        this.upgrades = upgrades;
    }

    /** Each held node's procs and mechanics: its tiers' own nodes first, then the bought ones in purchase order. */
    List<AppliedEffect> now() {
        Map<Term, List<AppliedEffect.Source>> byTerm = new LinkedHashMap<>();
        TowerStats now = this.stats.stats();
        for (UpgradeNode node : this.upgrades.heldNodes()) {
            for (Proc proc : node.effects().procs()) {
                appliedBy(proc.payload()).ifPresent(term -> byTerm.computeIfAbsent(term, _ -> new ArrayList<>())
                        .add(new AppliedEffect.Source(node.displayName(), proc.describe())));
            }
            for (MechanicWords mechanic : this.upgrades.mechanics().catalogue().mechanicsOf(node)) {
                // A set has no order of its own; the sheet lists them the same way every run.
                for (Term term : mechanic.applies().stream().sorted(Comparator.comparing(Term::key)).toList()) {
                    byTerm.computeIfAbsent(term, _ -> new ArrayList<>())
                            .add(new AppliedEffect.Source(node.displayName(), mechanic.describe(now)));
                }
            }
        }
        return byTerm.entrySet().stream().map(e -> new AppliedEffect(e.getKey(), e.getValue())).toList();
    }

    /**
     * What the tree's own nodes of every tier give, earned or not, tier by tier and each term once: of each piece of a
     * node, the term it is about (the counter a hit bonus reads, the first term a mechanic's words name), then what it
     * applies.
     */
    List<Term> free() {
        UpgradeTree tree = this.upgrades.upgradeTree();
        Set<Term> given = new LinkedHashSet<>();
        for (int tier = 0; tier < tree.tiers().size(); tier++) {
            tree.tierNodeOf(tier).ifPresent(node -> given.addAll(this.givenBy(node)));
        }
        return List.copyOf(given);
    }

    private List<Term> givenBy(UpgradeNode node) {
        List<Term> given = new ArrayList<>();
        node.effects().hitBonuses().forEach(bonus -> bonus.scaling().focusCounter().ifPresent(given::add));
        node.effects().procs().forEach(proc -> appliedBy(proc.payload()).ifPresent(given::add));
        for (MechanicWords mechanic : this.upgrades.mechanics().catalogue().mechanicsOf(node)) {
            mechanic.describe().mentions().stream().findFirst().ifPresent(given::add);
            given.addAll(mechanic.applies().stream().sorted(Comparator.comparing(Term::key)).toList());
        }
        return given;
    }

    private static Optional<Term> appliedBy(ProcPayload payload) {
        return switch (payload) {
            case ProcPayload.ApplyStacks stacks -> Optional.of(stacks.debuff().kind());
            case ProcPayload.GrantStatus _, ProcPayload.Dispel _, ProcPayload.BreakShield _ -> Optional.empty();
        };
    }
}
