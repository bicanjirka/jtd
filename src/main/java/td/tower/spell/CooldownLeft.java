package td.tower.spell;

/**
 * How much of its cooldown a spell has left, for the spell bar.
 *
 * @param totalTicks     the length it started with
 * @param remainingTicks what is left of it, 0 once it is over
 */
public record CooldownLeft(int totalTicks, int remainingTicks) {

    private static final CooldownLeft NONE = new CooldownLeft(0, 0);

    /** Of a spell on no cooldown. */
    public static CooldownLeft none() {
        return NONE;
    }
}
