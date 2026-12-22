package td.ui.render;

/** What a level's own spell leaves on the board while it works. */
public sealed interface LevelSpellDraw extends BoardDraw permits TetherCordDraw, BreachDraw {
}
