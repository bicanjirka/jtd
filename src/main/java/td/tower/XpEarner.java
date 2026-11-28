package td.tower;

import td.enemy.EnemyWalk;

/** What the awarder asks of a tower when a walk ends: whether the walk reached it, and to take the bounty. */
public interface XpEarner {
    /**
     * Whether a finished walk reached this tower: the mob went live after the tower was built and
     * passed within its range, disruption aside.
     */
    boolean reached(EnemyWalk walk);

    /** Adds a finished walk's bounty to this tower's XP. */
    void earnXp(int bounty);

    /** Adds the bounty plus {@code bonus} of it to this tower's XP; the fraction XP cannot hold carries to the next. */
    void earnXp(int bounty, float bonus);
}
