package td.tower.scorcher;

import td.enemy.EnemyMob;
import td.path.Vec2;

/** A dead carrier's pool passing on, as the board draws it: from where the carrier fell, to its heir, at a tick. */
public record PossessionLeap(Vec2 from, EnemyMob heir, int startedAtTick) {
}
