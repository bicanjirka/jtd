package td.enemy;

import td.enemy.MobMoments.Moment;
import td.util.ThreadConfined;
import td.world.GameWorld;

/** How many tenths of its health one mob has ever lost. */
@ThreadConfined(value = ThreadConfined.Owner.GAME_LOOP)
public final class MobWounds implements MobMechanic {

    private int tenthsLost;

    @Override
    public void follow(DefinedEnemyMob mob, GameWorld world, int gameTime) {
        int lost = HurtMarksTrait.passedAt(mob.life().health().lowest());
        if (lost > this.tenthsLost) {
            this.tenthsLost = lost;
            mob.moments().record(Moment.TENTH_LOST, gameTime);
        }
    }

    public int tenthsLost() {
        return this.tenthsLost;
    }
}
