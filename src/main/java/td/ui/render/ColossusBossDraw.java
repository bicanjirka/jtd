package td.ui.render;

/** What the Iron Colossus's fight shows of its own, and what it leaves for its Molten Core. */
public sealed interface ColossusBossDraw extends FinaleBossDraw permits ColossusDraw, ColossusHeatDraw, ColossusSlagDraw {

    /** How far to either side of a lane's middle what lies on the ground keeps off its dashes and chevrons, their wing tips too, in cells. */
    double SIGNS_CELLS = 1.5 * PathMarkerDraw.STRIP_CELLS;
}
