package td.ui.render;

/** What the Vigil's fight shows of its own. */
public sealed interface VigilBossDraw extends BossDraw permits VigilWindowDraw, VigilCandlesDraw, VigilPanesDraw, VigilDraw, VigilNightDraw {
}
