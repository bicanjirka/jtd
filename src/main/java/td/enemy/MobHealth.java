package td.enemy;

import td.damage.Damage;
import td.damage.DamageMix;
import td.util.ThreadConfined;
import td.util.TickRate;

/**
 * One mob's health in damage units: what it has left, its maximum, everything that has landed on
 * it, and the regeneration too small to land yet.
 */
@ThreadConfined(value = ThreadConfined.Owner.GAME_LOOP)
final class MobHealth {

    private final int max;
    private final TickSamples past = new TickSamples();

    private int current;
    private int lowest;
    private int ceiling;
    /** What no hit and no loss takes it under while a rule of its fight holds it there; 0 for none. */
    private int floor;
    // By type in fields of their own: a landed hit makes no record.
    private long physicalTaken;
    private long magicTaken;
    // The part of a heal too small to land as a whole unit this tick; paid out once it adds up.
    private float regenCarry;

    MobHealth(int units) {
        this.max = units;
        this.current = units;
        this.lowest = units;
        this.ceiling = units;
    }

    /** No hit or loss takes it under {@code units} until this is called again; 0 lets it go. */
    void holdAbove(int units) {
        this.floor = units;
    }

    /** No heal raises it above {@code share} of its full health any more. */
    void capHeals(float share) {
        this.ceiling = Math.round(this.max * share);
    }

    int current() {
        return this.current;
    }

    int max() {
        return this.max;
    }

    float fraction() {
        return (float) this.current / this.max;
    }

    /** The lowest share of its full health it has been down to, which no heal raises. */
    float lowest() {
        return (float) this.lowest / this.max;
    }

    long damageTaken() {
        return this.physicalTaken + this.magicTaken;
    }

    /** {@link #damageTaken()} by its type. */
    DamageMix taken() {
        return new DamageMix(this.physicalTaken, this.magicTaken);
    }

    boolean depleted() {
        return this.current <= 0;
    }

    /**
     * Takes {@code hit} off health, capped at what is left above its floor, so neither overkill nor what the floor held
     * back is counted as taken.
     */
    Damage lose(Damage hit) {
        Damage landed = hit.cappedAt(Math.max(0, this.current - this.floor));
        this.current -= landed.amount();
        this.lowest = Math.min(this.lowest, this.current);
        switch (landed.type()) {
            case PHYSICAL -> this.physicalTaken += landed.amount();
            case MAGIC -> this.magicTaken += landed.amount();
        }
        return landed;
    }

    /** The whole units a tick of {@code perTick} regeneration brings, keeping the part of a unit that is not yet whole. */
    int regenerationDue(float perTick) {
        this.regenCarry += perTick;
        int whole = (int) this.regenCarry;
        this.regenCarry -= whole;
        return whole;
    }

    /**
     * A tick of regeneration below zero: health lost with no hit behind it, the part of a unit carried like a heal's.
     *
     * @param perTick below zero
     * @return whether it lost any
     */
    boolean crumble(float perTick) {
        int units = -this.regenerationDue(perTick);
        if (units <= 0) {
            return false;
        }
        this.decay(units);
        return true;
    }

    /**
     * The share of its full health {@code perTick} brings back each second: steady between the whole units it lands
     * in, and {@code 0} where no heal raises it or when nothing comes back.
     */
    float restoredShare(float perTick) {
        if (perTick <= 0f || this.current >= this.ceiling) {
            return 0f;
        }
        return perTick * TickRate.TICKS_PER_SECOND / this.max;
    }

    /** What turning health back to what it was {@code windowTicks} ago gives, worth {@code worth} times the difference. */
    int rewindGain(int windowTicks, float worth) {
        return this.gainTowards(this.ticksAgo(windowTicks), worth);
    }

    /** What {@link #rewindGain} will be once it was written down {@code more} times, if nothing changes it until then. */
    int rewindGainAfter(int more, int windowTicks, float worth) {
        return this.gainTowards((int) this.past.agoAfter(windowTicks, more).orElse(this.current), worth);
    }

    private int gainTowards(int then, float worth) {
        return Math.round((then - this.current) * worth);
    }

    /** Adds {@code units} to health, never above what {@link #capHeals} allows; what does not fit is lost. */
    void heal(int units) {
        this.current = this.healedBy(units);
    }

    /** What {@link #heal} would make it. */
    int healedBy(int units) {
        return Math.max(this.current, Math.min(this.ceiling, this.current + units));
    }

    /** Writes down health as it is now; called every {@link TickSamples#EVERY_TICKS} live ticks. */
    void record() {
        this.past.add(this.current);
    }

    /** What health was about {@code ticks} ago, or the oldest written down if that is further back; now if nothing is. */
    int ticksAgo(int ticks) {
        return this.past.isEmpty() ? this.current : (int) this.past.ago(ticks);
    }

    /** Takes {@code units} off health with no hit behind it, never below nothing or its floor. */
    private void decay(int units) {
        this.current = Math.max(Math.min(this.current, this.floor), this.current - units);
        this.lowest = Math.min(this.lowest, this.current);
    }

    /** A body born again with {@code units} of its health left, as the one it stands for had. */
    void riseWith(int units) {
        this.current = Math.clamp(units, 1, this.max);
        this.lowest = this.current;
    }

    void restore() {
        this.current = this.max;
    }
}
