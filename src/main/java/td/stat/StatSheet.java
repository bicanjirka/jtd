package td.stat;

import td.util.ThreadConfined;

import java.util.Arrays;

/**
 * One enemy's resolved stats. Values are cached until {@link #invalidate()}; the next read asks the
 * {@link StatContributor} for every modifier again and resolves all stats at once, reusing its own
 * arrays, so resolving allocates nothing.
 * <p>
 * A stat resolves as {@code (base + Σflat) * (1 + Σpercent) * Πmultiply}, held to its lowest cap, a share of the
 * <em>base</em> value so it also holds against anything that raised it; the lowest set value, if any, replaces all
 * of that; then the stat's clamp.
 */
@ThreadConfined(value = ThreadConfined.Owner.GAME_LOOP)
public final class StatSheet implements StatView {

    private static final int STAT_COUNT = EnemyStat.values().length;
    private static final EnemyStat[] STATS = EnemyStat.values();

    private final BaseStats<EnemyStat> base;
    private final StatContributor<EnemyStat> contributor;
    private final float[] flat = new float[STAT_COUNT];
    private final float[] percent = new float[STAT_COUNT];
    private final float[] multiply = new float[STAT_COUNT];
    private final float[] setTo = new float[STAT_COUNT];
    private final float[] capShare = new float[STAT_COUNT];
    private final float[] resolved = new float[STAT_COUNT];
    private final StatAccumulator<EnemyStat> accumulator = new SheetAccumulator();

    private boolean dirty = true;

    public StatSheet(BaseStats<EnemyStat> base, StatContributor<EnemyStat> contributor) {
        this.base = base;
        this.contributor = contributor;
    }

    /**
     * Marks every value stale; the next read resolves again. Whoever changes an input (a hit, an effect applied or
     * ticked) calls it.
     */
    public void invalidate() {
        this.dirty = true;
    }

    @Override
    public float value(EnemyStat stat) {
        if (this.dirty) {
            this.resolve();
            this.dirty = false;
        }
        return this.resolved[stat.ordinal()];
    }

    /**
     * What {@code stat} would be if nothing held or set it, a cap or a set value: what it has under something that stops
     * its enemy, and will have after. Not what the game plays by: for a look, no rule reads it.
     */
    public float uncapped(EnemyStat stat) {
        this.value(stat);
        return stat.clamp(this.summed(stat));
    }

    private void resolve() {
        Arrays.fill(this.flat, 0f);
        Arrays.fill(this.percent, 0f);
        Arrays.fill(this.multiply, 1f);
        Arrays.fill(this.setTo, Float.POSITIVE_INFINITY);
        Arrays.fill(this.capShare, Float.POSITIVE_INFINITY);
        this.contributor.contributeTo(this.accumulator);
        for (EnemyStat stat : STATS) {
            this.resolved[stat.ordinal()] = this.resolveOne(stat);
        }
    }

    private float resolveOne(EnemyStat stat) {
        int i = stat.ordinal();
        if (this.setTo[i] != Float.POSITIVE_INFINITY) {
            return stat.clamp(this.setTo[i]);
        }
        float value = this.summed(stat);
        if (this.capShare[i] != Float.POSITIVE_INFINITY) {
            value = Math.min(value, this.base.value(stat) * this.capShare[i]);
        }
        return stat.clamp(value);
    }

    private float summed(EnemyStat stat) {
        int i = stat.ordinal();
        return (this.base.value(stat) + this.flat[i]) * (1f + this.percent[i]) * this.multiply[i];
    }

    private final class SheetAccumulator implements StatAccumulator<EnemyStat> {

        @Override
        public void add(EnemyStat stat, StatModifier modifier) {
            int i = stat.ordinal();
            StatSheet.this.flat[i] += modifier.flat();
            StatSheet.this.percent[i] += modifier.percentAdd();
            StatSheet.this.multiply[i] *= modifier.multiply();
            StatSheet.this.setTo[i] = Math.min(StatSheet.this.setTo[i], modifier.setTo());
            StatSheet.this.capShare[i] = Math.min(StatSheet.this.capShare[i], modifier.capShareOfBase());
        }

        @Override
        public void multiply(EnemyStat stat, float factor) {
            StatSheet.this.multiply[stat.ordinal()] *= factor;
        }

        @Override
        public void capAtShareOfBase(EnemyStat stat, float share) {
            int i = stat.ordinal();
            StatSheet.this.capShare[i] = Math.min(StatSheet.this.capShare[i], share);
        }

        @Override
        public void addFlat(EnemyStat stat, float amount) {
            StatSheet.this.flat[stat.ordinal()] += amount;
        }

    }
}
