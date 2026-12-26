package td.sound.listen;

import td.enemy.BodyArchetype;
import td.enemy.DefinedEnemyMob;
import td.enemy.EnemyInspection;
import td.enemy.EnemyMob;
import td.enemy.EnemyMobVisitor;
import td.enemy.MobMoments.Moment;
import td.sound.scene.Fight;
import td.sound.scene.FightStage;

import java.util.Optional;
import java.util.Set;

/** Where the fight with the Keeper of Hours stands, for the music: it grows as he comes to his stand, and as his glass turns. */
final class KeeperFightReader {

    private KeeperFightReader() {
    }

    /** Empty while the board has not shown him, and once he got through. */
    static Optional<Fight> fightIn(EnemyMob[] enemies, int time) {
        for (EnemyMob enemy : enemies) {
            DefinedEnemyMob mob = enemy.accept(EnemyMobVisitor.AS_DEFINED);
            if (mob.definition().archetype() == BodyArchetype.KEEPER && EnemySoundings.isShown(mob)
                    && mob.fate() != EnemyInspection.Fate.LEAKED) {
                return Optional.of(new Fight(mob.isDead() ? FightStage.OVER : FightStage.STANDS, force(mob, time), Set.of()));
            }
        }
        return Optional.empty();
    }

    /** By what he did and not by his phase, which may come before he does it: held, he does it later. */
    private static int force(DefinedEnemyMob keeper, int time) {
        if (keeper.moments().ticksSince(Moment.TURNED_ABOUT, time).isPresent()) {
            return 2;
        }
        return keeper.moments().ticksSince(Moment.STOOD, time).isPresent() ? 1 : 0;
    }
}
