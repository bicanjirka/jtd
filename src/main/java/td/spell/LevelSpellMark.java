package td.spell;

/** What one of the level's own spells has on the board, for whoever shows it or lets it be heard. */
public sealed interface LevelSpellMark permits MoraleMark, BreachMark, AmberMark, HoneyMark, ArcherMark, SplashMark {
}
