package td.effect;

import td.damage.AttackOrigin;
import td.damage.DamageType;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.function.IntUnaryOperator;
import java.util.function.Predicate;
import java.util.stream.IntStream;

/** Shields that stack: one share per source, which together absorb what each could. */
public record ShieldPool(List<ShieldShare> shares) implements EffectDynamics.Shares {

    public ShieldPool {
        shares = List.copyOf(shares);
    }

    @Override
    public float slowStrength(float slowPerStack) {
        return slowPerStack;
    }

    /** No shield at all: what joining shields starts from. */
    static ShieldPool none() {
        return new ShieldPool(List.of());
    }

    @Override
    public ShieldPool shields() {
        return this;
    }

    /** What every share has left together, in damage units. */
    public float remaining() {
        float sum = 0f;
        for (ShieldShare share : this.shares) {
            sum += share.remaining();
        }
        return sum;
    }

    /** The pools every share was cast with together, in damage units. */
    public float max() {
        float sum = 0f;
        for (ShieldShare share : this.shares) {
            sum += share.max();
        }
        return sum;
    }

    /** The ticks until the last share runs out; {@link Effect#LASTING_TICKS} while one lasts until broken. */
    @Override
    public int remainingTicks() {
        return SourceShares.lastEnd(this.shares);
    }

    @Override
    public ShieldPool from(AttackOrigin source) {
        return new ShieldPool(SourceShares.keyedTo(this.shares, source));
    }

    ShieldPool restrictedTo(DamageType type) {
        return new ShieldPool(this.shares.stream().map(share -> share.withRestrictedTo(type)).toList());
    }

    ShieldPool holdingAll() {
        return new ShieldPool(this.shares.stream().map(ShieldShare::holdingAll).toList());
    }

    ShieldPool with(ShieldPool incoming) {
        return new ShieldPool(SourceShares.joined(this.shares, incoming.shares));
    }

    /** Every share's time through {@code time}, without the shares then gone. */
    @Override
    public ShieldPool retimed(IntUnaryOperator time) {
        return new ShieldPool(SourceShares.retimed(this.shares, time));
    }

    /** Every share with {@code fraction} of what it has left taken away, without the shares then gone. */
    ShieldPool weakened(float fraction) {
        return new ShieldPool(SourceShares.standing(this.shares.stream()
                .map(share -> share.withRemaining(share.remaining() * (1f - fraction))).toList()));
    }

    /**
     * What the shares that {@code meet} it hold of a hit of {@code raw} units, the one ending soonest first,
     * each holding {@code worth} times what it has left. At no worth every share the hit meets breaks and holds
     * nothing.
     */
    Hit hitBy(Predicate<ShieldShare> meet, int raw, float worth) {
        List<ShieldShare> after = new ArrayList<>(this.shares);
        List<Integer> order = IntStream.range(0, after.size()).filter(i -> meet.test(after.get(i))).boxed()
                .sorted(Comparator.comparingInt(i -> after.get(i).remainingTicks())).toList();
        float rawLeft = raw;
        for (int i : order) {
            ShieldShare share = after.get(i);
            float holds = worth <= 0f ? 0f : Math.min(rawLeft, share.remaining() * worth);
            after.set(i, share.withRemaining(worth <= 0f ? 0f : share.remaining() - holds / worth));
            rawLeft -= holds;
        }
        return new Hit(new ShieldPool(SourceShares.standing(after)), Math.round(raw - rawLeft));
    }

    /**
     * What a hit left of the shields, and how many units of it they held.
     *
     * @param left     the shares still standing; none once every one broke
     * @param absorbed the units of the hit the shields held, before anything else reduced it
     */
    record Hit(ShieldPool left, int absorbed) {
    }
}
