package td.tower.beacon;

import td.effect.EffectKind;
import td.stat.StatBreakdown;
import td.stat.StatModifiers;
import td.stat.StatPart;
import td.term.TermNumbers;
import td.term.TermText;
import td.tower.AppliedEffect;
import td.tower.AttackRows;
import td.tower.FightReadout;
import td.tower.SheetHeading;
import td.tower.TowerSheetContent;
import td.tower.TowerStat;
import td.tower.TowerStatLine;
import td.tower.TowerStatPublisher;
import td.tower.TowerStats;
import td.tower.TowerTerm;
import td.util.TickRate;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.function.Function;

/** What a Beacon's sheet says of it: what it is for, and what its light puts on the enemies and towers in it. */
final class BeaconSheet implements TowerSheetContent {

    /** What a Beacon is for; it aims at no one, and what it gives follows its light. */
    private static final SheetHeading HEADING = SheetHeading.of("Never attacks. Its light reaches the towers in it, but "
            + "they gain nothing and the hidden stay hidden until its Lantern is bought, which shows the hidden and "
            + "shields those towers from jam; a Beacon never lights another Beacon, and lights that overlap stack.", "");

    private final String name;
    private final TowerStatPublisher published;
    private final BeaconLight light;

    /** The sheet of the Beacon called {@code name}, whose light is {@code light}. */
    BeaconSheet(String name, TowerStatPublisher published, BeaconLight light) {
        this.name = name;
        this.published = published;
        this.light = light;
    }

    @Override
    public SheetHeading heading() {
        return HEADING.withGives(this.light.given());
    }

    /**
     * What it applies with its light as its mechanics make it: a reveal that lasts a while once out of it, and Lit,
     * which hands a tower what the light gives.
     */
    @Override
    public List<AppliedEffect> baseApplies() {
        return applies(this.light.spec(), this.name, this.published.stats(), this.light.given());
    }

    private static List<AppliedEffect> applies(LightSpec spec, String name, TowerStats stats,
                                               StatModifiers<TowerStat> light) {
        List<AppliedEffect> applied = new ArrayList<>();
        if (spec.reveals()) {
            float seconds = stats.value(TowerStat.REVEAL_TIME) / TickRate.TICKS_PER_SECOND;
            applied.add(new AppliedEffect(EffectKind.REVEALED, List.of(new AppliedEffect.Source(name,
                    TermText.of("every enemy in the ").plus(TowerTerm.LIGHT)
                            .plus(", while inside and " + TermNumbers.seconds(seconds) + " after")))));
        }
        applied.add(new AppliedEffect(TowerTerm.LIT, List.of(new AppliedEffect.Source(name,
                TermText.of("every other tower in the ").plus(TowerTerm.LIGHT).plus(": ")
                        .plus(TowerStat.DISRUPTION_TAKEN.changeText(light.get(TowerStat.DISRUPTION_TAKEN)))))));
        return applied;
    }

    @Override
    public List<TowerStatLine> attackRows(AttackRows rows, TowerStats stats, Function<TowerStat, List<StatPart>> parts) {
        return List.of();
    }

    @Override
    public Set<TowerStat> unlistedRows() {
        return Set.of();
    }

    @Override
    public FightReadout readout(Function<TowerStat, StatBreakdown> live) {
        return FightReadout.none();
    }
}
