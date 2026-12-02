package td.ui.render;

/** What lives round a tower beyond its own picture: its nest, its birds, its glow, and its going. */
public sealed interface TowerLifeDraw extends TowerEffectDraw permits MissileRingDraw, NestDraw, FlockDraw,
        TowerDepartDraw, TowerGlowDraw {
}
