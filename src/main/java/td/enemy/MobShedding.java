package td.enemy;

import td.util.ThreadConfined;
import td.world.GameWorld;

/** How many swarms one mob of a {@link ShedRule} has shed. */
@ThreadConfined(value = ThreadConfined.Owner.GAME_LOOP)
public final class MobShedding implements MobMechanic {

    private final ShedRule rule;

    private int shed;
    private int shedAt = Integer.MIN_VALUE;

    MobShedding(ShedRule rule) {
        this.rule = rule;
    }

    /** Healing never takes back a part it already shed for; the last part is shed as it dies. */
    @Override
    public void follow(DefinedEnemyMob mob, GameWorld world, int gameTime) {
        int lost = Math.min(this.rule.parts() - 1, (int) ((1f - mob.getHealthFraction()) * this.rule.parts()));
        while (this.shed < lost) {
            this.shedOne(mob, world, gameTime);
        }
    }

    /** Sheds every swarm it still holds. */
    void shedAll(DefinedEnemyMob mob, GameWorld world, int gameTime) {
        while (this.shed < this.rule.parts()) {
            this.shedOne(mob, world, gameTime);
        }
    }

    /** How many swarms it has shed. */
    public int shed() {
        return this.shed;
    }

    /** The tick it last shed on; {@link Integer#MIN_VALUE} while it never has. */
    public int shedAt() {
        return this.shedAt;
    }

    /** How many swarms it sheds in all. */
    public int parts() {
        return this.rule.parts();
    }

    private void shedOne(DefinedEnemyMob mob, GameWorld world, int gameTime) {
        this.shed++;
        this.shedAt = gameTime;
        MobBirths.layOut(mob, this.rule.swarm(), i -> -(i + 1) * this.rule.apartCells(), world, gameTime);
    }
}
