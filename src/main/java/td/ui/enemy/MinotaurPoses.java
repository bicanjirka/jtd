package td.ui.enemy;

import td.effect.EffectKind;
import td.enemy.DefinedEnemyMob;
import td.enemy.MobWallCharge;
import td.ui.paint.MomentLength;
import td.util.TickRate;

import java.util.Optional;

/**
 * Which of its bodies the Minotaur wears: the phase it shows, whose Bloodlust lights its horns and reddens its eyes, how
 * many of its horns a stopped charge broke, whether its hide is on, and its stance: walking, charging in one of a few
 * steps of speed, or stumbling as its hide breaks. Both its frame builder and its being read it, one by the number the
 * other is handed.
 */
record MinotaurPoses(int phase, int broken, boolean hide, int stance) {

    static final int HORNS = 2;
    /** The steps of speed a charge shows; they follow the walk, the first stance, and the stumble follows them. */
    static final int CHARGING = 3;
    static final int STUMBLING = CHARGING + 1;
    private static final int PHASES = 3;
    private static final int STUMBLE_TICKS = MomentLength.SHORT.ticks();
    private static final PoseNumber NUMBER = new PoseNumber(PHASES, HORNS + 1, 2, STUMBLING + 1);

    static MinotaurPoses of(DefinedEnemyMob mob) {
        int stopped = 0;
        int stance = 0;
        Optional<MobWallCharge> charge = mob.appearance().mechanic(MobWallCharge.class);
        if (charge.isPresent()) {
            for (MobWallCharge.Ended ended : charge.get().ended()) {
                if (!ended.through()) {
                    stopped++;
                }
            }
            stance = stanceOf(charge.get());
        }
        boolean hide = charge.isPresent() && charge.get().run().isPresent() && mob.appearance().effects().contains(EffectKind.SHIELD);
        return new MinotaurPoses(Math.min(PHASES - 1, mob.appearance().phase().shown()), Math.min(HORNS, stopped), hide, stance);
    }

    /** The step of speed its charge is in, 1 to {@link #CHARGING}; 0 while it walks; the stumble a beat after its hide breaks. */
    static int stanceOf(MobWallCharge charge) {
        if (charge.run().isEmpty()) {
            return 0;
        }
        // Its speed builds again from the break, so how long it has built says how long ago the hide broke.
        if (charge.hideBroke().isPresent() && charge.ran() < STUMBLE_TICKS) {
            return STUMBLING;
        }
        return Math.min(CHARGING, 1 + (int) (charge.ran() / TickRate.TICKS_PER_SECOND));
    }

    static MinotaurPoses numbered(int number) {
        return new MinotaurPoses(NUMBER.digit(number, 0), NUMBER.digit(number, 1), NUMBER.digit(number, 2) == 1, NUMBER.digit(number, 3));
    }

    int number() {
        return NUMBER.of(this.phase, this.broken, this.hide ? 1 : 0, this.stance);
    }
}
