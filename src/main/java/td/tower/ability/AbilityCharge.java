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
    // The tick a player's charge became ready; one that starts a wave ready counts from before every other.
    private volatile int readySince;

    public AbilityCharge(Ability ability) {
        this.ability = ability;
        this.bar = ability.kept() ? AbilityBar.empty(ability.cost()) : AbilityBar.atWaveStart(ability.cost());
    }

    public Ability ability() {
        return this.ability;
    }

    /**
     * Adds what the tower earned at {@code gameTime}; what the bar cannot hold is lost. A bar the player casts from holds
     * one charge: it takes nothing past its cost, earned, kept or restored.
     */
    public void earn(AbilityUnits earned, int gameTime) {
        boolean wasReady = this.bar.isReady();
        this.bar = this.held(this.bar.earning(earned).fill());
        if (!wasReady && this.bar.isReady()) {
            this.readySince = gameTime;
        }
    }

    /** The tick its charge became ready, as {@link #earn} saw it. */
    public int readySince() {
        return this.readySince;
    }

    /** Whether one cast's cost is in. */
    public boolean isReady() {
        return this.bar.isReady();
    }

    /**
     * Pays one cast's cost, for a cast that happened. Called only where the tower's bars are paid from: a player's
     * cast paid for anywhere else is not remembered, so nothing presents it.
     */
    public void spend() {
        this.bar = this.bar.afterCast();
    }

    /** Takes over what {@code renewed}, the charge this one renews, holds, when the bar is kept; else nothing. */
    public void keepFrom(AbilityCharge renewed) {
        if (this.ability.kept()) {
            this.bar = this.held(renewed.bar.fill());
        }
    }

    /** Holds {@code fill}, as a save kept it, or as much of it as the bar holds. */
    public void restore(AbilityUnits fill) {
        this.bar = this.held(fill);
    }

    /** The bar holding {@code fill}, or as much of it as it holds: one charge, for a bar the player casts from. */
    private AbilityBar held(AbilityUnits fill) {
        return this.bar.holding(this.ability.byPlayer() ? fill.atMost(AbilityUnits.whole(this.ability.cost())) : fill);
    }

    public AbilityState state() {
        return new AbilityState(this.ability, this.bar);
    }
}
