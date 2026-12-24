package td.ui.render;

/** What lives round a tower beyond its own picture: its birds, what enemies hold it with, a cut through it, its going, what it casts. */
public sealed interface TowerLifeDraw extends TowerEffectDraw permits FlockDraw, EagleFlightDraw,
        TowerDepartDraw, TowerBandDraw, TowerSnagDraw, TowerCutDraw, TowerSeamDraw, TowerDarkDraw, TowerWakeDraw, MenhirDraw,
        MenhirGroundDraw, ThrownLightDraw {
}
