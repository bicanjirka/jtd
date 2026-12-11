package td.ui.render;

/** What the Last Lap's fight shows of its own. */
public sealed interface LastLapBossDraw extends BossDraw
        permits LastLapLineDraw, LastLapTailDraw, LastLapShadowDraw, LastLapBurstDraw, LastLapFallDraw {
}
