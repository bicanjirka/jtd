package td.zone;

/**
 * What one pulse of a zone does to an enemy inside, in numbers; which effects carry them is the zone's kind.
 *
 * @param strength    a pool's fuel, a direct hit's magic damage or a heal a tick, in damage units, as the kind takes
 *                    it; 0 for none
 * @param slow        the slow each pulse holds on, for a kind that slows
 * @param freeze      the freeze the pulses an enemy takes count toward, for any kind
 * @param frozenTimes how many times its strength a frozen enemy takes
 */
public record ZonePulse(int strength, Slow slow, Freeze freeze, float frozenTimes) {

    /** Every zone pulses this often. */
    public static final int PULSE_TICKS = ZoneRoster.PULSE_TICKS;

    /** A pulse of {@code strength} that slows and freezes nothing, and takes a frozen enemy as any other. */
    public static ZonePulse of(int strength) {
        return new ZonePulse(strength, Slow.none(), Freeze.none(), 1f);
    }

    public ZonePulse withSlow(Slow held) {
        return new ZonePulse(this.strength, held, this.freeze, this.frozenTimes);
    }

    public ZonePulse withFreeze(Freeze given) {
        return new ZonePulse(this.strength, this.slow, given, this.frozenTimes);
    }

    /** The same pulse, its strength {@code times} as great on an enemy that is frozen. */
    public ZonePulse withFrozenTimes(float times) {
        return new ZonePulse(this.strength, this.slow, this.freeze, times);
    }

    /** Its strength on an enemy that is frozen. */
    public int strengthOnFrozen() {
        return Math.round(this.strength * this.frozenTimes);
    }

    /** This pulse without its slow and its freeze: what reaches an enemy the ground can't hold. */
    public ZonePulse damageOnly() {
        return new ZonePulse(this.strength, Slow.none(), Freeze.none(), this.frozenTimes);
    }

    /**
     * {@code share} of this pulse, put on an enemy by something that is not the zone: its strength scaled, its slow
     * whole, and no freeze: only a ground's own pulses, or one that stands for it, count toward one.
     */
    public ZonePulse shareOf(float share) {
        return new ZonePulse(Math.round(this.strength * share), this.slow, Freeze.none(), this.frozenTimes);
    }

    /**
     * A slow each pulse puts on, held a while past the pulse.
     *
     * @param strength the share of speed it takes
     */
    public record Slow(float strength, int holdTicks) {

        public static Slow none() {
            return new Slow(0f, 0);
        }

        public boolean slows() {
            return this.strength > 0f && this.holdTicks > 0;
        }
    }

    /**
     * A freeze for an enemy whose count of such pulses, taken from any ground while it is not frozen, reaches a multiple
     * of {@code pulses}: the pulse that completes the count freezes it.
     *
     * @param ticks how long the freeze holds
     */
    public record Freeze(int pulses, int ticks) {

        public static Freeze none() {
            return new Freeze(0, 0);
        }

        public boolean freezes() {
            return this.pulses > 0 && this.ticks > 0;
        }
    }
}
