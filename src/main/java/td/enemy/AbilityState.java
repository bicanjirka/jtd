package td.enemy;

import td.damage.AttackOrigin;
import td.util.RandomSource;
import td.util.ThreadConfined;

/**
 * A live mob's mutable bookkeeping for one {@link Ability}: periodic countdowns, fire-once flags
 * and re-arm state. The {@link Ability} itself stays immutable and shared.
 */
@ThreadConfined(value = ThreadConfined.Owner.ENCLOSING)
public final class AbilityState {

    /**
     * Who an effect this ability puts on comes from: one source per mob and ability, so a per-source kind such as a
     * heal adds up across casters and only refreshes on a recast.
     */
    private final AttackOrigin source = AttackOrigin.fresh();

    private int ticksRemaining;
    /** The game tick before which it rests after firing; it never rests at first. */
    private int restingUntil;
    private int answered;
    private boolean fired;
    private boolean waitingForReset;
    private boolean armed;
    private boolean momentDrawn;

    private AbilityState(int ticksRemaining) {
        this.ticksRemaining = ticksRemaining;
    }

    public static AbilityState forTrigger(AbilityTrigger trigger) {
        return new AbilityState(initialTicksRemaining(trigger));
    }

    private static int initialTicksRemaining(AbilityTrigger trigger) {
        return switch (trigger) {
            case PeriodicTrigger t -> t.intervalTicks();
            case OnceTrigger t -> t.delayTicks();
            case HealthThresholdTrigger t -> 0;
            case OnDeathTrigger t -> 0;
            case TimeSinceLastHitTrigger t -> 0;
            case OnCriticalHitTakenTrigger t -> 0;
            case OnFirstDamageTakenTrigger t -> 0;
            case OnDodgeTrigger t -> 0;
            case KinFallenTrigger t -> t.afterTicks();
            case OnFreezeTrigger t -> 0;
            case EffectEndedTrigger t -> 0;
            case KinFallenNearbyTrigger t -> 0;
            case PhaseBeganTrigger t -> 0;
            case ShieldBrokenTrigger t -> 0;
            case CandlesLitTrigger t -> 0;
            case CrossingTrigger t -> 0;
            case ShadowCaughtTrigger t -> 0;
        };
    }

    /**
     * The first time it runs, moves a once-trigger with a window to a moment drawn from it; afterwards, and for any
     * other trigger, does nothing. Drawn on the mob's first live tick rather than at its birth, so a mob built only
     * to be shown draws nothing from the game's random.
     */
    void drawMoment(AbilityTrigger trigger, RandomSource random) {
        if (this.momentDrawn) {
            return;
        }
        this.momentDrawn = true;
        int window = switch (trigger) {
            case OnceTrigger once -> once.latestTicks() - once.delayTicks();
            case PeriodicTrigger _, HealthThresholdTrigger _, OnDeathTrigger _, TimeSinceLastHitTrigger _,
                 OnCriticalHitTakenTrigger _, OnFirstDamageTakenTrigger _, OnDodgeTrigger _, KinFallenTrigger _,
                 OnFreezeTrigger _, EffectEndedTrigger _, KinFallenNearbyTrigger _, PhaseBeganTrigger _,
                 ShieldBrokenTrigger _, CandlesLitTrigger _, CrossingTrigger _, ShadowCaughtTrigger _ -> 0;
        };
        if (window > 0) {
            this.ticksRemaining += random.nextIndex(window + 1);
        }
    }

    /** How much of its interval an ability on {@code trigger} has waited, 0 to 1; 0 for one that fires by no interval in {@code phase}. */
    float waited(AbilityTrigger trigger, int phase) {
        return switch (trigger) {
            case PeriodicTrigger every when every.runsIn(phase) -> 1f - (float) this.ticksRemaining / every.intervalTicks();
            case PeriodicTrigger _, OnceTrigger _, HealthThresholdTrigger _, OnDeathTrigger _, TimeSinceLastHitTrigger _,
                 OnCriticalHitTakenTrigger _, OnFirstDamageTakenTrigger _, OnDodgeTrigger _, KinFallenTrigger _,
                 OnFreezeTrigger _, EffectEndedTrigger _, KinFallenNearbyTrigger _, PhaseBeganTrigger _,
                 ShieldBrokenTrigger _, CandlesLitTrigger _, CrossingTrigger _, ShadowCaughtTrigger _ -> 0f;
        };
    }

    /** The cast of {@code ability} was broken: whether it starts over before any other, or else waits for its trigger again. */
    boolean castsAgainFirst(Ability ability) {
        return switch (ability.trigger()) {
            case PeriodicTrigger every -> {
                if (!ability.waitsOutHolds()) {
                    this.resetTicks(every.intervalTicks());
                }
                yield ability.waitsOutHolds();
            }
            case OnceTrigger _, HealthThresholdTrigger _, KinFallenTrigger _ -> true;
            case TimeSinceLastHitTrigger _, OnDeathTrigger _, OnDodgeTrigger _, OnCriticalHitTakenTrigger _,
                 OnFirstDamageTakenTrigger _, OnFreezeTrigger _, EffectEndedTrigger _, KinFallenNearbyTrigger _,
                 PhaseBeganTrigger _, ShieldBrokenTrigger _, CandlesLitTrigger _, CrossingTrigger _, ShadowCaughtTrigger _ -> false;
        };
    }

    AttackOrigin source() {
        return this.source;
    }

    int ticksRemaining() {
        return this.ticksRemaining;
    }

    void tickDown() {
        this.ticksRemaining--;
    }

    void resetTicks(int ticks) {
        this.ticksRemaining = ticks;
    }

    boolean isResting(int gameTime) {
        return gameTime < this.restingUntil;
    }

    void restUntil(int gameTime) {
        this.restingUntil = gameTime;
    }

    /** How often it has answered what comes more than once. */
    int answered() {
        return this.answered;
    }

    void answer() {
        this.answered++;
    }

    boolean isFired() {
        return this.fired;
    }

    void markFired() {
        this.fired = true;
    }

    boolean isArmed() {
        return this.armed;
    }

    void arm() {
        this.armed = true;
    }

    boolean isWaitingForReset() {
        return this.waitingForReset;
    }

    void setWaitingForReset(boolean waitingForReset) {
        this.waitingForReset = waitingForReset;
    }
}
