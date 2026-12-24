package td.enemy;

import td.util.ThreadConfined;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Optional;

/**
 * The enemies winding up a cast that no shot has claimed to break: what a shot that breaks casts picks from. It reads
 * the enemies once a tick, on the first question, not once for each asker, and again once the roster has taken a mob in
 * since; every answer checks its few members again, so a cast claimed or broken earlier in the tick is left out.
 */
@ThreadConfined(value = ThreadConfined.Owner.GAME_LOOP)
public final class CastWatch {

    private static final EnemyMob[] NONE = new EnemyMob[0];

    private final EnemyRoster roster;
    private int readOn = Integer.MIN_VALUE;
    private long readAtIntake;
    private EnemyMob[] casting = NONE;

    public CastWatch(EnemyRoster roster) {
        this.roster = roster;
    }

    /** The enemies that wind up an unclaimed cast on tick {@code gameTime}, as a registry to aim into; empty for none. */
    public Optional<EnemyRegistry> unclaimedOn(int gameTime) {
        long intake = this.roster.intakes();
        if (gameTime != this.readOn || intake != this.readAtIntake) {
            this.readOn = gameTime;
            this.readAtIntake = intake;
            this.casting = this.read();
        }
        if (this.casting.length == 0) {
            return Optional.empty();
        }
        EnemyMob[] open = Arrays.stream(this.casting).filter(EnemyMob::castsUnclaimed).toArray(EnemyMob[]::new);
        return open.length == 0 ? Optional.empty() : Optional.of(() -> open.clone());
    }

    private EnemyMob[] read() {
        List<EnemyMob> found = new ArrayList<>(0);
        for (EnemyMob enemy : this.roster.getEnemies()) {
            if (enemy.castsUnclaimed()) {
                found.add(enemy);
            }
        }
        return found.isEmpty() ? NONE : found.toArray(NONE);
    }
}
