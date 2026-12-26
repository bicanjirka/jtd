package td.sound.listen;

import td.enemy.DefinedEnemyMob;

/**
 * Reads what only one boss lets be heard: its signature, its lasting states, what the bodies of its fight do. There is one
 * object for the whole program, so it holds nothing of what it read.
 */
interface BossReader {

    /** Adds to {@code heard} what {@code mob}, which the board has shown, lets be heard now; it may be dead. */
    void list(DefinedEnemyMob mob, SoundingList heard);
}
