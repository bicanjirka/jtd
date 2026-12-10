package td.ui.render;

/** What the Citadel's fight shows of its own. */
public sealed interface CitadelBossDraw extends BossDraw permits CitadelWallDraw, CitadelPlanDraw, CitadelTracksDraw, CitadelFallDraw {
}
