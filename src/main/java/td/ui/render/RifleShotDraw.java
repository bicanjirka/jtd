package td.ui.render;

/** A Sniper's shot: the line of its sight, the bullet, where it strikes, the ground it struck along, an execution. */
public sealed interface RifleShotDraw extends TowerEffectDraw permits LaserDraw, BulletDraw, BulletHitDraw, ShockWakeDraw, ExecutionDraw {
}
