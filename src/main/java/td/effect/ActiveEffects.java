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

    /** The cells a bleed counts for a tick at least. */
    private static final float BLEED_LEAST_CELLS = Effect.BLEED_LEAST_PACE / TickRate.TICKS_PER_SECOND;

    private static final List<EffectKind> POOLS = Arrays.stream(EffectKind.values()).filter(EffectKind::isFuelPool).toList();

    private final Map<EffectKind, Effect> active = new EnumMap<>(EffectKind.class);
    private final Tallies tallies = new Tallies();
    /** Per kind, progress that is not yet a whole step: towards a shared count's next lost stack, or a bleed's next unit. */
    private final float[] progress = new float[EffectKind.values().length];
    private final CountHolds holds = new CountHolds();

    /**
     * Applies {@code effect} unless an active effect keeps its kind out (see {@link EffectInteractions}), or it is a
     * shield that would hold nothing: whether what they add to the stats ({@link #contributeTo}) may have changed.
     */
    public boolean apply(Effect effect) {
        EffectKind kind = effect.kind();
        boolean holdsNothing = kind == EffectKind.SHIELD && effect.shieldRemaining() <= 0f;
        if (holdsNothing || EffectInteractions.blocks(this.active.keySet(), kind)) {
            return false;
        }
        this.tallies.arrived(kind, effect.stacks());
        boolean had = this.has(kind);
        Effect before = this.active.get(kind);
        // Each rule joins the effect there with the one coming in; with none there, what comes in holds.
        switch (kind.rule().stacking()) {
            case POOL -> this.applyPool(effect);
            case COUNT -> this.applyCount(effect);
            case SHARES -> this.active.merge(kind, effect, StackingRules::joined);
            case DOSE -> this.active.merge(kind, effect, StackingRules::dosed);
            case TIMED -> this.active.merge(kind, effect, StackingRules::timed);
        }
        // Only a kind that was on already leaves every other kind as it was.
        return !had || !this.has(kind) || !EffectContribution.same(kind, before, this.active.get(kind));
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
        ShieldPool.Hit hit = shield.shieldPool().hitBy(meet, raw, worth);
        this.putShield(shield, hit.left());
        return hit.absorbed();
    }

    /** Holds the shares of {@code shield} still standing; with none standing, the shield is gone. */
    private void putShield(Effect shield, ShieldPool left) {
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
        this.holds.give(kind, ticksPerStack, level, fadeTicks);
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
            int arrived = this.holds.built(kind);
            if (!this.holds.holds(kind)) {
                continue;
            }
            this.tallies.arrived(kind, arrived);
            int stacks = Math.max(this.stacks(kind), Math.min(this.holds.levelOf(kind), this.stacks(kind) + arrived));
            if (stacks > 0) {
                this.active.put(kind, this.countAt(kind, stacks, this.holds.fadeTicksOf(kind)));
            }
            this.progress[kind.ordinal()] = 0f;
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
        return this.holds.holds(kind) || count.isHolder() && count.remainingTicks() > 0;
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
                case EffectDynamics.Slow _, EffectDynamics.GrowingSlow _ -> OptionalDouble.of(EffectContribution.slowNow(effect));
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
        return this.has(kind) ? EffectContribution.slowNow(this.active.get(kind)) : 0f;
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
            if (EffectContribution.slowNow(effect) > 0f) {
                return true;
            }
        }
        return false;
    }

    /** Whether no effect is active and nothing holds one, so the stats this object contributes cannot change on a tick. */
    public boolean isEmpty() {
        return this.active.isEmpty() && this.holds.isIdle();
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
        EffectContribution.addAll(this.active, accumulator);
    }

    /** What the active {@code kind} alone adds to the stats now, for a breakdown: its modifiers, its slow if that counts. */
    public void contributionOf(EffectKind kind, StatAccumulator<EnemyStat> accumulator) {
        if (this.has(kind)) {
            EffectContribution.addAlone(this.active.get(kind), this.active.values(), accumulator);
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
        if (!this.holds.isIdle()) {
            this.buildHeld();
        }
        this.holds.remember();
        List<EffectKind> expired = new ArrayList<>();
        for (Map.Entry<EffectKind, Effect> entry : this.active.entrySet()) {
            EffectKind kind = entry.getKey();
            Effect effect = entry.getValue();
            Optional<Effect> next = switch (effect.dynamics()) {
                case EffectDynamics.Stacks _ -> this.tickCount(effect);
                case FuelPool pool -> {
                    listener.dealing(kind);
                    yield PoolBurner.burned(effect, pool);
                }
                case EffectDynamics.Distance distance -> {
                    listener.dealing(kind);
                    this.bleed(effect, distance, cellsMoved);
                    yield EffectTimes.after(effect, 1);
                }
                case EffectDynamics.Dose dose -> {
                    listener.dealing(kind);
                    this.irradiate(effect, dose);
                    yield EffectTimes.after(effect.withDynamics(dose.decayed()), 1);
                }
                case EffectDynamics.Shares _, EffectDynamics.Flag _, EffectDynamics.Encasing _, EffectDynamics.Slow _,
                     EffectDynamics.GrowingSlow _, EffectDynamics.TurnPool _ -> EffectTimes.after(effect, 1);
            };
            // What runs out keeps its last state until it is removed below.
            entry.setValue(next.orElse(effect));
            if (next.isEmpty()) {
                expired.add(kind);
            }
        }
        expired.forEach(this.active::remove);
        this.holds.clear();
    }

    /** Deals the damage owed for {@code cellsMoved}, or for the least a bleed counts, keeping the part of a unit that is not yet whole. */
    private void bleed(Effect bleeding, EffectDynamics.Distance distance, float cellsMoved) {
        int slot = bleeding.kind().ordinal();
        float owed = this.progress[slot] + distance.perCell().amount() * Math.max(cellsMoved, BLEED_LEAST_CELLS);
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
            dosed.sink().apply(Damage.trueDamage(dose.type(), whole));
        }
    }

    /**
     * A shared count loses nothing while a holder holds it or its hold runs; after that it falls one stack each time
     * its fade step fills, the first a whole step after the hold, and ends at no stacks.
     */
    private Optional<Effect> tickCount(Effect count) {
        int slot = count.kind().ordinal();
        if (this.holds.holds(count.kind()) || count.remainingTicks() > 0) {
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
