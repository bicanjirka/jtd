package td.effect;

import td.damage.Damage;
import td.damage.DamageType;
import td.damage.DamageUnits;
import td.util.TickRate;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

/**
 * How a fuel pool burns: every tick a fixed multiple of the root of its fuel, every share by the same part, paid in
 * pulses through each share's own sink, so a pool deals exactly its fuel.
 */
public final class PoolBurner {

    /** A pool deals what it has burned in a pulse this often: four times a second. */
    private static final int POOL_PULSE_TICKS = Math.round(TickRate.TICKS_PER_SECOND / 4f);
    /** A pool of this much fuel, in points, burns out in {@link #REFERENCE_BURN_SECONDS}. */
    static final float REFERENCE_FUEL_POINTS = 100f;
    static final float REFERENCE_BURN_SECONDS = 4f;
    /**
     * A pool burns this times the square root of its fuel a tick, in damage units: the root falls by half of it every
     * tick, so the pool empties in a time that grows with the root of what it held.
     */
    private static final float BURN_RATE = (float) (2 * Math.sqrt(DamageUnits.ofPoints(REFERENCE_FUEL_POINTS))
            / (REFERENCE_BURN_SECONDS * TickRate.TICKS_PER_SECOND));
    /** A pool that would burn longer than this reads as full. */
    private static final float FULL_BURN_TICKS = 2 * REFERENCE_BURN_SECONDS * TickRate.TICKS_PER_SECOND;
    /** Less fuel than this is burned at once, so a pool never ends on a crumb it would take ticks to burn. */
    private static final float LAST_UNIT = 1f;

    static {
        // Pulses ride the stack clock: off a multiple, a pool would neither pulse on its first tick nor at an even pace.
        if (Effect.STACK_INTERVAL_TICKS % POOL_PULSE_TICKS != 0) {
            throw new IllegalStateException("A pool's stack interval must be a multiple of its pulse interval");
        }
    }

    private PoolBurner() {
    }

    /** The ticks a pool of {@code fuel} damage units takes to burn out, if nothing feeds it. */
    public static float burnTicksOf(float fuel) {
        return fuel <= 0f ? 0f : (float) (2 * Math.sqrt(fuel) / BURN_RATE);
    }

    /** How full a pool of {@code fuel} damage units reads, from 0 to 1. */
    static float fullnessOf(float fuel) {
        return Math.min(1f, burnTicksOf(fuel) / FULL_BURN_TICKS);
    }

    /** The ticks {@link #burned} takes to burn {@code fuel} out, counted the way it burns, not by the smooth curve. */
    static int ticksToBurnOut(float fuel) {
        float left = fuel;
        int ticks = 0;
        do {
            left -= left < LAST_UNIT ? left : Math.min(left, BURN_RATE * (float) Math.sqrt(left));
            ticks++;
        } while (left >= LAST_UNIT);
        return ticks;
    }

    /**
     * The pool {@code effect} a tick on: burns {@link #BURN_RATE} times the root of its fuel, every share by the same
     * part, and on a pulse tick, or once it is out, deals what has burned since the last, rounded and split by share; the
     * part of a unit left over stays owed. Pulses ride the stack clock, which is a multiple of the pulse interval, so a
     * pool always pulses on its first tick. Empty once it is out.
     */
    static Optional<Effect> burned(Effect effect, EffectDynamics.FuelPool pool) {
        float total = effect.fuelLevel();
        float burned = total < LAST_UNIT ? total : Math.min(total, BURN_RATE * (float) Math.sqrt(total));
        float share = total > 0f ? burned / total : 0f;
        List<FuelContribution> fuel = new ArrayList<>(effect.fuel().size());
        float owed = 0f;
        for (FuelContribution contribution : effect.fuel()) {
            FuelContribution after = contribution.burned(share);
            owed += after.owed();
            fuel.add(after);
        }
        boolean out = total - burned < LAST_UNIT;
        if (out || pool.stackClock() % POOL_PULSE_TICKS == 0) {
            pay(fuel, owed, pool.type());
        }
        if (out) {
            return Optional.empty();
        }
        // The clock always counts down by one, as pulses ride it.
        int clock = pool.stackClock() - 1;
        if (clock <= 0) {
            clock = Effect.STACK_INTERVAL_TICKS;
        }
        return Optional.of(effect.withDynamics(pool.withFuel(fuel).withStackClock(clock)));
    }

    /** Deals {@code owed}, rounded, through the shares' sinks, each its part, and keeps each share's remainder owed. */
    private static void pay(List<FuelContribution> fuel, float owed, DamageType type) {
        int damage = Math.round(owed);
        if (damage <= 0) {
            return;
        }
        int[] shares = apportionPoolDamage(fuel, owed, damage);
        for (int i = 0; i < fuel.size(); i++) {
            if (shares[i] > 0) {
                fuel.get(i).sink().apply(new Damage(shares[i], type));
                fuel.set(i, fuel.get(i).paid(shares[i]));
            }
        }
    }

    /**
     * Splits {@code roundedTotal} by share using largest-remainder apportionment, so the parts sum
     * exactly. Ties go to the earliest contribution, keeping runs reproducible.
     */
    private static int[] apportionPoolDamage(List<FuelContribution> contributions, float total, int roundedTotal) {
        int n = contributions.size();
        int[] shares = new int[n];
        float[] remainders = new float[n];
        int assigned = 0;
        for (int i = 0; i < n; i++) {
            float raw = Math.max(0f, contributions.get(i).owed()) / total * roundedTotal;
            shares[i] = (int) Math.floor(raw);
            remainders[i] = raw - shares[i];
            assigned += shares[i];
        }
        int leftover = roundedTotal - assigned;
        while (leftover > 0) {
            int best = -1;
            for (int i = 0; i < n; i++) {
                if (remainders[i] >= 0 && (best == -1 || remainders[i] > remainders[best])) {
                    best = i;
                }
            }
            shares[best]++;
            remainders[best] = -1f;
            leftover--;
        }
        return shares;
    }
}
