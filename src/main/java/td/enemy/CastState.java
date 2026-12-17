package td.enemy;

import td.effect.EffectKind;
import td.term.TermText;

import java.util.List;
import java.util.OptionalInt;

/**
 * One ability that takes time to cast, as it stands now, for display.
 *
 * @param text       when it casts and what it does, every number from its own data
 * @param woundTicks how much of its wind-up is done, at the caster's normal cast speed; {@code 0} while it isn't cast
 * @param nextTicks  how long until it is due again; empty while that is not only a matter of time
 * @param brokenBy   every debuff that would break a cast of it now; empty when none can
 * @param startsOver whether a cast of it that is broken starts over, rather than waiting until it is due again
 */
public record CastState(AbilityTerm term, TermText text, CastTime cast, Stage stage, float woundTicks,
                        OptionalInt nextTicks, List<EffectKind> brokenBy, boolean startsOver) {

    public CastState {
        brokenBy = List.copyOf(brokenBy);
    }

    /** A cast that is not due and waits on more than time; say where it stands with the {@code withX} copies. */
    static CastState idle(AbilityTerm term, TermText text, CastTime cast, boolean startsOver) {
        return new CastState(term, text, cast, Stage.IDLE, 0f, OptionalInt.empty(), List.of(), startsOver);
    }

    CastState withStage(Stage stage, float woundTicks) {
        return new CastState(this.term, this.text, this.cast, stage, woundTicks, this.nextTicks,
                this.brokenBy, this.startsOver);
    }

    CastState withNextTicks(OptionalInt nextTicks) {
        return new CastState(this.term, this.text, this.cast, this.stage, this.woundTicks, nextTicks,
                this.brokenBy, this.startsOver);
    }

    CastState withBrokenBy(List<EffectKind> brokenBy) {
        return new CastState(this.term, this.text, this.cast, this.stage, this.woundTicks, this.nextTicks,
                brokenBy, this.startsOver);
    }

    /** How far it is wound up, from {@code 0} to {@code 1}. */
    public float fill() {
        return this.woundTicks / this.cast.windUpTicks();
    }

    /** Where it stands between two casts. */
    public enum Stage {
        /** Not due. */
        IDLE,
        /** Due, until what its caster casts now is done or its caster is free. */
        WAITING,
        CASTING,
        /** Cast the one time it ever is. */
        SPENT
    }
}
