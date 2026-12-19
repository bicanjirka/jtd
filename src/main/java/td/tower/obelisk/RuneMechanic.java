package td.tower.obelisk;

import td.effect.EffectKind;
import td.term.TermNumbers;
import td.term.TermText;
import td.tower.TowerTerm;
import td.util.TickRate;

/**
 * A rune on the stone: every {@link StoneSky#TOLLS_PER_STRIKE}th Toll an enemy takes, whatever gives it, the rune of
 * every stone that reaches it strikes it, each rune once however many stones bear it. Which rune it is decides what the
 * strike does.
 */
final class RuneMechanic implements ObeliskMechanic {

    private static final int STILL_DAZE_TICKS = Math.round(TickRate.TICKS_PER_SECOND);
    private static final int AGES_TICKS = Math.round(5 * TickRate.TICKS_PER_SECOND);
    /** With Ages, how long this stone's drag stays on an enemy once it leaves. */
    private static final int AGES_LINGER_TICKS = Math.round(2 * TickRate.TICKS_PER_SECOND);
    private static final float SHADOW_POINTS = 40f;
    private static final int SHADOW_STACKS = 3;
    private static final int SHADOW_STACK_TICKS = Math.round(5 * TickRate.TICKS_PER_SECOND);

    private final StoneLook rune;
    private final RuneStrike strike;
    private final int dragLingerTicks;
    private final TermText does;

    private RuneMechanic(StoneLook rune, RuneStrike strike, int dragLingerTicks, TermText does) {
        this.rune = rune;
        this.strike = strike;
        this.dragLingerTicks = dragLingerTicks;
        this.does = does;
    }

    /** The Rune of Stillness: its strike Dazes. */
    static RuneMechanic stillness() {
        return new RuneMechanic(StoneLook.STILLNESS, RuneStrike.dazing(STILL_DAZE_TICKS), ObeliskSpec.LINGER_TICKS,
                TermText.of("gains ").plus(EffectKind.DAZED).plus(" for " + seconds(STILL_DAZE_TICKS)));
    }

    /** The Rune of Ages: its strike puts Ages on, and this stone's drag stays longer once an enemy leaves. */
    static RuneMechanic ages() {
        return new RuneMechanic(StoneLook.AGES, RuneStrike.aging(AGES_TICKS), AGES_LINGER_TICKS,
                TermText.of("gains ").plus(EffectKind.AGES).plus(" for " + seconds(AGES_TICKS) + "; besides, this field's ")
                        .plus(EffectKind.DRAGGED).plus(" stays " + seconds(AGES_LINGER_TICKS) + " after an enemy leaves"));
    }

    /** The Rune of Shadow: its strike deals Shadow damage and puts Crack and Singe on. */
    static RuneMechanic shadow() {
        return new RuneMechanic(StoneLook.SHADOW, RuneStrike.shadowed(SHADOW_POINTS, SHADOW_STACKS, SHADOW_STACK_TICKS),
                ObeliskSpec.LINGER_TICKS,
                TermText.of("takes " + TermNumbers.whole(SHADOW_POINTS) + " ").plus(TowerTerm.SHADOW)
                        .plus(" damage and gains " + SHADOW_STACKS + " ").plus(EffectKind.CRACKED)
                        .plus(" and " + SHADOW_STACKS + " ").plus(EffectKind.SINGED)
                        .plus(" for " + seconds(SHADOW_STACK_TICKS)));
    }

    @Override
    public ObeliskSpec refineSpec(ObeliskSpec spec) {
        return spec.withRune(this.rune, this.strike).withDragLinger(this.dragLingerTicks);
    }

    @Override
    public TermText describe() {
        return TermText.of("a strike: the enemy ").plus(this.does).plus(". The rune strikes an enemy in the field, or in the ")
                .plus(TowerTerm.SUNDIAL).plus("'s reach, at every " + TermNumbers.ordinal(StoneSky.TOLLS_PER_STRIKE)
                        + " stack of ").plus(EffectKind.TOLL)
                .plus(" it takes, whatever gives it; once however many stones bear this rune");
    }

    private static String seconds(int ticks) {
        return TermNumbers.seconds(ticks / TickRate.TICKS_PER_SECOND);
    }
}
