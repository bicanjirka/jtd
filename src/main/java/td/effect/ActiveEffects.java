package td.effect;

import td.damage.Damage;
import td.damage.DamageType;
import td.stat.EnemyStat;
import td.stat.StatAccumulator;
import td.util.ThreadConfined;
import td.util.TickRate;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.EnumMap;
import java.util.EnumSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.OptionalDouble;
import java.util.OptionalInt;
import java.util.Set;
import java.util.function.Predicate;

/**
 * The effects active on one enemy, at most one per {@link EffectKind}: a kind applied again joins the one there by its
 * stacking ({@link StackingRules}), and every tick they deal what they deal, run down and expire.
 */
@ThreadConfined(value = ThreadConfined.Owner.GAME_LOOP)
public final class ActiveEffects {

    /** Speed comes back over this last stretch of a slow's own time. */
    public static final int SLOW_FADE_TICKS = Math.round(TickRate.TICKS_PER_SECOND / 2f);

    private static final List<EffectKind> POOLS = Arrays.stream(EffectKind.values()).filter(EffectKind::isFuelPool).toList();

    private final Map<EffectKind, Effect> active = new EnumMap<>(EffectKind.class);
    private final Tallies tallies = new Tallies();
    /** Per kind, progress that is not yet a whole step: towards a shared count's next lost stack, or a bleed's next unit. */
    private final float[] progress = new float[EffectKind.values().length];
    /**
     * Per kind, the hold given since the last tick: the ticks a stack takes, 0 for none, the stacks it builds to, and the
     * fade step it leaves the count with.
     */
    private final int[] holdTicks = new int[EffectKind.values().length];
    private final int[] holdCap = new int[EffectKind.values().length];
    private final int[] holdFade = new int[EffectKind.values().length];
    /** Per kind, whether a holder held it on the last tick, so it loses nothing. */
    private final boolean[] heldNow = new boolean[EffectKind.values().length];
    /** Per kind, progress toward the next stack a hold builds. */
    private final float[] holdProgress = new float[EffectKind.values().length];
    private boolean held;
    private boolean heldBefore;

    /**
     * Applies {@code effect} unless an active effect keeps its kind out (see {@link EffectInteractions}), or it is a
     * shield that would hold nothing.
     */
    public void apply(Effect effect) {
        boolean holdsNothing = effect.kind() == EffectKind.SHIELD && effect.shieldRemaining() <= 0f;
        if (holdsNothing || EffectInteractions.blocks(this.active.keySet(), effect.kind())) {
            return;
        }
        this.tallies.arrived(effect.kind(), effect.stacks());
        // Each rule joins the effect there with the one coming in; with none there, what comes in holds.
        switch (effect.kind().rule().stacking()) {
            case POOL -> this.applyPool(effect);
            case COUNT -> this.applyCount(effect);
            case SHARES -> this.active.merge(effect.kind(), effect, Effect::joinedBy);
            case DOSE -> this.active.merge(effect.kind(), effect, Effect::dosedBy);
            case TIMED -> this.active.merge(effect.kind(), effect, StackingRules::timed);
        }
    }

    /**
     * The share of speed {@code effect} takes away now: its strength, fading over the end of its own time, so one
     * refreshed each pulse never fades. A growing slow does not fade: it ends at its strongest.
     */
    private static float slowNow(Effect effect) {
        return switch (effect.dynamics()) {
            case EffectDynamics.GrowingSlow _ -> effect.grownSlow();
            case EffectDynamics.OneClock _, EffectDynamics.Shares _ -> fadingSlowNow(effect);
        };
    }

    private static float fadingSlowNow(Effect effect) {
        float strength = effect.slowStrength();
        if (strength <= 0f) {
            return 0f;
        }
        int fadeTicks = Math.clamp(effect.authoredDurationTicks(), 1, SLOW_FADE_TICKS);
        return strength * Math.min(1f, (float) effect.remainingTicks() / fadeTicks);
    }

    /**
     * A pool (burn, poison or Soulfire, each its own) takes all the fuel it is given ({@link StackingRules#fed}). A pool
     * that starts earns its first stack at once, unless another pool already holds that mark, and holds it while it
     * lasts, building a stack every {@code STACK_INTERVAL_TICKS}. Feeding it earns none.
     */
    private void applyPool(Effect incoming) {
        boolean starts = !this.has(incoming.kind());
        this.active.merge(incoming.kind(), incoming, StackingRules::fed);
        if (starts) {
            for (EffectKind debuff : EffectInteractions.earnedBy(incoming.kind())) {
                if (!this.isHeldByAnotherPool(debuff, incoming.kind())) {
                    this.addHeldStack(debuff, incoming.fadeTicks());
                }
            }
        }
    }

    private boolean isHeldByAnotherPool(EffectKind debuff, EffectKind pool) {
        for (EffectKind other : POOLS) {
            if (other != pool && this.active.containsKey(other) && EffectInteractions.earnedBy(other).contains(debuff)) {
                return true;
            }
        }
        return false;
    }

    /** One more stack of the shared count {@code kind}, with no hold of its own, losing a stack every {@code fadeTicks}. */
    private void addHeldStack(EffectKind kind, int fadeTicks) {
        this.tallies.arrived(kind, 1);
        this.active.put(kind, this.countAt(kind, Math.min(kind.maxStacks(), this.stacks(kind) + 1), fadeTicks));
    }

    /**
     * The shared count {@code kind} at {@code stacks}: the active one with its hold, or a new one holding nothing, fading
     * at the {@link #slowestFade} of its step and {@code fadeTicks}.
     */
    private Effect countAt(EffectKind kind, int stacks, int fadeTicks) {
        Effect count = this.has(kind) ? this.active.get(kind) : Effect.counting(kind, stacks).withStacks(stacks, 0);
        return count.withStacks(stacks, count.remainingTicks()).withFadeTicks(this.slowestFade(kind, fadeTicks));
    }

    /** Of a count's fade steps the slowest holds until the count is gone: nothing that adds to it quickens its fade. */
    private int slowestFade(EffectKind kind, int fadeTicks) {
        return this.has(kind) ? Math.max(this.active.get(kind).fadeTicks(), fadeTicks) : fadeTicks;
    }

    /**
     * A shared count, whichever tower applied it, at the stacks {@link StackingRules#countedStacks} gives, held for the
     * application's own time, never shortening a hold already running, and fading at the {@link #slowestFade}.
     */
    private void applyCount(Effect incoming) {
        EffectKind kind = incoming.kind();
        int stacks = StackingRules.countedStacks(this.stacks(kind), incoming);
        if (stacks <= 0) {
            return;
        }
        int held = this.has(kind) ? this.active.get(kind).remainingTicks() : 0;
        int remaining = Math.max(held, incoming.remainingTicks());
        this.progress[kind.ordinal()] = 0f;
        this.active.put(kind, incoming.withStacks(stacks, remaining).withFadeTicks(this.slowestFade(kind, incoming.fadeTicks())));
    }

    /** Takes {@code fraction} of what every shield has left; a shield that is gone stays gone. */
    public void weakenShield(float fraction) {
        if (this.has(EffectKind.SHIELD)) {
            Effect shield = this.active.get(EffectKind.SHIELD);
            this.putShield(shield, shield.shieldPool().weakened(fraction));
        }
    }

    /**
     * Lets the shields that take {@code type} hold what they can of a hit of {@code raw} units, the one ending
     * soonest first, each worth {@code worth} times what it has left, and returns the units they held. A shield with
     * less than a unit left breaks, and at no worth every shield the hit meets breaks and holds nothing.
     */
    public int absorb(DamageType type, int raw, float worth) {
        return this.absorb(share -> share.takes(type), raw, worth);
    }

    /** As {@link #absorb(DamageType, int, float)}, of damage that goes past every shield but one that holds all of it. */
    public int absorbPiercing(int raw, float worth) {
        return this.absorb(ShieldShare::holdsAll, raw, worth);
    }

    private int absorb(Predicate<ShieldShare> meet, int raw, float worth) {
        if (!this.has(EffectKind.SHIELD) || raw <= 0) {
            return 0;
        }
        Effect shield = this.active.get(EffectKind.SHIELD);
        EffectDynamics.ShieldHit hit = shield.shieldPool().hitBy(meet, raw, worth);
        this.putShield(shield, hit.left());
        return hit.absorbed();
    }

    /** Holds the shares of {@code shield} still standing; with none standing, the shield is gone. */
    private void putShield(Effect shield, EffectDynamics.ShieldPool left) {
        if (left.shares().isEmpty()) {
            this.active.remove(EffectKind.SHIELD);
        } else {
            this.active.put(EffectKind.SHIELD, shield.withDynamics(left));
        }
    }

    /** The active shield's pool, in points; {@link ShieldGauge#none()} without one. */
    public ShieldGauge shieldGauge() {
        if (!this.has(EffectKind.SHIELD)) {
            return ShieldGauge.none();
        }
        return ShieldGauge.of(this.active.get(EffectKind.SHIELD));
    }

    /** The counts the enemy keeps of what it has taken: every stack of a tallied kind that reaches it raises one. */
    public Tallies tallies() {
        return this.tallies;
    }

    public boolean has(EffectKind kind) {
        return this.active.containsKey(kind);
    }

    /** Every active effect, in kind order: a copy, so a caller may pass them on. */
    public List<Effect> effects() {
        return List.copyOf(this.active.values());
    }

    /** The active effect of {@code kind}; empty when it isn't active. */
    public Optional<Effect> find(EffectKind kind) {
        return Optional.ofNullable(this.active.get(kind));
    }

    /**
     * Holds the shared count {@code kind} through the next tick: it builds a stack every {@code ticksPerStack} up to
     * {@code level}, never past the kind's cap, and loses none; once nothing holds it, it loses a stack every
     * {@code fadeTicks}, or slower if it already fades slower. Of several holds in one tick the quickest pace, the
     * highest level and the longest fade step count, so holds never add up; stacks past the level are kept, not built.
     */
    public void hold(EffectKind kind, int ticksPerStack, int level, int fadeTicks) {
        int slot = kind.ordinal();
        int pace = Math.max(1, ticksPerStack);
        this.holdTicks[slot] = this.holdTicks[slot] == 0 ? pace : Math.min(this.holdTicks[slot], pace);
        this.holdCap[slot] = Math.max(this.holdCap[slot], Math.min(kind.maxStacks(), level));
        this.holdFade[slot] = Math.max(this.holdFade[slot], Math.max(1, fadeTicks));
        this.held = true;
    }

    /** Every active pool holds the marks it earns, at one pace whichever pools there are. */
    private void holdByPools() {
        for (EffectKind pool : POOLS) {
            if (this.has(pool)) {
                int fadeTicks = this.active.get(pool).fadeTicks();
                for (EffectKind debuff : EffectInteractions.earnedBy(pool)) {
                    this.hold(debuff, Effect.STACK_INTERVAL_TICKS, debuff.maxStacks(), fadeTicks);
                }
            }
        }
    }

    /** One tick of every hold: progress toward the next stack, which arrives at the hold's pace and lands under the level. */
    private void buildHeld() {
        for (EffectKind kind : EffectKind.values()) {
            int slot = kind.ordinal();
            this.heldNow[slot] = this.holdTicks[slot] > 0;
            if (this.holdTicks[slot] == 0) {
                this.holdProgress[slot] = 0f;
                continue;
            }
            float gathered = this.holdProgress[slot] + 1f / this.holdTicks[slot];
            // A pace's steps summed in floats can fall a rounding error short of the whole stack they make.
            int arrived = (int) (gathered + 1e-4f);
            this.holdProgress[slot] = gathered - arrived;
            this.tallies.arrived(kind, arrived);
            int stacks = Math.max(this.stacks(kind), Math.min(this.holdCap[slot], this.stacks(kind) + arrived));
            if (stacks > 0) {
                this.active.put(kind, this.countAt(kind, stacks, this.holdFade[slot]));
            }
            this.progress[slot] = 0f;
        }
    }

    /**
     * Whether something holds the active shared count {@code kind} now, so it loses nothing however long: a pool, a
     * field or an aura, rather than an application's own hold.
     */
    public boolean isHeld(EffectKind kind) {
        if (!this.has(kind) || !kind.isCount()) {
            return false;
        }
        Effect count = this.active.get(kind);
        return this.heldNow[kind.ordinal()] || count.isHolder() && count.remainingTicks() > 0;
    }

    /** How many sources keep a share of the active {@code kind}; {@code 0} when inactive or not kept in shares of stacks. */
    public int sources(EffectKind kind) {
        return this.has(kind) ? this.active.get(kind).stackShares().size() : 0;
    }

    /** Ends the active {@code kind} and tells whether there was one, for an effect that one hit spends. */
    public boolean consume(EffectKind kind) {
        return this.active.remove(kind) != null;
    }

    /** Lifts what {@code cleanse} names, in its order; the kinds something came off. */
    public List<EffectKind> lift(Cleanse cleanse) {
        List<EffectKind> lifted = cleanse.liftsOf(this.active.keySet());
        lifted.forEach(kind -> cleanse.leavesOf(this.active.remove(kind)).ifPresent(less -> this.active.put(kind, less)));
        return lifted;
    }

    /** Active kinds in enum order, as a snapshot, for UI markers. */
    public Set<EffectKind> activeKinds() {
        return this.active.isEmpty() ? EnumSet.noneOf(EffectKind.class) : EnumSet.copyOf(this.active.keySet());
    }

    /**
     * Ticks left on the active effect of {@code kind}, or until it next loses a stack: a shared count's hold, else its
     * fade step, and the first share to end of a kind in shares of stacks. Empty when none is active, for a pool, for a
     * count something holds, and for one that lasts for good.
     */
    public OptionalInt remainingTicks(EffectKind kind) {
        if (!this.hasClock(kind)) {
            return OptionalInt.empty();
        }
        Effect effect = this.active.get(kind);
        if (kind.isCount()) {
            return OptionalInt.of(effect.remainingTicks() > 0 ? effect.remainingTicks()
                    : Math.max(1, effect.fadeTicks() - (int) this.progress[kind.ordinal()]));
        }
        return OptionalInt.of(effect.stackShares().isEmpty() ? effect.remainingTicks() : effect.nextShareEnd());
    }

    /** The kinds an active effect currently keeps out, for the inspector. */
    public Set<EffectKind> blockedKinds() {
        return EffectInteractions.blockedBy(this.active.keySet());
    }

    /** The stack count of the active {@code kind}; {@code 0} when inactive or the kind does not stack. */
    public int stacks(EffectKind kind) {
        return this.has(kind) ? this.active.get(kind).stacks() : 0;
    }

    /** The active kind that keeps {@code kind} out now, if one does. */
    public Optional<EffectKind> keptOutBy(EffectKind kind) {
        return EffectInteractions.keptOutBy(kind, this.active.keySet());
    }

    /**
     * How full a pool or a chill is, from 0 to 1: a pool's fuel over what a top-up can fill it to, a chill's slow now.
     * Empty for every other kind.
     */
    public OptionalDouble fullness(EffectKind kind) {
        if (!this.has(kind)) {
            return OptionalDouble.empty();
        }
        Effect effect = this.active.get(kind);
        return switch (kind.rule().stacking()) {
            case POOL -> OptionalDouble.of(PoolBurner.fullnessOf(effect.fuelLevel()));
            case TIMED -> switch (effect.dynamics()) {
                case EffectDynamics.Slow _, EffectDynamics.GrowingSlow _ -> OptionalDouble.of(slowNow(effect));
                case EffectDynamics.OneClock _, EffectDynamics.Shares _ -> OptionalDouble.empty();
            };
            case COUNT, SHARES, DOSE -> OptionalDouble.empty();
        };
    }

    /** The ticks the active pool {@code kind} takes to burn out if nothing feeds it; empty for every other kind. */
    public OptionalInt burnoutTicks(EffectKind kind) {
        return this.has(kind) && kind.isFuelPool()
                ? OptionalInt.of(PoolBurner.ticksToBurnOut(this.active.get(kind).fuelLevel())) : OptionalInt.empty();
    }

    /**
     * The ticks the clock {@link #remainingTicks} reads started from: what it was authored for, or what is left if more,
     * and a fading count's step; empty for a kind with no clock.
     */
    public OptionalInt clockTicks(EffectKind kind) {
        if (!this.hasClock(kind)) {
            return OptionalInt.empty();
        }
        Effect effect = this.active.get(kind);
        if (kind.isCount() && effect.remainingTicks() == 0) {
            return OptionalInt.of(Math.max(1, effect.fadeTicks()));
        }
        return OptionalInt.of(Math.max(effect.authoredDurationTicks(), effect.remainingTicks()));
    }

    /** Whether the active {@code kind} runs down on a clock: not a pool, nor one that lasts for good or is held. */
    private boolean hasClock(EffectKind kind) {
        return this.has(kind) && !kind.isFuelPool() && !this.active.get(kind).isLasting() && !this.isHeld(kind);
    }

    /** The share of speed the active {@code kind} takes away now; {@code 0f} if it isn't active or doesn't slow. */
    public float slowNow(EffectKind kind) {
        return this.has(kind) ? slowNow(this.active.get(kind)) : 0f;
    }

    /** Whether a kind that stops the enemy is active. */
    public boolean isStopped() {
        for (EffectKind kind : EffectKind.stopping()) {
            if (this.active.containsKey(kind)) {
                return true;
            }
        }
        return false;
    }

    /** Whether any kind slows or stops the enemy now, or holds its speed down. */
    public boolean hinderTheWalk() {
        if (this.isStopped()) {
            return true;
        }
        for (Effect effect : this.active.values()) {
            if (slowNow(effect) > 0f) {
                return true;
            }
        }
        return false;
    }

    /** Whether no effect is active and nothing holds one, so the stats this object contributes cannot change on a tick. */
    public boolean isEmpty() {
        return this.active.isEmpty() && !this.held && !this.heldBefore;
    }

    /**
     * Adds every active effect's stat modifiers: each kind's {@link EffectKind#modifiersAt} for its stacks, a ceiling
     * on speed, the strongest slow's share of speed (and of cast speed, of a kind that slows casts) and a heal's
     * regeneration. Nothing here allocates.
     * <p>
     * A slow takes a share of the speed its carrier has, gains included, and only the strongest counts, across kinds
     * too. A speed ceiling is no such share: it holds speed to a share of base, the one answer to a speed gain.
     */
    public void contributeTo(StatAccumulator<EnemyStat> accumulator) {
        float strongestSlow = 0f;
        float strongestCastSlow = 0f;
        for (Map.Entry<EffectKind, Effect> entry : this.active.entrySet()) {
            this.contribute(entry.getKey(), entry.getValue(), accumulator);
            if (!entry.getKey().isSpeedCeiling()) {
                strongestSlow = Math.max(strongestSlow, slowNow(entry.getValue()));
            }
            if (entry.getKey().slowsCasts()) {
                strongestCastSlow = Math.max(strongestCastSlow, slowNow(entry.getValue()));
            }
        }
        if (strongestSlow > 0f) {
            accumulator.multiply(EnemyStat.MOVE_SPEED, 1f - strongestSlow);
        }
        if (strongestCastSlow > 0f) {
            accumulator.multiply(EnemyStat.CAST_SPEED, 1f - strongestCastSlow);
        }
    }

    private static void contribute(EffectKind kind, Effect effect, StatAccumulator<EnemyStat> accumulator) {
        switch (kind.rule().stacking()) {
            case COUNT -> kind.modifiersAt(effect.stacks()).applyTo(accumulator);
            case TIMED, POOL, DOSE -> kind.modifiersAt(1).applyTo(accumulator);
            // A heal's shares carry regeneration instead of stacks; a shield's carry neither.
            case SHARES -> {
                if (kind.maxStacks() > 0) {
                    kind.modifiersAt(effect.stacks()).applyTo(accumulator);
                } else {
                    accumulator.addFlat(EnemyStat.REGENERATION, effect.healPerTick());
                }
            }
        }
        if (kind.isSpeedCeiling()) {
            accumulator.capAtShareOfBase(EnemyStat.MOVE_SPEED, 1f - slowNow(effect));
        }
    }

    /** The slow that counts now: of equals, the first in kind order. */
    private Optional<Effect> strongestSlow() {
        return this.active.values().stream()
                .filter(effect -> !effect.kind().isSpeedCeiling() && slowNow(effect) > 0f)
                .reduce((a, b) -> slowNow(b) > slowNow(a) ? b : a);
    }

    /** What the active {@code kind} alone adds to the stats now, for a breakdown: its modifiers, its slow if that counts. */
    public void contributionOf(EffectKind kind, StatAccumulator<EnemyStat> accumulator) {
        if (!this.has(kind)) {
            return;
        }
        Effect effect = this.active.get(kind);
        contribute(kind, effect, accumulator);
        this.strongestSlow().filter(effect::equals)
                .ifPresent(slow -> accumulator.multiply(EnemyStat.MOVE_SPEED, 1f - slowNow(slow)));
        if (kind.slowsCasts()) {
            accumulator.multiply(EnemyStat.CAST_SPEED, 1f - slowNow(effect));
        }
    }

    /** {@link #tick(float)} for an enemy that did not move. */
    public void tick() {
        this.tick(0f);
    }

    /**
     * Applies one tick of damage-over-time, then counts every duration down and removes what expired.
     * {@code cellsMoved} is how far the enemy walked this tick, which a bleed turns into damage.
     */
    public void tick(float cellsMoved) {
        this.tick(cellsMoved, PeriodicDamageListener.none());
    }

    /** {@link #tick(float)}, telling {@code listener} which effect deals each part of the tick's damage. */
    public void tick(float cellsMoved, PeriodicDamageListener listener) {
        this.holdByPools();
        if (this.held || this.heldBefore) {
            this.buildHeld();
        }
        this.heldBefore = this.held;
        List<EffectKind> expired = new ArrayList<>();
        for (Map.Entry<EffectKind, Effect> entry : this.active.entrySet()) {
            EffectKind kind = entry.getKey();
            Effect effect = entry.getValue();
            Optional<Effect> next = switch (effect.dynamics()) {
                case EffectDynamics.Stacks _ -> this.tickCount(effect);
                case EffectDynamics.FuelPool pool -> {
                    listener.dealing(kind);
                    yield PoolBurner.burned(effect, pool);
                }
                case EffectDynamics.Distance distance -> {
                    listener.dealing(kind);
                    this.bleed(effect, distance, cellsMoved);
                    yield countDown(effect);
                }
                case EffectDynamics.Dose dose -> {
                    listener.dealing(kind);
                    this.irradiate(effect, dose);
                    yield countDown(effect.withDynamics(dose.decayed()));
                }
                case EffectDynamics.Shares _ -> effect.afterTicks(1);
                case EffectDynamics.Flag _, EffectDynamics.Encasing _, EffectDynamics.Slow _,
                     EffectDynamics.GrowingSlow _, EffectDynamics.TurnPool _ -> countDown(effect);
            };
            // What runs out keeps its last state until it is removed below.
            entry.setValue(next.orElse(effect));
            if (next.isEmpty()) {
                expired.add(kind);
            }
        }
        expired.forEach(this.active::remove);
        if (this.held) {
            Arrays.fill(this.holdTicks, 0);
            Arrays.fill(this.holdCap, 0);
            Arrays.fill(this.holdFade, 0);
            this.held = false;
        }
    }

    /** Runs a timer down by a tick; empty once it runs out. */
    private static Optional<Effect> countDown(Effect effect) {
        if (effect.isLasting()) {
            return Optional.of(effect);
        }
        int remaining = effect.remainingTicks() - 1;
        return remaining <= 0 ? Optional.empty() : Optional.of(effect.withRemainingTicks(remaining));
    }

    /** Deals the damage owed for {@code cellsMoved}, keeping the part of a unit that is not yet whole. */
    private void bleed(Effect bleeding, EffectDynamics.Distance distance, float cellsMoved) {
        int slot = bleeding.kind().ordinal();
        float owed = this.progress[slot] + distance.perCell().amount() * cellsMoved;
        int whole = (int) owed;
        this.progress[slot] = owed - whole;
        if (whole > 0) {
            bleeding.sink().apply(new Damage(whole, distance.perCell().type()));
        }
    }

    /** Deals this tick's part of a dose, keeping the part of a unit that is not yet whole. */
    private void irradiate(Effect dosed, EffectDynamics.Dose dose) {
        int slot = dosed.kind().ordinal();
        float owed = this.progress[slot] + dose.perTick();
        int whole = (int) owed;
        this.progress[slot] = owed - whole;
        if (whole > 0) {
            dosed.sink().apply(new Damage(whole, dose.type()));
        }
    }

    /**
     * A shared count loses nothing while a holder holds it or its hold runs; after that it falls one stack each time
     * its fade step fills, the first a whole step after the hold, and ends at no stacks.
     */
    private Optional<Effect> tickCount(Effect count) {
        int slot = count.kind().ordinal();
        if (this.heldNow[slot] || count.remainingTicks() > 0) {
            this.progress[slot] = 0f;
            return Optional.of(count.remainingTicks() > 0 && !count.isLasting() ? count.withRemainingTicks(count.remainingTicks() - 1) : count);
        }
        int step = Math.max(1, count.fadeTicks());
        float gathered = this.progress[slot] + 1f;
        int stacks = count.stacks();
        while (gathered >= step && stacks > 0) {
            gathered -= step;
            stacks--;
        }
        if (stacks == 0) {
            this.progress[slot] = 0f;
            return Optional.empty();
        }
        this.progress[slot] = gathered;
        return Optional.of(stacks == count.stacks() ? count : count.withStacks(stacks, 0));
    }
}
