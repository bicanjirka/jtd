package td.effect;

import td.damage.AttackOrigin;
import td.damage.Damage;
import td.damage.DamageType;
import td.damage.DamageUnits;
import td.util.TickRate;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Optional;
import java.util.function.IntUnaryOperator;
import java.util.function.Predicate;
import java.util.stream.IntStream;

/**
 * The family-specific state of one live effect. Every family is either kept in {@link Shares}, a clock per source, or
 * runs on the effect's {@link OneClock}; a question only one family can answer otherwise is the identity of what it
 * asks for, so a family that has nothing of it has not skipped a decision.
 */
public sealed interface EffectDynamics {

    /** The ice it is made of: frost, which adds nothing to another ice, for any but a freeze. */
    default IceKind ice() {
        return IceKind.FROST;
    }

    /** The share of speed it takes away after {@code elapsedTicks}; none for a family whose slow does not grow. */
    default float grownSlow(int elapsedTicks) {
        return 0f;
    }

    /** Its stack count, held to the kind's {@code cap} where it adds shares up; none for a family without stacks. */
    default int stacks(int cap) {
        return 0;
    }

    /** This as put on by {@code origin}: a family that keeps a part per source keys it to {@code origin}. */
    EffectDynamics from(AttackOrigin origin);

    /** The share of speed it takes away at full strength, where its kind takes {@code slowPerStack} for each stack. */
    float slowStrength(float slowPerStack);

    /** A family kept in shares, one per source, each on its own clock: the effect's time is its last share's. */
    sealed interface Shares extends EffectDynamics {

        /** The ticks until the last share runs out; {@link Effect#LASTING_TICKS} while one lasts until ended. */
        int remainingTicks();

        /** Every share's time through {@code time}, without the shares then gone. */
        Shares retimed(IntUnaryOperator time);

        /** Its heal shares; none for a family that heals nothing. */
        default HealOverTime heals() {
            return HealOverTime.none();
        }

        /** Its shield shares; none for a family that shields nothing. */
        default ShieldPool shields() {
            return ShieldPool.none();
        }

        /** Its shares of a stat debuff; none for a family that takes no stat away. */
        default StackShares stackShares() {
            return StackShares.none();
        }
    }

    /** A family on the effect's one clock. */
    sealed interface OneClock extends EffectDynamics {

        /** A pool's contributions, one per source; none for a family that burns nothing. */
        default List<FuelContribution> fuel() {
            return List.of();
        }

        /** The ticks each stack of the count it is or holds takes to fade; none for a family with no stacks to fade. */
        default int fadeTicks() {
            return 0;
        }

        /** Whether it came from a holder, which holds a count at its level rather than adding; no for any but a count. */
        default boolean held() {
            return false;
        }

        /** This, made of the stronger of its ice and {@code ice} as that lands on it; as it is for any but a freeze. */
        default OneClock encasedAlsoBy(IceKind ice) {
            return this;
        }
    }

    /** A family that holds an amount, which is scaled in place of its time as it comes in. */
    sealed interface Amount extends OneClock {

        /** This with {@code factor} times the amount. */
        Amount scaledBy(float factor);

        /** What is left of the amount, in points. */
        float pointsLeft();
    }

    /** On or off: freeze, invisibility, a mark, a hex, a field effect, ... */
    record Flag() implements OneClock {

        @Override
        public Flag from(AttackOrigin origin) {
            return this;
        }

        @Override
        public float slowStrength(float slowPerStack) {
            return slowPerStack;
        }
    }

    /** On or off like a flag: a freeze, and the ice it is made of. */
    record Encasing(IceKind ice) implements OneClock {

        @Override
        public Encasing from(AttackOrigin origin) {
            return this;
        }

        @Override
        public float slowStrength(float slowPerStack) {
            return slowPerStack;
        }

        @Override
        public Encasing encasedAlsoBy(IceKind ice) {
            return new Encasing(this.ice.strongerOf(ice));
        }
    }

    /**
     * A shared count: its stacks, the ticks each stack takes to fade once nothing holds it, and whether it came from
     * a holder (an aura that holds it at its own level) rather than an application that adds.
     */
    record Stacks(int stacks, int fadeTicks, boolean held) implements OneClock {

        @Override
        public Stacks from(AttackOrigin origin) {
            return this;
        }

        @Override
        public float slowStrength(float slowPerStack) {
            return slowPerStack * this.stacks;
        }

        @Override
        public int stacks(int cap) {
            return this.stacks;
        }

        public Stacks withStacks(int stacks) {
            return new Stacks(stacks, this.fadeTicks, this.held);
        }

        public Stacks withFadeTicks(int fadeTicks) {
            return new Stacks(this.stacks, fadeTicks, this.held);
        }
    }

    /** A stat debuff kept in shares: one share per source, each worth its own stacks on its own clock. */
    record StackShares(List<StackShare> shares) implements Shares {

        public StackShares {
            shares = List.copyOf(shares);
        }

        @Override
        public float slowStrength(float slowPerStack) {
            return slowPerStack;
        }

        /** No share at all: what joining shares starts from. */
        static StackShares none() {
            return new StackShares(List.of());
        }

        @Override
        public StackShares stackShares() {
            return this;
        }

        @Override
        public int stacks(int cap) {
            return Math.min(cap, this.stacks());
        }

        /** What every share is worth together, before any cap. */
        public int stacks() {
            int sum = 0;
            for (StackShare share : this.shares) {
                sum += share.stacks();
            }
            return sum;
        }

        /** The ticks until the last share runs out. */
        @Override
        public int remainingTicks() {
            return SourceShares.lastEnd(this.shares);
        }

        /** The ticks until the first share runs out. */
        public int nextEnd() {
            int least = Integer.MAX_VALUE;
            for (StackShare share : this.shares) {
                least = Math.min(least, share.remainingTicks());
            }
            return this.shares.isEmpty() ? 0 : least;
        }

        @Override
        public StackShares from(AttackOrigin source) {
            return new StackShares(SourceShares.keyedTo(this.shares, source));
        }

        StackShares with(StackShares incoming) {
            return new StackShares(SourceShares.joined(this.shares, incoming.shares));
        }

        /** Every share's time through {@code time}, without the shares then gone. */
        @Override
        public StackShares retimed(IntUnaryOperator time) {
            return new StackShares(SourceShares.retimed(this.shares, time));
        }
    }

    /** A slow whose strength each application brings: the share of speed it takes away. */
    record Slow(float strength) implements OneClock {

        @Override
        public Slow from(AttackOrigin origin) {
            return this;
        }

        @Override
        public float slowStrength(float slowPerStack) {
            return this.strength;
        }
    }

    /**
     * A burn, poison or Soulfire pool: the type it deals, one contribution per source, the ticks to its next pulse,
     * and the fade step its last application set for the marks it holds. One {@code asHeld} is what a dead carrier
     * still held, passed on: it was let in once, so whom it passes to takes its fuel as it was held.
     */
    record FuelPool(DamageType type, List<FuelContribution> fuel, int stackClock, int fadeTicks, boolean asHeld)
            implements Amount {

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

        public FuelPool withFadeTicks(int fadeTicks) {
            return new FuelPool(this.type, this.fuel, this.stackClock, fadeTicks, this.asHeld);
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

    /** Regeneration added while it lasts: one share per source, which together add up. */
    record HealOverTime(List<HealShare> shares) implements Shares {

        public HealOverTime {
            shares = List.copyOf(shares);
        }

        @Override
        public float slowStrength(float slowPerStack) {
            return slowPerStack;
        }

        /** No heal at all: what joining heals starts from. */
        static HealOverTime none() {
            return new HealOverTime(List.of());
        }

        @Override
        public HealOverTime heals() {
            return this;
        }

        /** What every share adds together, in damage units a tick. */
        public int perTick() {
            int sum = 0;
            for (HealShare share : this.shares) {
                sum += share.perTick();
            }
            return sum;
        }

        /** The ticks until the last share runs out. */
        @Override
        public int remainingTicks() {
            return SourceShares.lastEnd(this.shares);
        }

        @Override
        public HealOverTime from(AttackOrigin source) {
            return new HealOverTime(SourceShares.keyedTo(this.shares, source));
        }

        HealOverTime with(HealOverTime incoming) {
            return new HealOverTime(SourceShares.joined(this.shares, incoming.shares));
        }

        /** Every share's time through {@code time}, without the shares then gone. */
        @Override
        public HealOverTime retimed(IntUnaryOperator time) {
            return new HealOverTime(SourceShares.retimed(this.shares, time));
        }
    }

    /** Shields that stack: one share per source, which together absorb what each could. */
    record ShieldPool(List<ShieldShare> shares) implements Shares {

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
        ShieldHit hitBy(Predicate<ShieldShare> meet, int raw, float worth) {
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
            return new ShieldHit(new ShieldPool(SourceShares.standing(after)), Math.round(raw - rawLeft));
        }
    }

    /**
     * What a hit left of the shields, and how many units of it they held.
     *
     * @param left     the shares still standing; none once every one broke
     * @param absorbed the units of the hit the shields held, before anything else reduced it
     */
    record ShieldHit(ShieldPool left, int absorbed) {
    }

    /** Damage for every cell walked: a bleed. */
    record Distance(Damage perCell) implements OneClock {

        @Override
        public Distance from(AttackOrigin origin) {
            return this;
        }

        @Override
        public float slowStrength(float slowPerStack) {
            return slowPerStack;
        }
    }

    /**
     * A dose: damage every tick that halves every {@code halfLifeTicks}, spent once it deals under {@link #SPENT_PER_TICK}.
     * What it deals in all is bounded, however long it is given to run.
     *
     * @param perTick the damage units it deals this tick, the part of a unit left over carried to the next
     */
    record Dose(DamageType type, float perTick, int halfLifeTicks) implements OneClock {

        @Override
        public Dose from(AttackOrigin origin) {
            return this;
        }

        @Override
        public float slowStrength(float slowPerStack) {
            return slowPerStack;
        }

        /** Half a point a second: a dose that deals less is spent. */
        public static final float SPENT_PER_TICK = DamageUnits.ofPoints(0.5f) / TickRate.TICKS_PER_SECOND;

        /** The same dose a tick later. */
        public Dose decayed() {
            return new Dose(this.type, this.perTick * (float) Math.pow(0.5, 1.0 / this.halfLifeTicks), this.halfLifeTicks);
        }

        /** Both doses together: their rates add, and they halve as one from now on. */
        public Dose plus(Dose more) {
            return new Dose(this.type, this.perTick + more.perTick, this.halfLifeTicks);
        }

        public Dose scaledBy(float factor) {
            return new Dose(this.type, this.perTick * factor, this.halfLifeTicks);
        }

        /** The ticks it runs before it is spent, never under one. */
        public int ticksLeft() {
            if (this.perTick <= SPENT_PER_TICK) {
                return 1;
            }
            double halvings = Math.log(this.perTick / SPENT_PER_TICK) / Math.log(2);
            return Math.max(1, (int) Math.ceil(halvings * this.halfLifeTicks));
        }
    }

    /**
     * A slow that grows with the time it has run, so whatever shortens or lengthens it changes how far it grows.
     *
     * @param perTick the share of speed it takes away more with every tick it has run
     * @param start   the share it starts from
     * @param floor   the share it never drops below, held from what it replaced
     */
    record GrowingSlow(float perTick, float start, float floor) implements OneClock {

        @Override
        public GrowingSlow from(AttackOrigin origin) {
            return this;
        }

        @Override
        public float slowStrength(float slowPerStack) {
            return slowPerStack;
        }

        @Override
        public float grownSlow(int elapsedTicks) {
            return Math.max(this.floor, this.start + this.perTick * elapsedTicks);
        }
    }

    /** What a Backlash still turns, in damage units: each point that would heal or shield its carrier spends one. */
    record TurnPool(float left) implements Amount {

        @Override
        public TurnPool from(AttackOrigin origin) {
            return this;
        }

        @Override
        public float slowStrength(float slowPerStack) {
            return slowPerStack;
        }

        @Override
        public TurnPool scaledBy(float factor) {
            return new TurnPool(this.left * factor);
        }

        @Override
        public float pointsLeft() {
            return DamageUnits.inPoints(this.left);
        }

        /** What it takes of a restore of {@code units}: as many whole units as it still turns. */
        Taking taking(int units) {
            int struck = Math.clamp((long) this.left, 0, Math.max(0, units));
            float after = this.left - struck;
            return new Taking(struck, after >= 1f ? Optional.of(new TurnPool(after)) : Optional.empty());
        }
    }

    /**
     * What a pool took of one restore.
     *
     * @param struck the units it took
     * @param after  the pool once they are spent; empty when less than a unit is left of it
     */
    record Taking(int struck, Optional<TurnPool> after) {
    }
}
