package td.scripts;

import td.PlayedBoss;

import td.enemy.BodyArchetype;
import td.util.TickSpeed;

/** The Haunting from its coming to its fall: a stretch left in mist and one hurt enough, its wail, the Shades out of the mist, and the last phase once they are gone. */
public final class HauntingLeavesItsMist extends PlayedBoss {

    public HauntingLeavesItsMist() {
        super(TickSpeed.NORMAL, 128, level("The Rift", "", "", "boss ghost"));
        this.send(1);
        this.wear(26, BodyArchetype.HAUNTING, 0.05);
        this.hurt(39, BodyArchetype.HAUNTING, 0.6);
        this.hurt(51, BodyArchetype.HAUNTING, 0.3);
        this.fell(81, BodyArchetype.SHADE);
        this.wear(98, BodyArchetype.HAUNTING, 0.05);
        this.fell(114, BodyArchetype.HAUNTING);
    }
}
