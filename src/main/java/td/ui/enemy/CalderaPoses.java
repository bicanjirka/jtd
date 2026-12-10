package td.ui.enemy;

import td.effect.EffectKind;
import td.enemy.DefinedEnemyMob;

import java.util.Set;

/**
 * Which of its bodies the Caldera wears: whether it has erupted, and what state its crust is in. Both its frame builder
 * and its being read it, one by the number the other is handed.
 */
record CalderaPoses(boolean erupted, Crust crust) {

    /** How far up from its foot its crater opens, in body radii. */
    static final float CRATER_UP = 0.62f;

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
