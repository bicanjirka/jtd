package td.enemy;

import td.damage.AttackOrigin;
import td.damage.AttackProfile;
import td.stat.Blackouts;
import td.stat.EnemyStat;
import td.stat.TowerFreeze;
import td.util.ThreadConfined;
import td.world.GameWorld;

import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * How one mob freezes towers. For a mob whose ability freezes the towers that hurt it, it counts what each took off the
 * mob since the last time; if the mob winds a freeze up, it takes no note while the mob casts, so whom a cast picks is
 * settled as it starts.
 */
@ThreadConfined(value = ThreadConfined.Owner.GAME_LOOP)
final class MobFreezer {

    private final boolean answersAttackers;
    private final boolean windsUp;
    private final MobCasting casting;
    private final MobPhase phase;
    /** In damage units, in the order each first hurt it: of two alike the first comes first. */
    private final Map<AttackOrigin, Integer> hurt = new LinkedHashMap<>();

    MobFreezer(List<Ability> abilities, MobCasting casting, MobPhase phase) {
        this.answersAttackers = abilities.stream().anyMatch(ability -> ability.action().answersAttackers());
        this.windsUp = abilities.stream()
                .anyMatch(ability -> ability.action().answersAttackers() && !ability.cast().isInstant());
        this.casting = casting;
        this.phase = phase;
    }

    /** {@code attacker} took {@code units} off the mob or its shield; what no tower dealt counts for none. */
    void hurtBy(AttackProfile attacker, int units) {
        boolean byTower = attacker.origin() != AttackOrigin.none();
        if (this.answersAttackers && byTower && units > 0 && !(this.windsUp && this.casting.windUp().isPresent())) {
            this.hurt.merge(attacker.origin(), units, Integer::sum);
        }
    }

    /** Freezes the towers of {@code world} that {@code freezing} says, as its mob {@code caster} stands now. */
    void freeze(FreezeTowersAction freezing, GameWorld world, DefinedEnemyMob caster, int gameTime) {
        double x = caster.getX();
        double y = caster.getY();
        int until = gameTime + freezing.ticks();
        switch (freezing) {
            case FreezeAttackersAction _ -> this.hold(this.next(), world, TowerFreeze.onPicked(x, y, gameTime, until));
            case CutAttackersAction cut -> this.hold(this.worst(cut.towersAt(caster.stats().value(EnemyStat.AGILITY))),
                    world, TowerFreeze.cutting(x, y, gameTime, until));
            case FreezeNearAction near -> world.towerFreezes().freezeAround(new TowerFreeze(x, y,
                    near.radiusCells() * world.getBoard().scale(), gameTime, until));
        }
    }

    /** Puts out the towers of {@code world} that light others, or lets some light again, as {@code blackout} says. */
    void turnLights(BlackoutAction blackout, GameWorld world, DefinedEnemyMob caster, int gameTime) {
        Blackouts blackouts = world.towerFreezes().blackouts();
        double x = caster.getX();
        double y = caster.getY();
        if (this.phase.reached() == 0) {
            blackouts.putOut(caster.id(), x, y, gameTime);
        } else {
            blackouts.relight(caster.id(), (float) this.phase.reached() / blackout.parts(), x, y, gameTime);
        }
    }

    /** Once per live tick of {@code caster}: what it has put out stays dark. */
    void keepDark(GameWorld world, DefinedEnemyMob caster, int gameTime) {
        world.towerFreezes().blackouts().keep(caster.id(), caster.getX(), caster.getY(), gameTime);
    }

    /** The towers it freezes next, the one that hurt it most first: one, and one more for each phase it has begun. */
    List<AttackOrigin> next() {
        return this.worst(1L + this.phase.reached());
    }

    /** Lays {@code freeze} on the {@code picked} towers and starts counting anew. */
    private void hold(List<AttackOrigin> picked, GameWorld world, TowerFreeze freeze) {
        picked.forEach(tower -> world.towerFreezes().freeze(tower, freeze));
        this.hurt.clear();
    }

    /** The {@code most} towers that hurt it most, the worst first. */
    private List<AttackOrigin> worst(long most) {
        return this.hurt.entrySet().stream()
                .sorted(Map.Entry.comparingByValue(Comparator.reverseOrder()))
                .limit(most).map(Map.Entry::getKey).toList();
    }
}
