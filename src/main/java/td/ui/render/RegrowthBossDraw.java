package td.ui.render;

/** What the Regrowth's fight shows of its own. */
public sealed interface RegrowthBossDraw extends BossDraw permits RegrowthTailsDraw, RegrowthLaneDraw, RegrowthCordDraw, RegrowthDraw {
}
