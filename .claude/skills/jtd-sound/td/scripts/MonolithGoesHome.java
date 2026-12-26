package td.scripts;

import td.PlayedBoss;
import td.enemy.BodyArchetype;
import td.util.TickSpeed;

/** The Monolith from its coming to its fall: it breaks and opens with a skin after each, mends when it is left alone, and makes its last stand. */
public final class MonolithGoesHome extends PlayedBoss {

    public MonolithGoesHome() {
        super(TickSpeed.NORMAL, 48, level("The Rift", "", "", "boss monolith"));
        this.send(1);
        this.hurt(9, BodyArchetype.MONOLITH, 0.65);
        this.wear(16, BodyArchetype.MONOLITH, 0.05);
        this.hurt(21, BodyArchetype.MONOLITH, 0.32);
        this.hurt(31, BodyArchetype.MONOLITH, 0.07);
        this.fell(35, BodyArchetype.MONOLITH);
    }
}
