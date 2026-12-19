package td.tower.ability;

/**
 * One owned ability charging up. It lives with the mechanic that brought it, so a mechanic renewed for a new wave
 * starts its bar over, unless the ability's bar is kept: then the renewed mechanic takes the bar over as it stands.
 * Earned and spent on the game loop; a save may read it from any thread, and a load writes it while no tick runs.
 */
public final class AbilityCharge {

    private final Ability ability;
    // One immutable bar replaced whole: a save between rounds reads it off the game loop.
    private volatile AbilityBar bar;

    public AbilityCharge(Ability ability) {
        this.ability = ability;
        this.bar = ability.kept() ? AbilityBar.empty(ability.cost()) : AbilityBar.atWaveStart(ability.cost());
    }

    public Ability ability() {
        return this.ability;
    }

    /** Adds what the tower earned; what the bar cannot hold is lost. */
    public void earn(AbilityUnits earned) {
        this.bar = this.bar.earning(earned);
    }

    /** Whether one cast's cost is in. */
    public boolean isReady() {
        return this.bar.isReady();
    }

    /** Pays one cast's cost; call it only for a cast that happened. */
    public void spend() {
        this.bar = this.bar.afterCast();
    }

    /** Takes over what {@code renewed}, the charge this one renews, holds, when the bar is kept; else nothing. */
    public void keepFrom(AbilityCharge renewed) {
        if (this.ability.kept()) {
            this.bar = this.bar.holding(renewed.bar.fill());
        }
    }

    /** Holds {@code fill}, as a save kept it, or as much of it as the bar holds. */
    public void restore(AbilityUnits fill) {
        this.bar = this.bar.holding(fill);
    }

    public AbilityState state() {
        return new AbilityState(this.ability, this.bar);
    }
}
