package td.tower.burst;

import td.enemy.EnemyMob;
import td.enemy.HealthReadout;
import td.util.ThreadConfined;

import java.util.ArrayList;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Predicate;

/** The enemies one Burst's passive has tagged, each with the stacks it carries, in the order it was first tagged. */
@ThreadConfined(value = ThreadConfined.Owner.GAME_LOOP)
final class TagLedger {

    private final List<Tagged> tagged = new ArrayList<>();
    /** Lookup only: the list keeps the order. */
    private final Map<EnemyMob, Tagged> byEnemy = new IdentityHashMap<>();

    /** Adds a stack to {@code enemy}, unless it already carries {@code most} of this tower's. */
    public void tag(EnemyMob enemy, int most) {
        Tagged held = this.byEnemy.get(enemy);
        if (held == null) {
            Tagged first = new Tagged(enemy);
            this.byEnemy.put(enemy, first);
            this.tagged.add(first);
        } else if (held.stacks < most) {
            held.stacks++;
        }
    }

    public boolean isEmpty() {
        return this.tagged.isEmpty();
    }

    /**
     * Static: untags every enemy dead or badly hurt, and {@code discharge}s each of them still alive with its stacks, in
     * tag order.
     */
    public void settleStatic(StackAction discharge) {
        for (Tagged held : this.take(enemy -> enemy.isDead() || badlyHurt(enemy))) {
            if (!held.enemy.isDead()) {
                discharge.act(held.enemy, held.stacks);
            }
        }
    }

    /**
     * Static at the moment of a hit: untags each of {@code struck} it tagged that is alive and badly hurt, and
     * {@code discharge}s them with their stacks in the order they were struck; what they dealt, all told.
     */
    public long takeBadlyHurt(List<EnemyMob> struck, StackAction discharge) {
        long dealt = 0L;
        for (EnemyMob enemy : struck) {
            if (!enemy.isDead() && badlyHurt(enemy)) {
                Tagged held = this.byEnemy.remove(enemy);
                if (held != null) {
                    this.tagged.remove(held);
                    dealt += discharge.act(enemy, held.stacks);
                }
            }
        }
        return dealt;
    }

    /** Soulbrand: untags every dead enemy, and {@code burst}s each of them that was killed with its stacks, in tag order. */
    public void settleSoulbrand(StackAction burst) {
        for (Tagged held : this.take(EnemyMob::isDead)) {
            if (held.enemy.wasKilled()) {
                burst.act(held.enemy, held.stacks);
            }
        }
    }

    /** Untags every enemy. */
    public void clear() {
        this.tagged.clear();
        this.byEnemy.clear();
    }

    private static boolean badlyHurt(HealthReadout enemy) {
        return enemy.getHealthFraction() <= StaticMechanic.DISCHARGE_AT;
    }

    /** Untags every enemy that matches {@code which} and hands them back, in the order they were tagged. */
    private List<Tagged> take(Predicate<EnemyMob> which) {
        List<Tagged> taken = new ArrayList<>();
        this.tagged.removeIf(held -> {
            if (which.test(held.enemy)) {
                taken.add(held);
                this.byEnemy.remove(held.enemy);
                return true;
            }
            return false;
        });
        return taken;
    }

    /** What the passive does to an enemy with the stacks it carried; what it dealt, in damage units. */
    @FunctionalInterface
    interface StackAction {
        long act(EnemyMob enemy, int stacks);
    }

    /** One tagged enemy and the stacks it carries. */
    @ThreadConfined(value = ThreadConfined.Owner.GAME_LOOP)
    private static final class Tagged {
        private final EnemyMob enemy;
        private int stacks = 1;

        private Tagged(EnemyMob enemy) {
            this.enemy = enemy;
        }
    }
}
