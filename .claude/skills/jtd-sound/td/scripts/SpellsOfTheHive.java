package td.scripts;

import td.PlayedTowers;
import td.spell.LevelSpell;
import td.util.TickSpeed;

/**
 * The Amber Hive's own spells, in the rounds of the level: an Amber that lies until it is taken, is dropped and taken again;
 * the Honey Wall as the level opens it; and in the second act Archers on a house, then the Pond Splash over their shots.
 */
public final class SpellsOfTheHive extends PlayedTowers {

    public SpellsOfTheHive() {
        super(TickSpeed.NORMAL, 68, hive());
        this.send(1);
        this.castAt(3, LevelSpell.AMBER, 12, 1);
        this.fellFirst(6.9);
        this.endWave(13);
        this.passRounds(15, 9);
        this.send(26);
        this.castAt(52, LevelSpell.ARCHERS, 13, 10);
        this.castAt(59, LevelSpell.SPLASH, 13, 7);
    }
}
