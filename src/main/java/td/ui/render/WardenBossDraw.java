package td.ui.render;

/** What the Warden's fight shows of its own. */
public sealed interface WardenBossDraw extends FinaleBossDraw permits WardenCombDraw, WardenThreadDraw, WardenCordDraw, WardenHoneyDraw, WardenAmberDraw,
        WardenDropDraw, WardenFlightDraw {
}
