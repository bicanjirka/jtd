package td.enemy;

/** What comes of a mob as it is back on the board, the last of those it sent in its place having ended. */
interface Homecoming {

    /** {@code mob} is back where it left, at {@code gameTime}, from {@code errand}. */
    void welcome(DefinedEnemyMob mob, MobErrand errand, int gameTime);
}
