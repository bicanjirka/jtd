package td.damage;

/**
 * The running {@link DamageCount} of every hit that landed this level. The game loop records; any
 * thread may read the published count.
 */
public final class DamageTally {

    private volatile DamageCount count = DamageCount.none();

    /** @param pure whether it was true damage */
    public void record(Damage landed, boolean pure) {
        if (landed.amount() > 0) {
            this.count = this.count.plus(landed.type(), landed.amount(), pure);
        }
    }

    public DamageCount count() {
        return this.count;
    }

    /** The count by type, true damage under its own. */
    public DamageMix mix() {
        return this.count.mix();
    }

    /** Takes up a saved game's count in place of this one. */
    public void restore(DamageCount saved) {
        this.count = saved;
    }

    public void clear() {
        this.count = DamageCount.none();
    }
}
