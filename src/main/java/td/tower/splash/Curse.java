package td.tower.splash;

import td.effect.EffectKind;
import td.enemy.EnemyMob;
import td.path.Vec2;
import td.tower.ShotFlight;

/** A hex on its way to the enemy it curses. */
public record Curse(EffectKind kind, Vec2 from, EnemyMob target, ShotFlight flight) {
}
