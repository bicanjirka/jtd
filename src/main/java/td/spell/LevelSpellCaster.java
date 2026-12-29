package td.spell;

import td.tower.spell.SpellCaster;

/** A level's own spell as the book works it beside its casts. */
interface LevelSpellCaster extends SpellCaster {

    /** Each tick, before the towers' turns: what it does while it lasts, and what ran its time is let go. */
    void settle(int gameTime);

    /** Everything it holds on the board is let go. */
    void letGo();
}
