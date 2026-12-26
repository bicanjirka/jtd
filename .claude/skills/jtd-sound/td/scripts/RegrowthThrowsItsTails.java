package td.scripts;

import td.PlayedBoss;
import td.enemy.BodyArchetype;
import td.util.TickSpeed;

/** The Regrowth from its coming to its fall: three tails, two of which are cut off from it while the last falls with it. */
public final class RegrowthThrowsItsTails extends PlayedBoss {

    public RegrowthThrowsItsTails() {
        super(TickSpeed.NORMAL, 46, "boss salamander", "");
        this.send(1);
        this.hurt(8, BodyArchetype.REGROWTH, 0.74);
        this.fellOne(13, BodyArchetype.REGROWTH_TAIL);
        this.hurt(17, BodyArchetype.REGROWTH, 0.49);
        this.hurt(23, BodyArchetype.REGROWTH, 0.24);
        this.fellOne(32, BodyArchetype.REGROWTH_TAIL);
        this.fell(38, BodyArchetype.REGROWTH);
    }
}
