package td;

import td.enemy.EnemyInspection;
import td.enemy.EnemyMob;
import td.enemy.EnemyWalk;

import java.util.Arrays;
import java.util.Collections;
import java.util.HashSet;
import java.util.IdentityHashMap;
import java.util.Iterator;
import java.util.Map;
import java.util.Set;

/**
 * Every body the roster listed: each ends at most once and only while it is listed, and one listed no more is reached by
 * nothing. A body gone is watched for as long as a shot may still be on its way to it.
 */
final class HuntBodies {

    private static final int WATCHED_TICKS = 200;

    private final Set<EnemyMob> listed = Collections.newSetFromMap(new IdentityHashMap<>());
    private final Set<EnemyWalk> ended = Collections.newSetFromMap(new IdentityHashMap<>());
    private final Map<EnemyMob, Gone> gone = new IdentityHashMap<>();

    private static final class Gone {

        private final int health;
        private final EnemyInspection.Fate fate;
        private int ticksLeft = WATCHED_TICKS;

        private Gone(EnemyMob mob) {
            this.health = mob.getHealth();
            this.fate = mob.fate();
        }
    }

    /** A walk ended while {@code now} was on the roster. */
    void ended(EnemyWalk walk, EnemyMob[] now) {
        if (Arrays.stream(now).noneMatch(mob -> mob == walk)) {
            throw new HuntFailure("a body off the roster ended", walk.fate().toString());
        }
        if (!this.ended.add(walk)) {
            throw new HuntFailure("a body ended twice", walk.fate().toString());
        }
    }

    /** {@code now} is what the roster lists. */
    void settle(EnemyMob[] now) {
        Set<EnemyMob> still = Collections.newSetFromMap(new IdentityHashMap<>());
        still.addAll(Arrays.asList(now));
        for (EnemyMob mob : new HashSet<>(this.listed)) {
            if (!still.contains(mob)) {
                this.gone.put(mob, new Gone(mob));
                this.ended.remove(mob);
            }
        }
        this.listed.clear();
        this.listed.addAll(still);
        for (Iterator<Map.Entry<EnemyMob, Gone>> it = this.gone.entrySet().iterator(); it.hasNext(); ) {
            Map.Entry<EnemyMob, Gone> entry = it.next();
            EnemyMob mob = entry.getKey();
            Gone was = entry.getValue();
            if (mob.validTarget() || mob.getHealth() != was.health || mob.fate() != was.fate) {
                throw new HuntFailure("a body off the roster was reached", HuntPlay.name(mob) + " valid " + mob.validTarget() + " health "
                        + was.health + " -> " + mob.getHealth() + ", " + was.fate + " -> " + mob.fate());
            }
            if (--was.ticksLeft <= 0) {
                it.remove();
            }
        }
    }
}
