package td.spell;

import td.tower.spell.SpellCaster;

import java.util.List;

/** A level's own spell as the book works it beside its casts. */
interface LevelSpellCaster extends SpellCaster {

    /** Each tick, before the towers' turns: what it does while it lasts, only to be seen unless {@code enemiesOut}, and what ran its time is let go. */
    void settle(int gameTime, boolean enemiesOut);

    /** The round is over: nothing it holds acts from here on, and what is only to be seen of it may run out. */
    default void roundOver(int gameTime) {
        this.letGo();
    }

    /** Everything it holds on the board is let go. */
    void letGo();

    /** What it has on the board now. */
    List<? extends LevelSpellMark> marks();
}
