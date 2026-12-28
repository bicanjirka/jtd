package td.ui.render;

/**
 * Anything drawn on the board over its ground, painted in the one order {@link RenderFrame#scene()} holds: by how high
 * it stands, then from the far edge to the near one.
 */
public sealed interface BoardDraw permits EnemyDraw, EnemyOverlayDraw, TowerEffectDraw, ProjectileDraw, TowerSpriteDraw,
        TowerGroundDraw, UpgradeArrowDraw, CritSparkDraw, BlastGroundDraw,
        OnZoneDraw, DamageNumberDraw, PlayerSpellDraw, SceneryDraw, EdgeDraw {

    /** Whether it lies flat on the ground, under everything that stands; the scene holds all that does first. */
    default boolean liesOnGround() {
        return DrawHeight.of(this) == DrawHeight.GROUND;
    }

    /** What it shows, however much of that is seen yet. */
    default BoardDraw unedged() {
        return this;
    }
}
