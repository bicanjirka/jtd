package td.tower;

import td.damage.DamageType;
import td.damage.DamageUnits;
import td.stat.DisruptionPenalty;
import td.stat.StatBreakdown;
import td.stat.StatModifier;
import td.stat.StatModifiers;
import td.stat.StatPart;
import td.stat.StatTerm;
import td.util.TickRate;

import java.util.List;
import java.util.Set;
import java.util.function.Function;
import java.util.function.IntSupplier;

/**
 * How a tower's attack reads on its sheet: each row worked out from the stats at one moment and from what changed
 * them, its base read from the stats as authored.
 */
public final class AttackRows {

    private final TowerBaseStats base;
    private final TowerStats authored;
    private final IntSupplier cellPixels;

    AttackRows(TowerBaseStats base, TowerStats authored, IntSupplier cellPixels) {
        this.base = base;
        this.authored = authored;
        this.cellPixels = cellPixels;
    }

    /** The stats as authored, resolved with nothing on them. */
    public TowerStats authored() {
        return this.authored;
    }

    /**
     * Hit by hit at the cooldown it was authored with: its damage, how often it fires and the damage a second that
     * comes to.
     */
    public List<TowerStatLine> byHit(DamageType type, TowerStats stats, Function<TowerStat, List<StatPart>> parts) {
        float perSecond = TickRate.TICKS_PER_SECOND / (this.base.coolDownMax() + 1);
        return this.byHit(type, stats, parts, this.derived(TowerStatRow.FIRE_RATE, TowerStat.ATTACK_SPEED, stats,
                parts, at -> (float) (perSecond * at.attackRate())));
    }

    /** Hit by hit at {@code cadence}: its damage, the cadence, and for a fire rate the damage a second it comes to. */
    public List<TowerStatLine> byHit(DamageType type, TowerStats stats, Function<TowerStat, List<StatPart>> parts,
                                     TowerStatLine cadence) {
        boolean magic = dealsMagic(type, stats);
        TowerStatLine damage = this.derived(TowerStatRow.damage(magic, false), TowerStat.DAMAGE, stats, parts,
                at -> (float) at.damage());
        if (cadence.stat() != TowerStatRow.FIRE_RATE) {
            return List.of(damage, cadence);
        }
        return List.of(damage, cadence, this.dps(magic, stats, cadence));
    }

    /** Every tick to whoever stands in its field: the damage a second there, which its damage stat holds. */
    public List<TowerStatLine> byField(DamageType type, TowerStats stats, Function<TowerStat, List<StatPart>> parts) {
        return List.of(this.derived(TowerStatRow.damage(dealsMagic(type, stats), true), TowerStat.DAMAGE, stats, parts,
                at -> DamageUnits.inPoints(at.damage()) * (float) at.attackRate()));
    }

    /**
     * A row worked out from {@code source} by {@code read}: its base read from the authored stats, its sum from the
     * source's adding parts, its parts the source's.
     */
    public TowerStatLine derived(StatTerm row, TowerStat source, TowerStats stats,
                                 Function<TowerStat, List<StatPart>> parts, Function<TowerStats, Float> read) {
        List<StatPart> sourceParts = parts.apply(source);
        float base = read.apply(this.authored);
        if (sourceParts.isEmpty()) {
            return new TowerStatLine(new StatBreakdown(row, base, List.of(), base, List.of(), read.apply(stats)),
                    source);
        }
        StatModifier adding = sourceParts.stream().filter(StatPart::adds).map(part -> part.added().modifier())
                .reduce(StatModifier.none(), StatModifier::plus);
        TowerStats summed = TowerStats.of(this.base, StatModifiers.of(source, adding), StatModifiers.none(),
                DisruptionPenalty.none(), this.cellPixels.getAsInt(), Set.of());
        return new TowerStatLine(StatBreakdown.of(row, base, sourceParts, read.apply(summed), read.apply(stats)),
                source);
    }

    /** A damage-a-second row, which no node changes by itself: it follows the stats it comes from. */
    public static TowerStatLine dpsLine(TowerStatRow row, float base, float now) {
        return new TowerStatLine(new StatBreakdown(row, base, List.of(), base, List.of(), now), TowerStat.DAMAGE);
    }

    /** What one target takes a second at {@code stats}: what a hit deals, as often as it fires. */
    private TowerStatLine dps(boolean magic, TowerStats stats, TowerStatLine cadence) {
        return dpsLine(TowerStatRow.dps(magic),
                DamageUnits.inPoints(this.authored.damage()) * cadence.base() * averageCrit(this.authored),
                DamageUnits.inPoints(stats.damage()) * cadence.current() * averageCrit(stats));
    }

    private static boolean dealsMagic(DamageType type, TowerStats stats) {
        return stats.has(TowerCapability.MAGIC_DAMAGE) || type == DamageType.MAGIC;
    }

    /** What a hit deals on average for its crits, as a share of a plain one. */
    private static float averageCrit(TowerStats stats) {
        return 1f + stats.critChance() * (stats.value(TowerStat.CRIT_MULTIPLIER) - 1f);
    }
}
