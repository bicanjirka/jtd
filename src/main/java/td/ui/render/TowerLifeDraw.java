package td.ui.render;

/** What lives round a tower beyond its own picture: its birds, its glow, a cut through it, and its going. */
public sealed interface TowerLifeDraw extends TowerEffectDraw permits FlockDraw, EagleFlightDraw,
        TowerDepartDraw, TowerGlowDraw, TowerCutDraw, TowerSeamDraw, TowerDarkDraw, TowerWakeDraw, MenhirDraw {
}
