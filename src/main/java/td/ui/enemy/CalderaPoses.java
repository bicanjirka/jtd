package td.ui.enemy;

import td.effect.EffectKind;
import td.enemy.DefinedEnemyMob;
import td.enemy.MobAppearance;
import td.enemy.PhaseTurn;
import td.ui.paint.MomentLength;

/**
 * Which of its bodies the Caldera wears: whether it has erupted, and the coldest its crust has been of late, so cold that
 * comes and goes does not strobe. Both its frame builder and its being read it, one by the number the other is handed.
 */
record CalderaPoses(boolean erupted, Crust crust) {

    /** How far up from its foot its crater opens, in body radii. */
    static final float CRATER_UP = 0.62f;

    /** How far its eruption throws, in cells. */
    static final float ERUPTION_CELLS = 5f;
    /** How long the eruption lasts: what is left of the turn once it breaks, and then on the tick clock. */
    static final float TURN_SECONDS = TurnLengths.secondsOnceBroken(PhaseTurn.Occasion.PHASE_BEGAN);
    static final float ERUPTION_SECONDS = TURN_SECONDS + (float) MomentLength.SLOW.seconds();
    /** How long what it threw off burns: to the end of the turn, and then on the tick clock. */
    static final int BURNING_TICKS = 3 * MomentLength.LINGER.ticks();
    static final float WRECK_SECONDS = TURN_SECONDS + 3 * (float) MomentLength.LINGER.seconds();

    /** How long after it warms its crust still looks cold: about as long as its plates take to fall shut. */
    static final int CALM_TICKS = MomentLength.SLOW.ticks();

    /** The state of its crust. */
    enum Crust {
        WARM, CHILLED, FROZEN
    }

    private static final PoseNumber NUMBER = new PoseNumber(2, Crust.values().length);

    /** The same as {@link #of(DefinedEnemyMob)}, read off the swing its crust replays in that frame. */
    static CalderaPoses of(BossFight fight) {
        return new CalderaPoses(fight.mob().appearance().phase().shown() > 0, CalderaSwing.of(fight.mob(), fight.gameTime()).worn());
    }

    static CalderaPoses of(DefinedEnemyMob mob) {
        Crust coldest = Crust.WARM;
        for (int back = 0; back < CALM_TICKS; back++) {
            Crust crust = crustBefore(mob.appearance(), back);
            coldest = crust.compareTo(coldest) > 0 ? crust : coldest;
        }
        return new CalderaPoses(mob.appearance().phase().shown() > 0, coldest);
    }

    /** What the cold made of its crust {@code ticks} ticks before the last. */
    static Crust crustBefore(MobAppearance seen, int ticks) {
        return seen.hadEffect(EffectKind.FREEZE, ticks) ? Crust.FROZEN
                : seen.hadEffect(EffectKind.CHILL, ticks) ? Crust.CHILLED : Crust.WARM;
    }

    static CalderaPoses numbered(int number) {
        return new CalderaPoses(NUMBER.digit(number, 0) == 1, Crust.values()[NUMBER.digit(number, 1)]);
    }

    int number() {
        return NUMBER.of(this.erupted ? 1 : 0, this.crust.ordinal());
    }
}
