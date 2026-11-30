package td.tower;

import td.term.Term;
import td.tower.proc.Proc;
import td.tower.proc.ProcPayload;
import td.tower.upgrade.Mechanic;
import td.tower.upgrade.UpgradeNode;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

/** Every effect a tower puts on enemies or gives towers, each with what applies it. */
final class AppliedEffects {

    private final InspectedStats stats;
    private final InspectedUpgrades upgrades;
    private final TowerSheetContent content;

    AppliedEffects(InspectedStats stats, InspectedUpgrades upgrades, TowerSheetContent content) {
        this.stats = stats;
        this.upgrades = upgrades;
        this.content = content;
    }

    /** First the tower's own, then each held node's procs and mechanics in purchase order. */
    List<AppliedEffect> now() {
        Map<Term, List<AppliedEffect.Source>> byTerm = new LinkedHashMap<>();
        for (AppliedEffect own : this.content.baseApplies()) {
            byTerm.computeIfAbsent(own.term(), _ -> new ArrayList<>()).addAll(own.sources());
        }
        TowerStats now = this.stats.stats();
        for (UpgradeNode node : this.upgrades.heldNodes()) {
            for (Proc proc : node.effects().procs()) {
                appliedBy(proc.payload()).ifPresent(term -> byTerm.computeIfAbsent(term, _ -> new ArrayList<>())
                        .add(new AppliedEffect.Source(node.displayName(), proc.describe())));
            }
            for (Mechanic mechanic : this.upgrades.mechanics().catalogue().mechanicsOf(node)) {
                // A set has no order of its own; the sheet lists them the same way every run.
                for (Term term : mechanic.applies().stream().sorted(Comparator.comparing(Term::key)).toList()) {
                    byTerm.computeIfAbsent(term, _ -> new ArrayList<>())
                            .add(new AppliedEffect.Source(node.displayName(), mechanic.describe(now)));
                }
            }
        }
        return byTerm.entrySet().stream().map(e -> new AppliedEffect(e.getKey(), e.getValue())).toList();
    }

    private static Optional<Term> appliedBy(ProcPayload payload) {
        return switch (payload) {
            case ProcPayload.ApplyStacks stacks -> Optional.of(stacks.debuff().kind());
            case ProcPayload.GrantStatus _, ProcPayload.Dispel _, ProcPayload.BreakShield _ -> Optional.empty();
        };
    }
}
