package td.enemy;

/**
 * Where it left, healed for each of those it sent that leaked.
 *
 * @param healPerLeak the share of its full health each heals
 */
record LeakedHomecoming(float healPerLeak) implements Homecoming {

    @Override
    public void welcome(DefinedEnemyMob mob, MobErrand errand, int gameTime) {
        long leaked = errand.sent().stream().filter(other -> other.fate() == EnemyInspection.Fate.LEAKED).count();
        mob.mend(leaked * this.healPerLeak, "leaked");
    }
}
