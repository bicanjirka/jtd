package td.tower;

import td.stat.StatModifiers;
import td.term.Term;
import td.term.TermText;
import td.tower.proc.Proc;
import td.tower.proc.ProcPayload;
import td.tower.upgrade.Mechanic;
import td.tower.upgrade.UpgradeDecision;
import td.tower.upgrade.UpgradeLine;
import td.tower.upgrade.UpgradeNode;
import td.tower.upgrade.UpgradeState;
import td.wave.WaveAnnouncer;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.function.Function;

/**
 * A tower as its info pane shows it, worked out from what the tower publishes and what its kind says of itself; what
 * changes only with its upgrades is kept until they, or what its mechanics say at its stats, change.
 */
final class TowerInspector {

    private final TowerFactory.Type type;
    private final InspectedStats stats;
    private final InspectedUpgrades upgrades;
    private final TowerSheetContent content;
    private final SheetRows rows;
    private final TowerStatParts parts;
    private final TowerExperience experience;
    private final WaveAnnouncer waves;

    private final KeptAnswer<UpgradeState, OwnedSheet> owned = KeptAnswer.byIdentity();
    private final Function<UpgradeState, OwnedSheet> sheetOf = OwnedSheet::new;
    private final Function<TowerStats, List<TermText>> sayAt = this::saidAt;

    TowerInspector(TowerFactory.Type type, InspectedStats stats, InspectedUpgrades upgrades,
                   TowerSheetContent content, SheetRows rows, TowerStatParts parts, TowerExperience experience,
                   WaveAnnouncer waves) {
        this.type = type;
        this.stats = stats;
        this.upgrades = upgrades;
        this.content = content;
        this.rows = rows;
        this.parts = parts;
        this.experience = experience;
        this.waves = waves;
    }

    /** The tower called {@code name}, bought for {@code price}, with its kills, damage landed and this wave's damage. */
    TowerInspection inspect(String name, int price, int kills, long damageDealt, WaveDamageTally waveDamage) {
        InspectionCache cached = this.cachedForUpgrades();
        TowerStats now = this.stats.stats();
        StatModifiers<TowerStat> jam = TowerStatParts.jamOf(now);
        List<TowerStatLine> lines = new ArrayList<>(this.rows.at(now, stat -> this.parts.of(stat, jam)));
        waveDamage.pointsPerSecondIn(this.waves.started()).ifPresent(rate -> lines.add(
                TowerStatLine.fixed(TowerStatRow.WAVE_DPS, TowerStat.DAMAGE, (float) rate)));
        int auras = this.parts.givers();
        SheetHeading heading = this.content.heading();
        return TowerInspection.of(this.type, price, lines)
                .withGives(heading.gives())
                .withName(name)
                .withDescription(heading.description())
                .withRecord(kills, damageDealt)
                .withXp(this.experience.xp())
                .withUpgrades(this.upgrades.upgrades())
                .withDisruption(now.disruption())
                .withAuras(auras)
                .withLines(cached.lines())
                .withTargeting(heading.targeting())
                .withApplies(cached.applies())
                .withWords(cached.words());
    }

    /**
     * Every effect the tower puts on enemies or gives towers, first its own, then each held node's procs and
     * mechanics in purchase order.
     */
    List<AppliedEffect> applies() {
        Map<Term, List<AppliedEffect.Source>> byTerm = new LinkedHashMap<>();
        for (AppliedEffect own : this.content.baseApplies()) {
            byTerm.computeIfAbsent(own.term(), term -> new ArrayList<>()).addAll(own.sources());
        }
        TowerStats now = this.stats.stats();
        for (UpgradeNode node : this.upgrades.heldNodes()) {
            for (Proc proc : node.effects().procs()) {
                appliedBy(proc.payload()).ifPresent(term -> byTerm.computeIfAbsent(term, t -> new ArrayList<>())
                        .add(new AppliedEffect.Source(node.displayName(), proc.describe())));
            }
            for (Mechanic mechanic : this.upgrades.mechanics().catalogue().mechanicsOf(node)) {
                for (Term term : mechanic.applies()) {
                    byTerm.computeIfAbsent(term, t -> new ArrayList<>())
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

    /**
     * What changes only when an upgrade is bought or what its mechanics say at the stats now, rebuilt only then: stats
     * move often, mostly in ways no mechanic's words quote.
     */
    private InspectionCache cachedForUpgrades() {
        OwnedSheet sheet = this.owned.get(this.upgrades.upgrades(), this.sheetOf);
        return sheet.content.get(sheet.said.get(this.stats.stats(), this.sayAt), sheet.build);
    }

    /** What every mechanic it holds says at {@code now}. */
    private List<TermText> saidAt(TowerStats now) {
        return this.upgrades.mechanics().all().stream().map(mechanic -> mechanic.describe(now)).toList();
    }

    /** What each owned node says, with the nodes it was chosen over. */
    private Map<String, NodeWords> wordsOfOwned() {
        UpgradeState owned = this.upgrades.upgrades();
        Map<String, List<String>> passedOver = new LinkedHashMap<>();
        for (UpgradeDecision decision : this.upgrades.upgradeTree().decisions(owned)) {
            passedOver.put(decision.chosen().id(), decision.passedOver().stream().map(UpgradeNode::displayName).toList());
        }
        Map<String, NodeWords> words = new LinkedHashMap<>();
        for (UpgradeNode node : owned.owned()) {
            words.put(node.id(),
                    this.upgrades.wordsOf(node).withChosenOver(passedOver.getOrDefault(node.id(), List.of())));
        }
        return words;
    }

    /**
     * What is kept for one set of owned nodes: what its mechanics said at the stats last seen, and the sheet's parts
     * that only those words and the nodes change.
     */
    private final class OwnedSheet {

        private final KeptAnswer<TowerStats, List<TermText>> said = KeptAnswer.by(
                (kept, asked) -> kept.values().sameValuesAs(asked.values()));
        private final KeptAnswer<List<TermText>, InspectionCache> content = KeptAnswer.byEquality();
        private final Function<List<TermText>, InspectionCache> build;

        private OwnedSheet(UpgradeState state) {
            this.build = _ -> new InspectionCache(TowerInspector.this.upgrades.upgradeTree().lines(state),
                    TowerInspector.this.applies(), TowerInspector.this.wordsOfOwned());
        }
    }

    private record InspectionCache(List<UpgradeLine> lines, List<AppliedEffect> applies, Map<String, NodeWords> words) {
    }
}
