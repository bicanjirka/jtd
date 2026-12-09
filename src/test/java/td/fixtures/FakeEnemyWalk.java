package td.fixtures;

import td.enemy.EnemyInspection;
import td.enemy.EnemyWalk;
import td.enemy.Rank;
import td.path.Vec2;
import td.tower.TowerPosition;

import java.util.Arrays;
import java.util.List;

/**
 * A Grunt's walk that has ended, worth what the test says. It entered after every tower unless told when it entered,
 * and came within reach of exactly the towers it was told it reached, whatever their range: only where they stand
 * counts.
 */
public final class FakeEnemyWalk implements EnemyWalk {

    private final int bounty;
    private final Rank rank;
    private final EnemyInspection.Fate fate;
    private final int livesOnLeak;
    private final List<Vec2> reached;
    private final long entryOrdinal;

    private FakeEnemyWalk(int bounty, Rank rank, EnemyInspection.Fate fate, int livesOnLeak, List<Vec2> reached,
                          long entryOrdinal) {
        this.bounty = bounty;
        this.rank = rank;
        this.fate = fate;
        this.livesOnLeak = livesOnLeak;
        this.reached = reached;
        this.entryOrdinal = entryOrdinal;
    }

    /** A walk that ended in a kill worth {@code bounty}, reaching no tower. */
    public static FakeEnemyWalk killed(int bounty) {
        return new FakeEnemyWalk(bounty, Rank.GRUNT, EnemyInspection.Fate.KILLED, 1, List.of(), Long.MAX_VALUE);
    }

    /** A walk that ended at the exit, worth {@code bounty} had it been killed, taking {@code lives}. */
    public static FakeEnemyWalk leaked(int bounty, int lives) {
        return new FakeEnemyWalk(bounty, Rank.GRUNT, EnemyInspection.Fate.LEAKED, lives, List.of(), Long.MAX_VALUE);
    }

    /** This walk, by an enemy of {@code rank}. */
    public FakeEnemyWalk ranked(Rank rank) {
        return new FakeEnemyWalk(this.bounty, rank, this.fate, this.livesOnLeak, this.reached, this.entryOrdinal);
    }

    /** This walk, having come within reach of the towers standing where {@code towers} stand, and no other. */
    public FakeEnemyWalk reaching(TowerPosition... towers) {
        List<Vec2> centres = Arrays.stream(towers).map(tower -> new Vec2(tower.getX(), tower.getY())).toList();
        return new FakeEnemyWalk(this.bounty, this.rank, this.fate, this.livesOnLeak, centres, this.entryOrdinal);
    }

    /** This walk, by a mob that took {@code ordinal} in the order mobs went live. */
    public FakeEnemyWalk enteredAs(long ordinal) {
        return new FakeEnemyWalk(this.bounty, this.rank, this.fate, this.livesOnLeak, this.reached, ordinal);
    }

    @Override
    public int getBounty() {
        return this.bounty;
    }

    @Override
    public int credits() {
        return this.bounty;
    }

    @Override
    public int score() {
        return this.rank.scoreFor(this.bounty);
    }

    @Override
    public EnemyInspection.Fate fate() {
        return this.fate;
    }

    @Override
    public int livesOnLeak() {
        return this.livesOnLeak;
    }

    @Override
    public long entryOrdinal() {
        return this.entryOrdinal;
    }

    @Override
    public boolean walkedWithin(double x, double y, double radius) {
        return this.reached.contains(new Vec2(x, y));
    }
}
