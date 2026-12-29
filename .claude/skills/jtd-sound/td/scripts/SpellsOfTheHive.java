package td.scripts;

import td.PlayedTowers;
import td.spell.LevelSpell;
import td.util.TickSpeed;

/**
 * The Amber Hive's own spells, in the rounds of the level: an Amber that lies until it is taken, is dropped and taken again;
 * the Honey Wall as the level opens it and as it comes down; and in the second act Archers on a house, then the Pond Splash over
 * their shots. The Honey Wall and the splash the house caster casts, at its own moment.
 */
public final class SpellsOfTheHive extends PlayedTowers {

    public SpellsOfTheHive() {
        super(TickSpeed.NORMAL, 106, hive());
        this.send(1);
        this.castAt(3, LevelSpell.AMBER, 12, 1);
        this.fellFirst(6.9);
        this.endWave(13);
        this.passRounds(15, 4);
        this.send(20);
        this.endWave(56);
        this.passRounds(58, 5);
        this.send(64);
        this.castAt(90, LevelSpell.ARCHERS, 13, 10);
    }
}
