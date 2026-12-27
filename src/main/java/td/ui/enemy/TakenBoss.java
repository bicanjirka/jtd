package td.ui.enemy;

import td.enemy.DefinedEnemyMob;
import td.enemy.EnemyMob;
import td.enemy.EnemyMobVisitor;
import td.enemy.PhaseTurn;

import java.util.OptionalDouble;

/** Tells how long the game has stood still for a killed boss that is taken off the board, for whatever shows with it. */
public final class TakenBoss {

    private TakenBoss() {
    }

    /** The seconds since the one among {@code enemies} was killed; empty while none is taken away. */
    public static OptionalDouble seconds(EnemyMob[] enemies) {
        for (EnemyMob enemy : enemies) {
            OptionalDouble taken = seconds(enemy.accept(EnemyMobVisitor.AS_DEFINED));
            if (taken.isPresent()) {
                return taken;
            }
        }
        return OptionalDouble.empty();
    }

    /** The same for {@code mob} alone. */
    static OptionalDouble seconds(DefinedEnemyMob mob) {
        OptionalDouble share = mob.appearance().phase().takenShare();
        return share.isPresent() ? OptionalDouble.of(share.getAsDouble() * TurnLengths.seconds(PhaseTurn.Occasion.BOSS_TAKEN)) : share;
    }
}
