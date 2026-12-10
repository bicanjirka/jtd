package td.enemy;

import td.damage.AttackOrigin;
import td.damage.AttackProfile;
import td.stat.TowerFreeze;
import td.util.ThreadConfined;
import td.world.GameWorld;

import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * How one mob freezes towers. For a mob whose ability freezes the towers that hurt it, it counts what each took off the
 * mob since the last time; it takes no note while the mob winds up a cast, so whom a cast picks is settled as it
 * starts.
 */
@ThreadConfined(value = ThreadConfined.Owner.GAME_LOOP)
final class MobFreezer {

    private final boolean answersAttackers;
    private final MobCasting casting;
    private final MobPhase phase;
    /** In damage units, in the order each first hurt it: of two alike the first comes first. */
    private final Map<AttackOrigin, Integer> hurt = new LinkedHashMap<>();

    MobFreezer(List<Ability> abilities, MobCasting casting, MobPhase phase) {
        this.answersAttackers = abilities.stream().anyMatch(ability -> ability.action().answersAttackers());
        this.casting = casting;
        this.phase = phase;
    }

    /** {@code attacker} took {@code units} off the mob or its shield. */
    void hurtBy(AttackProfile attacker, int units) {
        if (this.answersAttackers && units > 0 && this.casting.windUp().isEmpty()) {
            this.hurt.merge(attacker.origin(), units, Integer::sum);
        }
    }

    /** Freezes the towers of {@code world} that {@code freezing} says, as the mob stands at ({@code x}, {@code y}). */
    void freeze(FreezeTowersAction freezing, GameWorld world, double x, double y, int gameTime) {
        int until = gameTime + freezing.ticks();
        switch (freezing) {
            case FreezeAttackersAction _ -> {
                TowerFreeze freeze = TowerFreeze.onPicked(x, y, gameTime, until);
                this.next().forEach(tower -> world.towerFreezes().freeze(tower, freeze));
                this.hurt.clear();
            }
            case FreezeNearAction near -> world.towerFreezes().freezeAround(new TowerFreeze(x, y,
                    near.radiusCells() * world.getBoard().scale(), gameTime, until));
        }
    }

    /** The towers it freezes next, the one that hurt it most first: one, and one more for each phase it has begun. */
    List<AttackOrigin> next() {
        return this.hurt.entrySet().stream()
                .sorted(Map.Entry.comparingByValue(Comparator.reverseOrder()))
                .limit(1L + this.phase.reached()).map(Map.Entry::getKey).toList();
    }
}
