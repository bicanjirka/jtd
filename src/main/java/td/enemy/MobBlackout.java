package td.enemy;

import td.stat.Blackouts;
import td.util.ThreadConfined;
import td.world.GameWorld;

/** The blackout of one mob: how many phases of its fight it has answered with one. */
@ThreadConfined(value = ThreadConfined.Owner.GAME_LOOP)
final class MobBlackout implements MobMechanic {

    private final int parts;

    private int answered;

    MobBlackout(int parts) {
        this.parts = parts;
    }

    @Override
    public void follow(DefinedEnemyMob mob, GameWorld world, int gameTime) {
        Blackouts blackouts = world.towerFreezes().blackouts();
        blackouts.keep(mob.id(), mob.getX(), mob.getY(), gameTime);
        int phase = mob.stats().phase();
        if (phase < this.answered) {
            return;
        }
        this.answered++;
        if (phase == 0) {
            blackouts.putOut(mob.id(), mob.getX(), mob.getY(), gameTime);
        } else {
            blackouts.relight(mob.id(), (float) phase / this.parts, mob.getX(), mob.getY(), gameTime);
        }
    }
}
