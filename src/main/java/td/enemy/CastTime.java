package td.enemy;

/**
 * How long an ability winds up before it takes effect, and how its caster stands meanwhile; an instant one has no
 * wind-up.
 *
 * @param windUpTicks ticks of wind-up at the caster's normal cast speed; {@code 0} for an instant ability
 * @param stance      how the caster stands through the wind-up
 */
public record CastTime(int windUpTicks, CastStance stance) {

    private static final CastTime INSTANT = new CastTime(0, CastStance.WALKING);

    public CastTime {
        if (windUpTicks < 0) {
            throw new IllegalArgumentException("a wind-up can't be negative: " + windUpTicks);
        }
    }

    /** Takes effect the tick its trigger holds. */
    public static CastTime instant() {
        return INSTANT;
    }

    /** Winds up for {@code ticks} while its caster keeps walking. */
    public static CastTime walking(int ticks) {
        return windingUp(ticks, CastStance.WALKING);
    }

    /** Winds up for {@code ticks} while its caster stands where it is. */
    public static CastTime focused(int ticks) {
        return windingUp(ticks, CastStance.FOCUSED);
    }

    private static CastTime windingUp(int ticks, CastStance stance) {
        if (ticks <= 0) {
            throw new IllegalArgumentException("a cast that winds up takes at least a tick: " + ticks);
        }
        return new CastTime(ticks, stance);
    }

    public boolean isInstant() {
        return this.windUpTicks == 0;
    }
}
