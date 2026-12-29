package td.effect;

import td.damage.AttackOrigin;
import td.damage.Damage;
import td.damage.DamageType;
import td.damage.DamageUnits;
import td.util.TickRate;

import java.util.List;
import java.util.Set;

/**
 * A timed modifier on a live enemy, from a tower hit or an enemy ability: what every effect has (its
 * kind, the time it has left, the time it was authored for, the sink its damage goes through, and who
 * put it on), plus the state of its family ({@link EffectDynamics}), which carries only its own data.
 * <p>
 * {@link #authoredDurationTicks} never counts down, so progress through the effect's life can be
 * computed. {@link #origin} is who put it on, for an effect that must tell its applier from other
 * attackers. The family accessors below give the identity value for an effect of another family.
 */
public record Effect(EffectKind kind, int remainingTicks, int authoredDurationTicks, DamageSink sink,
                     AttackOrigin origin, EffectDynamics dynamics) {

    /** An effect kept in shares always has its last share's time, so the two can never disagree. */
    public Effect {
        remainingTicks = switch (dynamics) {
            case EffectDynamics.Shares shares -> shares.remainingTicks();
            case EffectDynamics.OneClock _ -> remainingTicks;
        };
    }

    /** A burn or poison earns a stack this often while it lasts: one every half second. */
    static final int STACK_INTERVAL_TICKS = 10;
    /** Every application of a shared count holds it this long: it loses nothing until then. */
    public static final int HOLD_TICKS = Math.round(5 * TickRate.TICKS_PER_SECOND);
    /** Once nothing holds a shared count, it loses a stack this often: one per second. */
    public static final int FADE_STEP_TICKS = Math.round(TickRate.TICKS_PER_SECOND);
    /** A duration that never runs out: the effect holds until it breaks, something removes it, or its carrier dies. */
    public static final int LASTING_TICKS = Integer.MAX_VALUE;
    public static final int BLEED_TICKS = Math.round(4 * TickRate.TICKS_PER_SECOND);
    /** The pace a Bleed counts at least, in cells a second, so what holds an enemy never stops its Bleed. */
    public static final float BLEED_LEAST_PACE = 1f;
    private static final EffectDynamics FLAG = new EffectDynamics.Flag();

    /** Takes {@code strength} of base speed away for {@code durationTicks} (0.5 is half speed). */
    public static Effect chill(float strength, int durationTicks, DamageSink sink) {
        return of(EffectKind.CHILL, durationTicks, sink, new EffectDynamics.Slow(strength));
    }

    public static Effect freeze(int durationTicks, DamageSink sink) {
        return freeze(durationTicks, IceKind.FROST, sink);
    }

    /** A freeze of {@code ice}: one in ruby also holds what is immune to freezing. */
    public static Effect freeze(int durationTicks, IceKind ice, DamageSink sink) {
        return of(EffectKind.FREEZE, durationTicks, sink, new EffectDynamics.Encasing(ice));
    }

    /** Stops the enemy for {@code durationTicks}. */
    public static Effect dazed(int durationTicks, DamageSink sink) {
        return timed(EffectKind.DAZED, durationTicks, sink);
    }

    /**
     * {@code fuel} for the enemy's burn, which deals all of it over a time that grows with what the pool holds; each
     * stack it earns lowers resilience by one for good.
     */
    public static Effect burn(Damage fuel, DamageSink sink) {
        return pool(EffectKind.BURN, fuel, sink, FuelHeir.none());
    }

    /**
     * {@code fuel} for a second pool of its own, so it stacks with a burn: damage, and each stack it earns lowers
     * spirit by one for good.
     */
    public static Effect poison(Damage fuel, DamageSink sink) {
        return pool(EffectKind.POISON, fuel, sink, FuelHeir.none());
    }

    /**
     * {@code fuel} for a third pool of its own: it stacks with burn and poison, burns what is immune to fire, and earns
     * Sickened as well as Scorched.
     */
    public static Effect soulfire(Damage fuel, DamageSink sink) {
        return pool(EffectKind.SOULFIRE, fuel, sink, FuelHeir.none());
    }

    /** {@code fuel} for the pool of {@code kind}, passing to {@code heir} once its carrier dies; it lasts until burned. */
    public static Effect pool(EffectKind kind, Damage fuel, DamageSink sink, FuelHeir heir) {
        return of(kind, LASTING_TICKS, sink, FuelPool.started(fuel, sink, heir, STACK_INTERVAL_TICKS,
                FADE_STEP_TICKS));
    }

    /** Absorbs up to {@code units} of damage while active, then breaks. Shields of two sources ({@link #from}) stack. */
    public static Effect shield(float units, int durationTicks, DamageSink sink) {
        return of(EffectKind.SHIELD, durationTicks, sink, new ShieldPool(
                List.of(ShieldShare.cast(units, durationTicks))));
    }

    /** Untargetable while active. */
    public static Effect invisible(int durationTicks, DamageSink sink) {
        return timed(EffectKind.INVISIBLE, durationTicks, sink);
    }

    /** Faster while active. */
    public static Effect sprinting(int durationTicks, DamageSink sink) {
        return timed(EffectKind.SPRINTING, durationTicks, sink);
    }

    /** Twice as fast while active. */
    public static Effect hastened(int durationTicks, DamageSink sink) {
        return timed(EffectKind.HASTENED, durationTicks, sink);
    }

    /** {@code stacks} more stacks of magic resist. */
    public static Effect spellproof(int stacks) {
        return counting(EffectKind.SPELLPROOF, stacks);
    }

    /** Magic resist held at {@code stacks} for {@code holdTicks}: a holder, so staying under it longer never adds. */
    public static Effect spellproofHeld(int stacks, int holdTicks, DamageSink sink) {
        return new Effect(EffectKind.SPELLPROOF, holdTicks, holdTicks, sink, AttackOrigin.none(),
                new EffectDynamics.Stacks(stacks, FADE_STEP_TICKS, true));
    }

    /**
     * Less damage taken, held at {@code stacks} for {@code holdTicks}: a holder, so its applications never add, however
     * often they come, and of two the higher holds.
     */
    public static Effect resolve(int stacks, int holdTicks, DamageSink sink) {
        return new Effect(EffectKind.RESOLVE, holdTicks, holdTicks, sink, AttackOrigin.none(),
                new EffectDynamics.Stacks(stacks, FADE_STEP_TICKS, true));
    }

    /** Far more armor, resilience, tenacity, spirit and magic resist while active. */
    public static Effect unyielding(int durationTicks, DamageSink sink) {
        return timed(EffectKind.UNYIELDING, durationTicks, sink);
    }

    /** Targetable again while active, even through invisibility, which it also keeps out. */
    public static Effect revealed(int durationTicks, DamageSink sink) {
        return timed(EffectKind.REVEALED, durationTicks, sink);
    }

    /**
     * {@code stacks} more of the shared count {@code kind}, held for {@link #HOLD_TICKS} and then lost a stack every
     * {@link #FADE_STEP_TICKS}.
     */
    public static Effect counting(EffectKind kind, int stacks) {
        if (!kind.isCount()) {
            throw new IllegalArgumentException(kind + " is not a shared count");
        }
        return of(kind, HOLD_TICKS, DamageSink.none(), new EffectDynamics.Stacks(stacks, FADE_STEP_TICKS, false));
    }

    /** {@code stacks} more points of lost resilience. */
    public static Effect scorched(int stacks) {
        return counting(EffectKind.SCORCHED, stacks);
    }

    /** {@code stacks} more points of lost spirit. */
    public static Effect sickened(int stacks) {
        return counting(EffectKind.SICKENED, stacks);
    }

    /** A share of extra damage taken worth {@code stacks}, for {@code durationTicks}. */
    public static Effect vulnerable(int stacks, int durationTicks, DamageSink sink) {
        return shares(EffectKind.VULNERABLE, stacks, durationTicks, sink);
    }

    /** {@code stacks} more of lost armor, five points each. */
    public static Effect sundered(int stacks) {
        return counting(EffectKind.SUNDERED, stacks);
    }

    /**
     * A share of the stat debuff {@code kind} worth {@code stacks}, for {@code durationTicks}; a source's own share is
     * refreshed by its next.
     */
    public static Effect shares(EffectKind kind, int stacks, int durationTicks, DamageSink sink) {
        if (kind.rule().stacking() != EffectStacking.SHARES || kind.maxStacks() == 0) {
            throw new IllegalArgumentException(kind + " is not kept in shares of stacks");
        }
        return of(kind, durationTicks, sink, new EffectDynamics.StackShares(
                List.of(new StackShare(AttackOrigin.none(), stacks, durationTicks))));
    }

    /** A hex of {@code kind} for {@code durationTicks}; what it pays out goes through {@code sink}. */
    public static Effect hex(EffectKind kind, int durationTicks, DamageSink sink) {
        if (kind.category() != EffectCategory.HEX || kind == EffectKind.BACKLASH) {
            throw new IllegalArgumentException(kind + " is not a hex without a pool");
        }
        return timed(kind, durationTicks, sink);
    }

    /** Backlash for {@code durationTicks}: the next {@code units} that would heal or shield it strike it through {@code sink}. */
    public static Effect backlash(int durationTicks, float units, DamageSink sink) {
        return of(EffectKind.BACKLASH, durationTicks, sink, new EffectDynamics.TurnPool(units));
    }

    /**
     * The Blight hex: a slow that grows, from {@code start}, by {@code slowPerTick} with every tick it runs, never below
     * {@code floor}. What lengthens or shortens it as it is applied changes how far it grows.
     */
    public static Effect blight(int durationTicks, float slowPerTick, float start, float floor, DamageSink sink) {
        return of(EffectKind.BLIGHT, durationTicks, sink, new EffectDynamics.GrowingSlow(slowPerTick, start, floor));
    }

    /** Its abilities don't fire for {@code durationTicks}. */
    public static Effect silenced(int durationTicks, DamageSink sink) {
        return timed(EffectKind.SILENCED, durationTicks, sink);
    }

    /** No regeneration above zero for {@code durationTicks}. */
    public static Effect withered(int durationTicks, DamageSink sink) {
        return timed(EffectKind.WITHERED, durationTicks, sink);
    }

    /** Stuck in amber until it dies or sheds it. */
    public static Effect ambered(DamageSink sink) {
        return timed(EffectKind.AMBERED, LASTING_TICKS, sink);
    }

    /** Soaked for {@code durationTicks}. */
    public static Effect wet(int durationTicks, DamageSink sink) {
        return timed(EffectKind.WET, durationTicks, sink);
    }

    /** Its speed is held to a share of its base, whatever raises it, for {@code durationTicks}. */
    public static Effect anchored(int durationTicks, DamageSink sink) {
        return timed(EffectKind.ANCHORED, durationTicks, sink);
    }

    /** {@code stacks} more steps of lost magic resist. */
    public static Effect unraveled(int stacks) {
        return counting(EffectKind.UNRAVELED, stacks);
    }

    /** {@code stacks} more Toll. */
    public static Effect toll(int stacks) {
        return counting(EffectKind.TOLL, stacks);
    }

    /** Takes {@code strength} of speed away for {@code durationTicks}: the field's slow. */
    public static Effect dragged(float strength, int durationTicks, DamageSink sink) {
        return of(EffectKind.DRAGGED, durationTicks, sink, new EffectDynamics.Slow(strength));
    }

    /** Heals, shields and rewinds are worth nothing for {@code durationTicks}. */
    public static Effect deadZone(int durationTicks, DamageSink sink) {
        return timed(EffectKind.DEAD_ZONE, durationTicks, sink);
    }

    /** For {@code durationTicks}, what is put on it lasts longer and its fuel comes in stronger. */
    public static Effect aged(int durationTicks, DamageSink sink) {
        return timed(EffectKind.AGES, durationTicks, sink);
    }

    /**
     * One Bleed: physical damage for every cell the enemy travels while it lasts ({@link #BLEED_TICKS}, whoever applies it),
     * {@code damagePerCell} (in damage units) each, and never for fewer than {@link #BLEED_LEAST_PACE} gives. It adds to every other Bleed there.
     */
    public static Effect bleeding(int damagePerCell, int durationTicks, DamageSink sink) {
        return of(EffectKind.BLEEDING, durationTicks, sink, new EffectDynamics.Bleeds(
                List.of(Bleed.of(sink, Damage.physical(damagePerCell), durationTicks))));
    }

    /** A share of lost plating worth {@code stacks}, for {@code durationTicks}. */
    public static Effect cracked(int stacks, int durationTicks, DamageSink sink) {
        return shares(EffectKind.CRACKED, stacks, durationTicks, sink);
    }

    /** A share of lost insulation worth a stack, for {@code durationTicks}. */
    public static Effect singed(int durationTicks, DamageSink sink) {
        return shares(EffectKind.SINGED, 1, durationTicks, sink);
    }

    /** Stuck in tar for {@code durationTicks}. */
    public static Effect tarred(float strength, int durationTicks, DamageSink sink) {
        return of(EffectKind.TARRED, durationTicks, sink, new EffectDynamics.Slow(strength));
    }

    /** A share worth a stack: crits find it more often and hit it harder while it lasts. */
    public static Effect exposed(int durationTicks, DamageSink sink) {
        return shares(EffectKind.EXPOSED, 1, durationTicks, sink);
    }

    /** Extra damage from every tower, and the preferred target of towers that pick one. */
    public static Effect priority(int durationTicks, DamageSink sink) {
        return timed(EffectKind.PRIORITY, durationTicks, sink);
    }

    /**
     * Radiation: {@code pointsPerSecond} of true physical damage that halves every {@code halfLifeTicks}, and lasts until it is
     * spent; a second dose adds to what is left of the first.
     */
    public static Effect irradiated(float pointsPerSecond, int halfLifeTicks, DamageSink sink) {
        EffectDynamics.Dose dose = new EffectDynamics.Dose(DamageType.PHYSICAL,
                DamageUnits.ofPoints(pointsPerSecond) / TickRate.TICKS_PER_SECOND, halfLifeTicks);
        return of(EffectKind.IRRADIATED, dose.ticksLeft(), sink, dose);
    }

    /** {@code kind} for {@code durationTicks}, nothing to it but its time: only a kind with no factory of its own. */
    public static Effect timed(EffectKind kind, int durationTicks, DamageSink sink) {
        return of(kind, durationTicks, sink, FLAG);
    }

    private static Effect of(EffectKind kind, int durationTicks, DamageSink sink, EffectDynamics dynamics) {
        return new Effect(kind, durationTicks, durationTicks, sink, AttackOrigin.none(), dynamics);
    }

    /**
     * Adds {@code healPerTick} to regeneration while it lasts. Not a negative {@code damagePerTick}: damage clamps
     * at zero, and a heal credits nobody. Heals from different sources ({@link #from}) add up.
     */
    public static Effect heal(int healPerTick, int durationTicks, DamageSink sink) {
        return of(EffectKind.HEAL, durationTicks, sink,
                new EffectDynamics.HealOverTime(List.of(new HealShare(AttackOrigin.none(), healPerTick, durationTicks))));
    }

    /** This effect as put on by {@code origin}: what tells one source's heal from another's. */
    public Effect from(AttackOrigin origin) {
        return new Effect(this.kind, this.remainingTicks, this.authoredDurationTicks, this.sink, origin,
                this.dynamics.from(origin));
    }

    /** The share of speed a growing slow takes away now, from the time it has run; {@code 0f} for any other family. */
    public float grownSlow() {
        return this.dynamics.grownSlow(this.authoredDurationTicks - this.remainingTicks);
    }

    /** The share of speed this slow takes away at full strength; {@code 0f} for a kind that doesn't slow. */
    public float slowStrength() {
        return this.dynamics.slowStrength(this.kind.rule().slowPerStack());
    }

    /** The fuel a pool still holds, in damage units: what it will still deal. {@code 0f} for any other kind. */
    public float fuelLevel() {
        return FuelContribution.level(this.fuel());
    }

    /** A pool's contributions, one per source; empty for any other family. */
    List<FuelContribution> fuel() {
        return switch (this.dynamics) {
            case EffectDynamics.OneClock one -> one.fuel();
            case EffectDynamics.Shares _ -> List.of();
        };
    }

    /** The ice a freeze is made of; {@link IceKind#FROST} for any other family. */
    public IceKind ice() {
        return this.dynamics.ice();
    }

    /** Whether an enemy immune to {@code immunities} keeps this effect off: a ruby freeze still holds. */
    public boolean isKeptOffBy(Set<EffectKind> immunities) {
        return immunities.contains(this.kind) && !this.ice().holdsTheImmune();
    }

    /** A stacking kind's stack count: a count's own, what its shares are worth together up to the cap, or how many Bleeds. */
    public int stacks() {
        return this.dynamics.stacks(this.kind.maxStacks());
    }

    /** The ticks a shared count takes to lose each stack once nothing holds it; {@code 0} for any other family. */
    public int fadeTicks() {
        return switch (this.dynamics) {
            case EffectDynamics.OneClock one -> one.fadeTicks();
            case EffectDynamics.Shares _ -> 0;
        };
    }

    /** Whether a shared count came from a holder, which holds it at its level rather than adding. */
    public boolean isHolder() {
        return switch (this.dynamics) {
            case EffectDynamics.OneClock one -> one.held();
            case EffectDynamics.Shares _ -> false;
        };
    }

    /** Each source's share of a stat debuff kept in shares; empty for any other family. */
    public List<StackShare> stackShares() {
        return this.shareOfStacks().shares();
    }

    /** The ticks until the first share of a stat debuff kept in shares ends; {@code 0} for any other family. */
    public int nextShareEnd() {
        return this.shareOfStacks().nextEnd();
    }

    /** What a shield's pool has left, in damage units. */
    public float shieldRemaining() {
        return this.shields().remaining();
    }

    public float shieldMax() {
        return this.shields().max();
    }

    /** Each source's heal; empty for any other family. */
    public List<HealShare> healShares() {
        return this.heals().shares();
    }

    /** Each source's shield; empty for any other family. */
    public List<ShieldShare> shieldShares() {
        return this.shields().shares();
    }

    /** Every Bleed of it, the oldest first; empty for any other family. */
    public List<Bleed> bleeds() {
        return switch (this.dynamics) {
            case EffectDynamics.Bleeds bleeding -> bleeding.bleeds();
            case EffectDynamics.Shares _, EffectDynamics.OneClock _ -> List.of();
        };
    }

    /** What every source's heal adds to regeneration together, in damage units a tick. */
    public int healPerTick() {
        return this.heals().perTick();
    }

    /** Its shares of a stat debuff; none for any other family. */
    EffectDynamics.StackShares shareOfStacks() {
        return switch (this.dynamics) {
            case EffectDynamics.Shares shares -> shares.stackShares();
            case EffectDynamics.OneClock _ -> EffectDynamics.StackShares.none();
        };
    }

    /** Its heal shares; none for any other family. */
    EffectDynamics.HealOverTime heals() {
        return switch (this.dynamics) {
            case EffectDynamics.Shares shares -> shares.heals();
            case EffectDynamics.OneClock _ -> EffectDynamics.HealOverTime.none();
        };
    }

    /** Its Bleeds as one value; none for any other family. */
    EffectDynamics.Bleeds bleeding() {
        return new EffectDynamics.Bleeds(this.bleeds());
    }

    /** Its shield shares; none for any other family. */
    ShieldPool shields() {
        return switch (this.dynamics) {
            case EffectDynamics.Shares shares -> shares.shields();
            case EffectDynamics.OneClock _ -> ShieldPool.none();
        };
    }

    /** Narrows a shield to one damage type; the other passes through. */
    public Effect withShieldRestrictedTo(DamageType type) {
        return this.withDynamics(this.shieldPool().restrictedTo(type));
    }

    /** A shield's pool, for what only a shield does. */
    ShieldPool shieldPool() {
        return switch (this.dynamics) {
            case ShieldPool shield -> shield;
            case EffectDynamics.Shares _, EffectDynamics.OneClock _ -> throw this.wrongFamily("a shield");
        };
    }

    /**
     * Whether it lasts for good rather than for a time: one authored so, or a shield one of whose shares holds until
     * broken.
     */
    public boolean isLasting() {
        return this.remainingTicks == LASTING_TICKS;
    }

    /** This effect on one clock with {@code remainingTicks} left; a heal or a shield keeps a clock per share instead. */
    Effect withRemainingTicks(int remainingTicks) {
        return switch (this.dynamics) {
            case EffectDynamics.Shares _ -> throw this.wrongFamily("on one clock");
            case EffectDynamics.OneClock one -> new Effect(this.kind, remainingTicks, this.authoredDurationTicks,
                    this.sink, this.origin, one);
        };
    }

    /**
     * This effect at {@code factor}, as tenacity makes it come in: the amount it holds, so a pool of fuel burns shorter
     * and deals less, or else its time.
     */
    public Effect retimedBy(float factor) {
        return EffectTimes.scaled(this, factor);
    }

    /** The same count with a new stack count and {@code remainingTicks} of its hold left. */
    Effect withStacks(int stacks, int remainingTicks) {
        return new Effect(this.kind, remainingTicks, this.authoredDurationTicks, this.sink, this.origin,
                this.stacksFamily().withStacks(stacks));
    }

    /** The same count losing a stack every {@code fadeTicks} once nothing holds it. */
    public Effect withFadeTicks(int fadeTicks) {
        return this.withDynamics(this.stacksFamily().withFadeTicks(fadeTicks));
    }

    /** This effect holding {@code dynamics} of its own family, as it is otherwise. */
    Effect withDynamics(EffectDynamics dynamics) {
        return new Effect(this.kind, this.remainingTicks, this.authoredDurationTicks, this.sink, this.origin, dynamics);
    }

    private EffectDynamics.Stacks stacksFamily() {
        return switch (this.dynamics) {
            case EffectDynamics.Stacks stacks -> stacks;
            case EffectDynamics.OneClock _, EffectDynamics.Shares _ -> throw this.wrongFamily("a stack count");
        };
    }

    /** What asking this effect for what only {@code expected} has throws. */
    IllegalStateException wrongFamily(String expected) {
        return new IllegalStateException(this.kind + " is not " + expected);
    }
}
