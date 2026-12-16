package td.enemy;

import td.damage.AttackOrigin;
import td.stat.TowerFreeze;
import td.util.ThreadConfined;
import td.world.GameWorld;

import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/** What each tower took off one mob since it last froze any. */
@ThreadConfined(value = ThreadConfined.Owner.GAME_LOOP)
public final class MobGrudge implements MobMechanic {

    private final boolean settledByCast;
    /** In damage units, in the order each first hurt it: of two alike the first comes first. */
    private final Map<AttackOrigin, Integer> hurt = new LinkedHashMap<>();

    private MobGrudge(boolean settledByCast) {
        this.settledByCast = settledByCast;
    }

    /** One that counts whatever hurts its mob. */
    static MobGrudge countingAlways() {
        return new MobGrudge(false);
    }

    /** One that is settled as its mob begins to cast: what hurts it while it winds up does not count. */
    static MobGrudge settledAsItCasts() {
        return new MobGrudge(true);
    }

    /** What no tower dealt counts for none. */
    @Override
    public void hurtBy(DefinedEnemyMob mob, AttackOrigin attacker, int units) {
        boolean byTower = attacker != AttackOrigin.none();
        if (byTower && units > 0 && !(this.settledByCast && mob.moments().casting().windUp().isPresent())) {
            this.hurt.merge(attacker, units, Integer::sum);
        }
    }

    /** The towers a breath of {@code mob} freezes next, the one that hurt it most first: one, and one more for each phase it has begun. */
    public List<AttackOrigin> next(DefinedEnemyMob mob) {
        return this.worst(1L + mob.stats().phase());
    }

    /** The {@code most} towers that hurt it most, the worst first. */
    List<AttackOrigin> worst(long most) {
        return this.hurt.entrySet().stream()
                .sorted(Map.Entry.comparingByValue(Comparator.reverseOrder()))
                .limit(most).map(Map.Entry::getKey).toList();
    }

    /** Lays {@code freeze} on the {@code picked} towers of {@code world} and starts counting anew. */
    void hold(List<AttackOrigin> picked, GameWorld world, TowerFreeze freeze) {
        picked.forEach(tower -> world.towerFreezes().freeze(tower, freeze));
        this.hurt.clear();
    }
}
