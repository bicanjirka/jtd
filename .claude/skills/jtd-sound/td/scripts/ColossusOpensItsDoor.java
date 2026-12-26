package td.scripts;

import td.PlayedBoss;
import td.enemy.BodyArchetype;
import td.util.TickSpeed;

/**
 * The Iron Colossus from its coming, and the Molten Core to its fall: a door that opens and slams at the first crossing, one
 * that it is emptied behind at the second, and the core that bursts out there, bleeding twice before it goes out.
 */
public final class ColossusOpensItsDoor extends PlayedBoss {

    public ColossusOpensItsDoor() {
        super(TickSpeed.NORMAL, 138, level("Iron Crossing", "ironColossus", ""));
        this.send(1);
        this.hurt(110, BodyArchetype.COLOSSUS, 0.49);
        this.hurt(117, BodyArchetype.MOLTEN_CORE, 0.8);
        this.hurt(121, BodyArchetype.MOLTEN_CORE, 0.6);
        this.fell(124, BodyArchetype.EMBER);
        this.fell(128, BodyArchetype.MOLTEN_CORE);
    }
}
