package td.ui.render;

/** What the Iron Colossus's fight shows of its own, and what it leaves for its Molten Core. */
public sealed interface ColossusBossDraw extends FinaleBossDraw permits ColossusDraw, ColossusHeatDraw {
}
