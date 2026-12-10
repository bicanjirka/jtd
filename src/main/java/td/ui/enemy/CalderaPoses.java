package td.ui.enemy;

import td.effect.EffectKind;
import td.enemy.DefinedEnemyMob;
import td.ui.paint.MomentLength;

import java.util.Set;

/**
 * Which of its bodies the Caldera wears: whether it has erupted, and what state its crust is in. Both its frame builder
 * and its being read it, one by the number the other is handed.
 */
record CalderaPoses(boolean erupted, Crust crust) {

    /** How far up from its foot its crater opens, in body radii. */
    static final float CRATER_UP = 0.62f;

    /** How far its eruption throws, in cells. */
    static final float ERUPTION_CELLS = 5f;
    /** How long the eruption lasts: what is left of the turn once it breaks, and then on the tick clock. */
    static final float TURN_SECONDS = 1.2f;
    static final float ERUPTION_SECONDS = TURN_SECONDS + (float) MomentLength.SLOW.seconds();
    /** How long what it threw off burns: to the end of the turn, and then on the tick clock. */
    static final int BURNING_TICKS = 3 * MomentLength.LINGER.ticks();
    static final float WRECK_SECONDS = TURN_SECONDS + 3 * (float) MomentLength.LINGER.seconds();

    /** The state of its crust. */
    enum Crust {
        WARM, CHILLED, FROZEN
    }

    static CalderaPoses of(DefinedEnemyMob mob) {
        Set<EffectKind> shown = mob.appearance().effects();
        Crust crust = shown.contains(EffectKind.FREEZE) ? Crust.FROZEN
                : shown.contains(EffectKind.CHILL) ? Crust.CHILLED : Crust.WARM;
        return new CalderaPoses(mob.appearance().phase().shown() > 0, crust);
    }

    static CalderaPoses numbered(int number) {
        int states = Crust.values().length;
        return new CalderaPoses(number >= states, Crust.values()[number % states]);
    }

    int number() {
        return this.crust.ordinal() + (this.erupted ? Crust.values().length : 0);
    }
}
