package td.tower.mortar;

import td.damage.DamageType;
import td.effect.EffectKind;
import td.stat.StatBreakdown;
import td.stat.StatPart;
import td.term.TermText;
import td.tower.AttackRows;
import td.tower.FightReadout;
import td.tower.SheetHeading;
import td.tower.TowerBuffState;
import td.tower.TowerSheetContent;
import td.tower.TowerStat;
import td.tower.TowerStatLine;
import td.tower.TowerStatPublisher;
import td.tower.TowerStatRow;
import td.tower.TowerStats;
import td.tower.TowerTerm;
import td.tower.targeting.TargetPriority;
import td.util.TickRate;

import java.util.List;
import java.util.Set;
import java.util.function.Function;

/** What a Mortar's sheet says of it: its hit and fire rate over its magazine, and the shell loading. */
final class MortarSheet implements TowerSheetContent {

    private static final Set<TowerStat> SHELL_ROWS = Set.of(TowerStat.AREA_RADIUS, TowerStat.BLAST_EDGE, TowerStat.HEAVY_BLAST,
            TowerStat.NORMAL_DAMAGE, TowerStat.HEAVY_DAMAGE, TowerStat.NORMAL_LOAD, TowerStat.CHAIN_LOAD,
            TowerStat.PAYLOAD_LOAD, TowerStat.HEAVY_LOAD, TowerStat.NUKE_LOAD, TowerStat.PROJECTILE_SPEED,
            TowerStat.PROJECTILE_SIZE);

    private final int coolDownMax;
    private final TowerStatPublisher published;
    private final MortarRules rules;
    private final MortarMagazine magazine;

    /** The sheet of the Mortar whose reload at its base rate is {@code coolDownMax} ticks. */
    MortarSheet(int coolDownMax, TowerStatPublisher published, MortarRules rules, MortarMagazine magazine) {
        this.coolDownMax = coolDownMax;
        this.published = published;
        this.rules = rules;
        this.magazine = magazine;
    }

    /**
     * Shells a second over a long run: a volley loads several shells for a longer reload, and each kind takes its own
     * time to load, so the rate is over the whole cycle and every kind by its share of the shells.
     */
    @Override
    public List<TowerStatLine> attackRows(AttackRows rows, TowerStats stats, Function<TowerStat, List<StatPart>> parts) {
        VolleySpec volley = this.rules.now().volley();
        double loadTime = this.magazine.averageLoadTime(stats);
        return rows.byHit(DamageType.PHYSICAL, stats, parts, rows.derived(TowerStatRow.FIRE_RATE,
                TowerStat.ATTACK_SPEED, stats, parts, at -> (float) (volley.fired() * TickRate.TICKS_PER_SECOND
                        * at.attackRate() / ((this.coolDownMax + 1) * volley.reloadFactor() * loadTime))));
    }

    /** What each shell does is on its sheet in the magazine, not on the tower's: its blast, its hit, its speed. */
    @Override
    public Set<TowerStat> unlistedRows() {
        return SHELL_ROWS;
    }

    /** The shell loading, when it is any kind but a Normal. */
    @Override
    public FightReadout readout(Function<TowerStat, StatBreakdown> live) {
        return this.magazine.magazine().front().term().map(term -> FightReadout.of(List.of(TowerBuffState.of(term,
                term.describe())))).orElse(FightReadout.none());
    }

    @Override
    public SheetHeading heading() {
        return SheetHeading.of("Drops heavy shells on groups from far away. Build it back from the path, against slow "
                + "crowds.", this.published.upgrades().targeting().map(TargetPriority::label).orElse("first"))
                .withToBuy(TermText.of(EffectKind.BURN), TermText.of(EffectKind.POISON), TermText.of(TowerTerm.CRYO_SHELL),
                        TermText.of(TowerTerm.FLARE), TermText.of("Aftershock"), TermText.of(EffectKind.IRRADIATED));
    }
}
