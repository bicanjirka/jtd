package td.enemy;

import td.enemy.MobMoments.Moment;
import td.stat.EnemyStat;
import td.stat.StatCurves;
import td.util.ThreadConfined;

/**
 * What one live mob gets back on its own: a tick of regeneration, worth what spirit makes it, or a crumble when the
 * stat is below zero, and a rewind towards health it had before. Under Backlash what it would restore is dealt to it
 * as magic instead, credited to whoever cast the hex, as far as the hex's pool turns it.
 */
@ThreadConfined(value = ThreadConfined.Owner.GAME_LOOP)
final class MobRecovery {

    private final MobHealth health;
    private final MobEffects effects;
    private final MobMoments moments;
    private final MobStats stats;
    private final Runnable crumbledAway;

    /** @param crumbledAway how the mob dies when a crumble takes the last of its health */
    MobRecovery(MobHealth health, MobEffects effects, MobMoments moments, MobStats stats, Runnable crumbledAway) {
        this.health = health;
        this.effects = effects;
        this.moments = moments;
        this.stats = stats;
        this.crumbledAway = crumbledAway;
    }

    /** What spirit makes its recovery worth: regeneration restores this many times itself, a shield holds as much. */
    float restoreFactor() {
        return StatCurves.restoreFactor(this.stats.value(EnemyStat.SPIRIT));
    }

    /** What a tick of regeneration restores: the stat, worth what spirit makes it. */
    float restoredPerTick() {
        return this.stats.value(EnemyStat.REGENERATION) * this.restoreFactor();
    }

    /**
     * A tick of regeneration. Under Backlash it lands as magic damage over time instead.
     *
     * @return whether health changed
     */
    boolean regenerate(MobObserver observer) {
        float perTick = this.stats.value(EnemyStat.REGENERATION);
        if (perTick < 0f) {
            return this.crumble(perTick, observer);
        }
        int units = this.health.regenerationDue(this.restoredPerTick());
        if (units <= 0) {
            return false;
        }
        int healthBefore = this.health.current();
        int rest = units - this.effects.backlashTakes(units, observer);
        int struckTo = this.health.current();
        if (rest > 0 && !this.health.depleted()) {
            this.health.heal(rest);
        }
        if (this.health.current() != struckTo) {
            observer.healthChanged("regen", struckTo, this.health.current());
        }
        return this.health.current() != healthBefore;
    }

    /**
     * Regeneration below zero: health lost with no hit behind it, spirit or no spirit. A crumble that takes the last of
     * it is a kill like any other.
     */
    private boolean crumble(float perTick, MobObserver observer) {
        int before = this.health.current();
        if (!this.health.crumble(perTick)) {
            return false;
        }
        observer.healthChanged("crumble", before, this.health.current());
        if (this.health.depleted()) {
            this.crumbledAway.run();
        }
        return true;
    }

    /**
     * Turns health back towards what it was {@code windowTicks} ago, if that was more: a heal, so worth what spirit
     * makes it, and turned by Backlash like one.
     */
    void rewind(int windowTicks, MobObserver observer) {
        if (this.restore(this.health.rewindGain(windowTicks, this.restoreFactor()), "rewind", observer)) {
            this.moments.markPending(Moment.REWIND);
        }
    }

    /** Whether any of {@code gain} units came back at once, rather than none or all of it a strike of Backlash. */
    private boolean restore(int gain, String cause, MobObserver observer) {
        int rest = gain - this.effects.backlashTakes(gain, observer);
        if (rest <= 0 || this.health.depleted()) {
            return false;
        }
        int before = this.health.current();
        this.health.heal(rest);
        this.stats.invalidate();
        observer.healthChanged(cause, before, this.health.current());
        return true;
    }

    /** Heals {@code share} of its full health at once, worth what spirit makes it and turned by Backlash, for {@code cause}. */
    void mend(float share, String cause, MobObserver observer) {
        this.restore(Math.round(this.health.max() * share * this.restoreFactor()), cause, observer);
    }

    /** Brings it up to {@code share} of its full health at once, if it has less, whatever its spirit. */
    void riseTo(float share, MobObserver observer) {
        int before = this.health.current();
        int more = Math.round(this.health.max() * share) - before;
        if (more > 0) {
            this.health.heal(more);
            this.stats.invalidate();
            observer.healthChanged("knelt", before, this.health.current());
        }
    }

    /**
     * The share of its full health coming back each second. Steady between the whole units it lands in, and {@code 0}
     * whenever nothing comes back: at full health, while it crumbles, at no worth, or under Backlash, where
     * regeneration lands as damage.
     */
    float healingPerSecond() {
        if (this.effects.turnsHeals()) {
            return 0f;
        }
        return this.health.restoredShare(this.restoredPerTick());
    }
}
