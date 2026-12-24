package td.ui.render;

/** What is drawn in the scene for a zone, past its patch on the floor: what stands on it, or ground that burns plate by plate. */
public sealed interface OnZoneDraw extends BoardDraw permits ZoneStandingDraw, ScorchDraw {
}
