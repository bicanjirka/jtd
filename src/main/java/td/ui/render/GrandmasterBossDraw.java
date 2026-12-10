package td.ui.render;

/** What the Grandmaster's fight shows of its own. */
public sealed interface GrandmasterBossDraw extends BossDraw permits GrandmasterBoardDraw, GrandmasterFieldDraw,
        GrandmasterBannerDraw, GrandmasterPlatesDraw, GrandmasterPieceDraw {
}
