package td.scripts;

import td.PlayedBoss;
import td.enemy.BodyArchetype;
import td.tower.TowerFactory.Type;
import td.util.TickSpeed;

/**
 * The Grandmaster in the round of his own level, with those at his heels and with towers that fire at them, for hearing his music
 * under a fight. Nothing here waits for a bar line; what the towers do to him and his Knights is made up for by hand.
 */
public final class GrandmasterUnderFire extends PlayedBoss {

    public GrandmasterUnderFire() {
        super(TickSpeed.NORMAL, 111, hive().fromRound(10));
        this.build(Type.SNIPER, 8, 3);
        this.build(Type.BURST, 9, 2);
        this.build(Type.MORTAR, 10, 3);
        this.build(Type.BURST, 8, 4);
        this.build(Type.SCORCHER, 8, 5);
        this.build(Type.SNIPER, 12, 4);
        this.send(1);
        this.fellOne(19.3, BodyArchetype.SQUARE);
        this.fellOne(24.1, BodyArchetype.SQUARE);
        this.fellOne(26.7, BodyArchetype.SQUARE);
        this.fell(33.2, BodyArchetype.SQUARE);
        this.fellOne(47.4, BodyArchetype.SQUARE);
        this.fellOne(50.9, BodyArchetype.SQUARE);
        this.fell(54.6, BodyArchetype.SQUARE);
        this.hurt(60.3, BodyArchetype.GRANDMASTER, 0.49);
        this.fellOne(77.7, BodyArchetype.SQUARE);
        this.fellOne(79.2, BodyArchetype.SQUARE);
        this.fellOne(83.8, BodyArchetype.SQUARE);
        this.fellOne(84.5, BodyArchetype.SQUARE);
        this.fell(88.1, BodyArchetype.SQUARE);
        this.fell(94.9, BodyArchetype.GRANDMASTER);
    }
}
