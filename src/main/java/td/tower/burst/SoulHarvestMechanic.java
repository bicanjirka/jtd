package td.tower.burst;

import td.term.TermText;
import td.tower.TowerTerm;

/** Soul Harvest: the stones earn Souls faster. */
final class SoulHarvestMechanic implements BurstMechanic {

    private static final float DAMAGE_PER_SOUL = BurstSpec.DAMAGE_PER_UNIT / 2f;

    @Override
    public BurstSpec refineSpec(BurstSpec spec) {
        return spec.withDamagePerUnitAtMost(DAMAGE_PER_SOUL);
    }

    @Override
    public TermText describe() {
        int times = Math.round(BurstSpec.DAMAGE_PER_UNIT / DAMAGE_PER_SOUL);
        return TermText.of("its stones earn ").plus(TowerTerm.SOUL).plus("s "
                + (times == 2 ? "twice" : times + " times") + " as fast");
    }
}
