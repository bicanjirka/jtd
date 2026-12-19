package td.effect;

import td.damage.AttackOrigin;

import java.util.List;

/**
 * One source's share of a pool (burn, poison or Soulfire): the {@code fuel} it still holds and what it has burned that
 * the next pulse deals ({@code owed}), both in damage units, with the {@code sink} that credits that source and the
 * {@code heir} that takes what is left once the carrier dies.
 */
record FuelContribution(DamageSink sink, AttackOrigin origin, float fuel, float owed, FuelHeir heir) {

    static FuelContribution of(DamageSink sink, AttackOrigin origin, float fuel, FuelHeir heir) {
        return new FuelContribution(sink, origin, fuel, 0f, heir);
    }

    /** The fuel {@code pool}'s contributions still hold together. */
    static float level(List<FuelContribution> pool) {
        float total = 0f;
        for (FuelContribution contribution : pool) {
            total += contribution.fuel();
        }
        return total;
    }

    /** {@code more}'s fuel from the same source; its heir is the one the source names now. */
    FuelContribution fedBy(FuelContribution more) {
        return new FuelContribution(this.sink, this.origin, this.fuel + more.fuel(), this.owed, more.heir());
    }

    /** {@code share} of its fuel burned, now owed. */
    FuelContribution burned(float share) {
        float burned = this.fuel * share;
        return new FuelContribution(this.sink, this.origin, this.fuel - burned, this.owed + burned, this.heir);
    }

    /** {@code dealt} of what it owed dealt; the part of a unit left over stays owed. */
    FuelContribution paid(int dealt) {
        return new FuelContribution(this.sink, this.origin, this.fuel, this.owed - dealt, this.heir);
    }

    FuelContribution withOrigin(AttackOrigin from) {
        return new FuelContribution(this.sink, from, this.fuel, this.owed, this.heir);
    }

    FuelContribution withFuel(float held) {
        return new FuelContribution(this.sink, this.origin, held, this.owed, this.heir);
    }
}
