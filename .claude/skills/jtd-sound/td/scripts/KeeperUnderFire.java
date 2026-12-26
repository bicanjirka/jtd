package td.scripts;

import td.PlayedBoss;
import td.enemy.BodyArchetype;
import td.tower.TowerFactory.Type;
import td.util.TickSpeed;

/**
 * The Keeper of Hours with his escort and with towers that fire at them, for hearing his music under a fight: two regular
 * turns of time, his stand, the glass, a turn after it, and the end. What the towers do to him is made up for by hand.
 */
public final class KeeperUnderFire extends PlayedBoss {

    public KeeperUnderFire() {
        super(TickSpeed.NORMAL, 126, level("The Last Hour", "keeperOfHours e 2 elite timekeeper", "e 5 (3 walker 4 e)", "2 e 5 (2 walker 5 e)"));
        this.build(Type.SNIPER, 4, 3);
        this.build(Type.BURST, 5, 3);
        this.build(Type.MORTAR, 3, 3);
        this.build(Type.BURST, 4, 2);
        this.build(Type.SCORCHER, 8, 3);
        this.build(Type.SCORCHER, 1, 3);
        this.build(Type.BURST, 4, 11);
        this.build(Type.SNIPER, 5, 11);
        this.build(Type.AERIE, 3, 11);
        this.build(Type.SCORCHER, 8, 11);
        this.build(Type.SCORCHER, 1, 11);
        this.build(Type.BURST, 5, 12);
        this.build(Type.BURST, 3, 12);
        this.send(1);
        this.hurt(41, BodyArchetype.KEEPER, 0.49);
        this.hurt(82, BodyArchetype.KEEPER, 0.32);
        // The horde and the turned lanes would let many out at once, and a life lost calls louder than any music.
        for (double at = 50; at < 116; at += 1.5) {
            this.fell(at, BodyArchetype.SANDLING);
            this.fell(at, BodyArchetype.CIRCLE);
            this.fell(at, BodyArchetype.TIMEKEEPER);
        }
        this.fell(116, BodyArchetype.KEEPER);
    }
}
