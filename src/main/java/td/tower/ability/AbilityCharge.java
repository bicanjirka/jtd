package td.tower.ability;

/**
 * One owned ability charging up. It lives with the mechanic that brought it, so a mechanic renewed for a new wave
 * starts its bar over. Earned and spent on the game loop; any thread may read it.
 */
public final class AbilityCharge {

    private final Ability ability;
    // One immutable bar replaced whole: the pane reads it off the game loop.
    private volatile AbilityBar bar;

    public AbilityCharge(Ability ability) {
        this.ability = ability;
        this.bar = AbilityBar.atWaveStart(ability.cost());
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

    /** Pays one cast's cost, for a cast that happened. */
    public void payCast() {
        this.bar = this.bar.afterCast();
    }

    public AbilityState.Charging state() {
        return new AbilityState.Charging(this.ability, this.bar);
    }
}
