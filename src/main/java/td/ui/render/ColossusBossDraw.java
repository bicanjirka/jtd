package td.ui.render;

/** What the Iron Colossus's fight shows of its own, and what it leaves for its Molten Core. */
public sealed interface ColossusBossDraw extends FinaleBossDraw permits ColossusDraw, ColossusHeatDraw, ColossusSlagDraw {

    /** How far to either side of a lane's middle its dashes and chevrons reach, in cells: what lies on the ground keeps off that. */
    double SIGNS_CELLS = 0.165;
}
