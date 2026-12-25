package td.scripts;

import td.PlayedTowers;
import td.spell.LevelSpell;
import td.tower.TowerFactory.Type;
import td.util.TickSpeed;

/**
 * The Rift's own spells: Morale on an enemy and, a round later, on a tower; the Breach as the level opens it, here after one
 * round, as it takes a file of Walkers and as they walk in again.
 */
public final class SpellsOfTheRift extends PlayedTowers {

    public SpellsOfTheRift() {
        super(TickSpeed.NORMAL, 32, rift(1, "6 walker", "8 walker"));
        this.build(Type.SNIPER, 9, 9);
        this.send(1);
        this.castOnTheFirst(6, LevelSpell.MORALE);
        this.endWave(10);
        this.send(14);
        this.castOnATower(18, LevelSpell.MORALE);
        this.castOnTheFirst(23, LevelSpell.BREACH);
    }
}
