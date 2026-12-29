package td.enemy;

import td.path.Vec2;

/**
 * Water running back takes enemies along: one it takes is swept off its lane however fast it walks, a target all the while,
 * and walks back to the place it was taken from. Whoever walks its lane on its feet goes, as the opened floor takes them
 * ({@link FloorErrands#mayTake}).
 */
public final class UndertowErrands {

    private UndertowErrands() {
    }

    /** Sweeps {@code enemy} to {@code to} within {@code sweepTicks}, from {@code afterTicks} on, if the water may take it; whether it does. */
    public static boolean take(EnemyMob enemy, Vec2 to, int afterTicks, int sweepTicks) {
        if (!FloorErrands.mayTake(enemy)) {
            return false;
        }
        enemy.accept(EnemyMobVisitor.AS_DEFINED).motion().sweptTo(Detour.to(to, afterTicks, sweepTicks));
        return true;
    }
}
