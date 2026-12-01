package td.tower.burst;

import td.effect.EffectKind;
import td.enemy.EnemyMob;

/**
 * A hex a Hexer holds on an enemy now.
 *
 * @param strength  how strong it is, from {@code 0} to {@code 1}: a Doom what it would pay out now against the enemy's
 *                  maximum health, a Blight its slow against the slow it grows to; a Backlash, whose strength is in its
 *                  strikes, {@code 0}
 * @param ticksLeft how long it has to run
 */
public record HexHold(EnemyMob enemy, EffectKind kind, float strength, int ticksLeft) {
}
