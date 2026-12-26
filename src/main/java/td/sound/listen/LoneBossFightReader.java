package td.sound.listen;

import td.enemy.BodyArchetype;
import td.enemy.DefinedEnemyMob;
import td.enemy.EnemyInspection;
import td.enemy.EnemyMob;
import td.enemy.EnemyMobVisitor;
import td.enemy.MobMoments.Moment;
import td.sound.scene.Fight;
import td.sound.scene.FightStage;

import java.util.Map;
import java.util.Optional;
import java.util.Set;

/** Where the fight with a boss that comes alone stands, for the music: it grows with what the boss does, or with its phases. */
final class LoneBossFightReader {

    /** Of each boss that has music of its own. */
    private static final Map<BodyArchetype, Force> FORCES = Map.of(
            BodyArchetype.KEEPER, LoneBossFightReader::keepersForce,
            BodyArchetype.MONOLITH, (mob, _) -> mob.appearance().phase().reached());

    private LoneBossFightReader() {
    }

    /** How far a boss's fight has grown. */
    @FunctionalInterface
    private interface Force {
        int of(DefinedEnemyMob mob, int time);
    }

    /** Empty while the board has shown none that has music, and once it got through. */
    static Optional<Fight> fightIn(EnemyMob[] enemies, int time) {
        for (EnemyMob enemy : enemies) {
            DefinedEnemyMob mob = enemy.accept(EnemyMobVisitor.AS_DEFINED);
            BodyArchetype body = mob.definition().archetype();
            if (FORCES.containsKey(body) && EnemySoundings.isShown(mob) && mob.fate() != EnemyInspection.Fate.LEAKED) {
                return Optional.of(new Fight(mob.isDead() ? FightStage.OVER : FightStage.STANDS, FORCES.get(body).of(mob, time), Set.of()));
            }
        }
        return Optional.empty();
    }

    /** By what he did and not by his phase, which may come before he does it: held, he does it later. */
    private static int keepersForce(DefinedEnemyMob keeper, int time) {
        if (keeper.moments().ticksSince(Moment.TURNED_ABOUT, time).isPresent()) {
            return 2;
        }
        return keeper.moments().ticksSince(Moment.STOOD, time).isPresent() ? 1 : 0;
    }
}
