package td.tower.burst;

import td.term.TermText;
import td.tower.TowerTerm;

/** Soul Harvest: what its souls carry home earns Souls faster. */
public final class SoulHarvestMechanic implements BurstMechanic {

    private final float damagePerSoul;

    /** {@code damagePerSoul} points of damage earn a Soul. */
    public SoulHarvestMechanic(float damagePerSoul) {
        this.damagePerSoul = damagePerSoul;
    }

    @Override
    public BurstSpec refineSpec(BurstSpec spec) {
        return spec.withDamagePerUnitAtMost(this.damagePerSoul);
    }

    @Override
    public TermText describe() {
        int times = Math.round(ChargeRate.DAMAGE_PER_UNIT / this.damagePerSoul);
        return TermText.of("the damage its souls carry home earns ").plus(TowerTerm.SOUL).plus("s "
                + (times == 2 ? "twice" : times + " times") + " as fast");
    }
}
