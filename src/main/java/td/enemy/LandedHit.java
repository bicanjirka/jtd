package td.enemy;

/**
 * One hit that landed, for whoever shows it.
 *
 * @param target the enemy it landed on
 * @param result what it was worth, past shields and armor
 * @param killed whether it was the hit that killed
 */
public record LandedHit(DefinedEnemyMob target, HitResult result, boolean killed) {
}
