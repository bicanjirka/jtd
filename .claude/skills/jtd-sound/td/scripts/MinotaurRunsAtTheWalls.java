package td.scripts;

import td.PlayedBoss;
import td.enemy.BodyArchetype;
import td.spell.LevelSpell;
import td.spell.LevelSpellSet;
import td.util.TickSpeed;

/**
 * The Minotaur from its coming to its fall: a run that Morale stops once its hide is broken, one whose hide breaks too near
 * the wall to be told, one in which its last phase begins, and one that nothing hinders.
 */
public final class MinotaurRunsAtTheWalls extends PlayedBoss {

    public MinotaurRunsAtTheWalls() {
        super(TickSpeed.NORMAL, 88, level("The Labyrinth", "minotaur").withSpells(LevelSpellSet.basic(LevelSpell.MORALE)));
        this.send(1);
        this.hurt(5.5, BodyArchetype.MINOTAUR, 0.95);
        this.castOnTheFirst(7.5, LevelSpell.MORALE);
        this.hurt(20, BodyArchetype.MINOTAUR, 0.66);
        this.wear(35.1, BodyArchetype.MINOTAUR, 0.01);
        this.hurt(60, BodyArchetype.MINOTAUR, 0.33);
        this.fell(80, BodyArchetype.MINOTAUR);
    }
}
