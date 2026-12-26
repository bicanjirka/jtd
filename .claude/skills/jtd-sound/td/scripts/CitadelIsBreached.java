package td.scripts;

import td.PlayedBoss;

import td.enemy.BodyArchetype;
import td.util.TickSpeed;

/** The Citadel from its coming to its fall: its three walls, each broken, and how long it reels after each. */
public final class CitadelIsBreached extends PlayedBoss {

    public CitadelIsBreached() {
        super(TickSpeed.NORMAL, 72, "boss juggernaut", "");
        this.send(1);
        this.hurt(8, BodyArchetype.CITADEL, 0.75);
        this.wear(12, BodyArchetype.CITADEL, 0.02);
        this.hurt(20, BodyArchetype.CITADEL, 0.5);
        this.wear(25, BodyArchetype.CITADEL, 0.02);
        this.hurt(35, BodyArchetype.CITADEL, 0.25);
        this.wear(44, BodyArchetype.CITADEL, 0.02);
        this.fell(60, BodyArchetype.CITADEL);
    }
}
