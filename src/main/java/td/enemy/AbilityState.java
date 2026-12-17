package td.enemy;

import td.damage.AttackOrigin;
import td.util.RandomSource;
import td.util.ThreadConfined;

import java.util.OptionalInt;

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
    private boolean fired;
    private boolean waitingForReset;
    private boolean armed;
    private boolean momentDrawn;

    private AbilityState(int ticksRemaining) {
        this.ticksRemaining = ticksRemaining;
    }

    public static AbilityState forTrigger(AbilityTrigger trigger) {
        return new AbilityState(trigger.firstWaitTicks());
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
        int window = trigger.spreadTicks();
        if (window > 0) {
            this.ticksRemaining += random.nextIndex(window + 1);
        }
    }

    /** How much of the ticks its {@code trigger} waits it has, 0 to 1; 0 for one that waits for none. */
    float waited(AbilityTrigger trigger) {
        int wait = trigger.firstWaitTicks();
        return wait == 0 ? 0f : 1f - (float) this.ticksRemaining / wait;
    }

    /**
     * How many ticks until {@code trigger} fires again by time alone, its mob at {@code healthFraction} of its health;
     * empty for one that waits on anything else. One drawn for this mob alone is no one's to know, so it is empty too.
     */
    OptionalInt dueIn(AbilityTrigger trigger, float healthFraction) {
        return switch (trigger) {
            case PeriodicTrigger periodic when periodic.countsAt(healthFraction) ->
                    OptionalInt.of(Math.max(0, this.ticksRemaining));
            case PeriodicTrigger _, OnceTrigger _, HealthThresholdTrigger _, OnDeathTrigger _, TimeSinceLastHitTrigger _,
                 OnFirstDamageTakenTrigger _, KinFallenTrigger _, OnFreezeTrigger _, EffectEndedTrigger _,
                 KinFallenNearbyTrigger _, PhaseBeganTrigger _, ShieldBrokenTrigger _, MomentTrigger _,
                 MomentCameTrigger _ -> OptionalInt.empty();
        };
    }

    /** The cast of {@code ability} was broken: whether it starts over before any other, or else waits for its trigger again. */
    boolean castsAgainFirst(Ability ability) {
        if (ability.startsOverWhenBroken()) {
            return true;
        }
        this.resetTicks(ability.trigger().firstWaitTicks());
        return false;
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
