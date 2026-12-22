package td.ui.render;

/** What the player's spells put on the board: the aim held in hand, and what a level's own spell holds. */
public sealed interface PlayerSpellDraw extends BoardDraw permits AimDraw, LevelSpellDraw {
}
