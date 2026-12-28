package td.scripts;

import td.PlayedBoss;
import td.enemy.BodyArchetype;
import td.util.TickSpeed;

/** The Warden from her coming to her fall: a seal whose shell is broken, one that holds, and the frenzy she comes out in. */
public final class WardenSealsHerself extends PlayedBoss {

    public WardenSealsHerself() {
        super(TickSpeed.NORMAL, 60, level("The Amber Hive", "warden", "", "", ""));
        this.send(1);
        this.hurt(12, BodyArchetype.WARDEN, 0.49);
        this.fell(15, BodyArchetype.NURSE);
        this.wear(17, BodyArchetype.WARDEN, 0.07);
        this.hurt(27, BodyArchetype.WARDEN, 0.18);
        this.fell(52, BodyArchetype.WARDEN);
    }
}
