package td.ui.render;

/** What the Minotaur's fight shows of its own. */
public sealed interface MinotaurBossDraw extends FinaleBossDraw permits MinotaurThreadDraw, MinotaurHornDraw, MinotaurChargeDraw,
        MinotaurImpactDraw {
}
