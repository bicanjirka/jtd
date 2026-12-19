package td.tower.obelisk;

import td.effect.Effect;
import td.effect.EffectKind;
import td.tower.targeting.Reach;
import td.tower.targeting.Viewpoint;
import td.util.TickRate;

/**
 * Whom the field touches and what it does to them, the shadow it casts and the rune it bears: the base rules reshaped
 * by each mechanic the Obelisk owns. Each {@code withX} is a copy.
 *
 * @param reach           whom the field touches: everyone inside, hidden enemies included
 * @param tollCap         the Toll stacks the field builds an enemy to; 0 when it builds none
 * @param fadeTicks       how often an enemy's Toll loses a stack once nothing holds it, after this stone gave it Toll
 * @param silences        whether an enemy inside is Silenced
 * @param sundial         the shadow the stone casts
 * @param rune            the rune the stone bears; {@link StoneLook#PLAIN} for none
 * @param strike          what the rune does to an enemy it strikes
 * @param knells          whether the rune strikes everyone in the field at every noon
 * @param dragLingerTicks how long the field's drag stays on an enemy once it leaves
 * @param moon            the moon's shadow, opposite the Sundial's
 * @param yesterday       the days the stone's sun runs backward, and how far back its shadow puts an enemy then
 */
public record ObeliskSpec(Reach reach, int tollCap, int fadeTicks, boolean silences, SundialSpec sundial,
                          StoneLook rune, RuneStrike strike, boolean knells, int dragLingerTicks, MoonSpec moon,
                          YesterdaySpec yesterday) {

    /** The Toll a field that builds it builds an enemy to, and full Toll, which lights the stone whatever the cap. */
    public static final int TOLL_CAP = 5;
    /** The most of an enemy's speed any field's drag takes, whatever the stone. */
    public static final float DRAG_CAP = 0.5f;
    /** How long what the field holds an enemy to lasts once it leaves. */
    static final int LINGER_TICKS = Math.round(TickRate.TICKS_PER_SECOND / 2f);

    /** The plain stone's field around {@code view}: it builds no Toll and bears no rune. */
    public static ObeliskSpec from(Viewpoint view) {
        return new ObeliskSpec(Reach.everyone(view), 0, Effect.FADE_STEP_TICKS, false, SundialSpec.none(),
                StoneLook.PLAIN, RuneStrike.none(), false, LINGER_TICKS, MoonSpec.none(), YesterdaySpec.none());
    }

    public ObeliskSpec withTollCap(int stacks) {
        return new ObeliskSpec(this.reach, stacks, this.fadeTicks, this.silences, this.sundial, this.rune, this.strike,
                this.knells, this.dragLingerTicks, this.moon, this.yesterday);
    }

    public ObeliskSpec withFadeTicks(int ticks) {
        return new ObeliskSpec(this.reach, this.tollCap, ticks, this.silences, this.sundial, this.rune, this.strike,
                this.knells, this.dragLingerTicks, this.moon, this.yesterday);
    }

    public ObeliskSpec withSilence() {
        return new ObeliskSpec(this.reach, this.tollCap, this.fadeTicks, true, this.sundial, this.rune, this.strike,
                this.knells, this.dragLingerTicks, this.moon, this.yesterday);
    }

    public ObeliskSpec withSundial(SundialSpec next) {
        return new ObeliskSpec(this.reach, this.tollCap, this.fadeTicks, this.silences, next, this.rune, this.strike,
                this.knells, this.dragLingerTicks, this.moon, this.yesterday);
    }

    /** The stone bearing {@code bears}, whose strike does {@code does}. */
    public ObeliskSpec withRune(StoneLook bears, RuneStrike does) {
        return new ObeliskSpec(this.reach, this.tollCap, this.fadeTicks, this.silences, this.sundial, bears, does,
                this.knells, this.dragLingerTicks, this.moon, this.yesterday);
    }

    public ObeliskSpec withKnell() {
        return new ObeliskSpec(this.reach, this.tollCap, this.fadeTicks, this.silences, this.sundial, this.rune,
                this.strike, true, this.dragLingerTicks, this.moon, this.yesterday);
    }

    public ObeliskSpec withDragLinger(int ticks) {
        return new ObeliskSpec(this.reach, this.tollCap, this.fadeTicks, this.silences, this.sundial, this.rune,
                this.strike, this.knells, ticks, this.moon, this.yesterday);
    }

    public ObeliskSpec withMoon(MoonSpec next) {
        return new ObeliskSpec(this.reach, this.tollCap, this.fadeTicks, this.silences, this.sundial, this.rune,
                this.strike, this.knells, this.dragLingerTicks, next, this.yesterday);
    }

    public ObeliskSpec withYesterday(YesterdaySpec next) {
        return new ObeliskSpec(this.reach, this.tollCap, this.fadeTicks, this.silences, this.sundial, this.rune,
                this.strike, this.knells, this.dragLingerTicks, this.moon, next);
    }

    /** Whether the stone bears a rune, which strikes. */
    public boolean bearsRune() {
        return this.rune != StoneLook.PLAIN;
    }

    /**
     * The Toll this stone's shadow builds an enemy to: as deep as its field builds it, and never short of full Toll,
     * which a shadow builds whatever the field does.
     */
    int sunTollCap() {
        return Math.max(TOLL_CAP, this.tollCap);
    }

    /** The most Toll any field builds. */
    public static int deepestToll() {
        return EffectKind.TOLL.maxStacks();
    }
}
