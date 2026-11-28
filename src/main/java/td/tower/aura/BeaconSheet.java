package td.tower.aura;

import td.effect.EffectKind;
import td.stat.StatModifiers;
import td.term.TermNumbers;
import td.term.TermText;
import td.tower.AppliedEffect;
import td.tower.SheetHeading;
import td.tower.TowerStat;
import td.tower.TowerStats;
import td.tower.TowerTerm;
import td.util.TickRate;

import java.util.ArrayList;
import java.util.List;

/** What a Beacon's sheet says of it: what it is for, and what its light puts on the enemies and towers in it. */
public final class BeaconSheet {

    /** What a Beacon is for; it aims at no one, and what it gives follows its light. */
    public static final SheetHeading HEADING = SheetHeading.of("Never attacks. Its light reaches the towers in it, but "
            + "they gain nothing and the hidden stay hidden until its Lantern is bought, which shows the hidden and "
            + "shields those towers from jam; a Beacon never lights another Beacon, and lights that overlap stack.", "");

    private BeaconSheet() {
    }

    /**
     * What the Beacon called {@code name} at {@code stats} applies with its light as {@code spec} folds it: a reveal
     * that lasts a while once out of it, and Lit, which hands a tower {@code light}.
     */
    public static List<AppliedEffect> applies(LightSpec spec, String name, TowerStats stats,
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
}
