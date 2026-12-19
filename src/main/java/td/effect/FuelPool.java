package td.effect;

import td.damage.AttackOrigin;
import td.damage.Damage;
import td.damage.DamageType;
import td.damage.DamageUnits;

import java.util.ArrayList;
import java.util.List;

/**
 * A burn, poison or Soulfire pool: the type it deals, one contribution per source, the ticks to its next pulse,
 * and the fade step its last application set for the marks it holds. One {@code asHeld} is what a dead carrier
 * still held, passed on: it was let in once, so whom it passes to takes its fuel as it was held.
 */
public record FuelPool(DamageType type, List<FuelContribution> fuel, int stackClock, int fadeTicks, boolean asHeld)
        implements EffectDynamics.Amount {

    public FuelPool {
        fuel = List.copyOf(fuel);
    }

    @Override
    public float slowStrength(float slowPerStack) {
        return slowPerStack;
    }

    /** A new pool of {@code fuel}, all of it fed through {@code sink}, passing to {@code heir} once its carrier dies. */
    public static FuelPool started(Damage fuel, DamageSink sink, FuelHeir heir, int stackClock, int fadeTicks) {
        return new FuelPool(fuel.type(), List.of(FuelContribution.of(sink, AttackOrigin.none(), fuel.amount(), heir)),
                stackClock, fadeTicks, false);
    }

    /** {@code share}, what a dead carrier's pool of {@code type} still held of one source's, as a pool of its own. */
    static FuelPool held(DamageType type, FuelContribution share, int stackClock, int fadeTicks) {
        return new FuelPool(type, List.of(share), stackClock, fadeTicks, true);
    }

    public FuelPool withFuel(List<FuelContribution> fuel) {
        return new FuelPool(this.type, fuel, this.stackClock, this.fadeTicks, this.asHeld);
    }

    public FuelPool withStackClock(int stackClock) {
        return new FuelPool(this.type, this.fuel, stackClock, this.fadeTicks, this.asHeld);
    }

    /**
     * Fed {@code more}'s fuel, with no cap: fuel from a source already feeding it joins that source's share, so every
     * source is credited for its own and a stream fed every tick stays one share. The fade step of the marks it holds is
     * the last application's.
     */
    FuelPool fedBy(FuelPool more) {
        List<FuelContribution> all = new ArrayList<>(this.fuel);
        for (FuelContribution each : more.fuel) {
            int own = each.origin() == AttackOrigin.none() ? -1 : indexOfOrigin(all, each.origin());
            if (own >= 0) {
                all.set(own, all.get(own).fedBy(each));
            } else {
                all.add(each);
            }
        }
        return new FuelPool(this.type, all, this.stackClock, more.fadeTicks, this.asHeld);
    }

    private static int indexOfOrigin(List<FuelContribution> fuel, AttackOrigin origin) {
        for (int i = 0; i < fuel.size(); i++) {
            if (fuel.get(i).origin().equals(origin)) {
                return i;
            }
        }
        return -1;
    }

    /** Every contribution put on by {@code origin}, so a source's later fuel joins its own. */
    @Override
    public FuelPool from(AttackOrigin origin) {
        return this.withFuel(this.fuel.stream().map(each -> each.withOrigin(origin)).toList());
    }

    /**
     * Every contribution's fuel times {@code factor}, but a pool passed on as it was held keeps its fuel, and the fade
     * step of the marks it holds with it.
     */
    @Override
    public FuelPool scaledBy(float factor) {
        List<FuelContribution> scaled = this.asHeld ? this.fuel
                : this.fuel.stream().map(each -> each.withFuel(each.fuel() * factor)).toList();
        return new FuelPool(this.type, scaled, this.stackClock, Math.max(1, Math.round(this.fadeTicks * factor)),
                this.asHeld);
    }

    @Override
    public float pointsLeft() {
        return DamageUnits.inPoints(FuelContribution.level(this.fuel));
    }
}
