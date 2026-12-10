package td.ui.render;

/** What a boss's fight shows round it: its light on the ground, the waves its moments send out, what it wears. */
public sealed interface BossDraw extends EnemyOverlayDraw permits BossLightDraw, BossWaveDraw, BossDebrisDraw,
        MonolithStonesDraw, MonolithDraw, CalderaDraw, CalderaCrustDraw, CalderaTrailDraw, CitadelWallDraw, CitadelPlanDraw, CitadelTracksDraw, CitadelFallDraw,
        WinterBoardDraw, WinterSpikesDraw, WinterDraw,
        VigilWindowDraw, VigilCandlesDraw, VigilPanesDraw, VigilDraw, VigilNightDraw {
}
