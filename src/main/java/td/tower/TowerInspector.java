package td.tower;

import td.stat.StatModifiers;
import td.term.Term;
import td.term.TermText;
import td.tower.upgrade.TierStanding;
import td.tower.upgrade.UpgradeDecision;
import td.tower.upgrade.UpgradeLine;
import td.tower.upgrade.UpgradeNode;
import td.tower.upgrade.UpgradeState;
import td.wave.WaveAnnouncer;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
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
    private final AppliedEffects applied;
    private final SheetRows rows;
    private final TowerStatParts parts;
    private final TowerExperience experience;
    private final TowerAccounting accounting;
    private final WaveAnnouncer waves;

    private final KeptAnswer<Held, OwnedSheet> owned = KeptAnswer.by(Held::sameAs);
    private final Function<Held, OwnedSheet> sheetOf = OwnedSheet::new;
    private final Function<TowerStats, List<TermText>> sayAt = this::saidAt;

    TowerInspector(TowerFactory.Type type, InspectedStats stats, InspectedUpgrades upgrades,
                   TowerSheetContent content, AppliedEffects applied, SheetRows rows, TowerStatParts parts, TowerExperience experience,
                   TowerAccounting accounting, WaveAnnouncer waves) {
        this.type = type;
        this.stats = stats;
        this.upgrades = upgrades;
        this.content = content;
        this.applied = applied;
        this.rows = rows;
        this.parts = parts;
        this.experience = experience;
        this.accounting = accounting;
        this.waves = waves;
    }

    /** The tower called {@code name}, bought for {@code price}, with its account as the last hit left it. */
    TowerInspection inspect(String name, int price) {
        TowerAccount account = this.accounting.now();
        InspectionCache cached = this.cachedForUpgrades();
        TowerStats now = this.stats.stats();
        StatModifiers<TowerStat> jam = TowerStatParts.jamOf(now);
        List<TowerStatLine> lines = new ArrayList<>(this.rows.at(now, this.stats.built(), stat -> this.parts.of(stat, jam)));
        account.pointsPerSecondIn(this.waves.started()).ifPresent(rate -> lines.add(
                TowerStatLine.fixed(TowerStatRow.WAVE_DPS, TowerStat.DAMAGE, (float) rate)));
        int auras = this.parts.givers();
        SheetHeading heading = this.content.heading();
        return TowerInspection.of(this.type, price, lines)
                .withGives(heading.gives())
                .withName(name)
                .withDescription(heading.description())
                .withFeats(new TowerFeats(account.kills(), account.damageDealt(), account.bests()))
                .withTiers(TierStanding.of(this.upgrades.upgradeTree(), this.experience.xp()))
                .withUpgrades(this.upgrades.upgrades())
                .withDisruption(now.disruption())
                .withAuras(auras)
                .withLines(cached.lines())
                .withTargeting(heading.targeting())
                .withApplies(cached.applies())
                .withWords(cached.words())
                .withShop(new ShopTerms(cached.free(), heading.toBuy(), heading.spells()));
    }

    /** Every effect the tower puts on enemies or gives towers, as its sheet lists them. */
    List<AppliedEffect> applies() {
        return this.cachedForUpgrades().applies();
    }

    /**
     * What changes only when an upgrade is bought, a tier opens or what its mechanics say at the stats now, rebuilt only then: stats
     * move often, mostly in ways no mechanic's words quote.
     */
    private InspectionCache cachedForUpgrades() {
        OwnedSheet sheet = this.owned.get(new Held(this.upgrades.upgrades(),
                this.upgrades.upgradeTree().tiersHeld(this.experience.tierXp())), this.sheetOf);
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

    /** What decides which nodes a tower holds: what it bought, replaced whole at every change, and the tiers it earned. */
    private record Held(UpgradeState bought, int tiers) {

        private boolean sameAs(Held other) {
            return this.bought == other.bought && this.tiers == other.tiers;
        }
    }

    /**
     * What is kept for one set of held nodes: what its mechanics said at the stats last seen, and the sheet's parts
     * that only those words and the nodes change.
     */
    private final class OwnedSheet {

        private final KeptAnswer<TowerStats, List<TermText>> said = KeptAnswer.by(
                (kept, asked) -> kept.values().sameValuesAs(asked.values()));
        private final KeptAnswer<List<TermText>, InspectionCache> content = KeptAnswer.byEquality();
        private final Function<List<TermText>, InspectionCache> build;

        private OwnedSheet(Held held) {
            this.build = _ -> new InspectionCache(TowerInspector.this.upgrades.upgradeTree().lines(held.bought()),
                    TowerInspector.this.applied.now(), TowerInspector.this.wordsOfOwned(),
                    TowerInspector.this.applied.free());
        }
    }

    private record InspectionCache(List<UpgradeLine> lines, List<AppliedEffect> applies, Map<String, NodeWords> words,
                                   List<Term> free) {
    }
}
