package td.scripts;

import td.PlayedBoss;

import td.enemy.BodyArchetype;
import td.util.TickSpeed;

/** The Pilgrimage from its coming to its fall: the march, the first Elite, its last mile, and its faith gone with the last of those it takes. */
public final class PilgrimageRingsItsBell extends PlayedBoss {

    public PilgrimageRingsItsBell() {
        super(TickSpeed.NORMAL, 130, "boss walker", "");
        this.send(1);
        this.fell(35, BodyArchetype.CIRCLE);
        this.fell(58, BodyArchetype.CIRCLE);
        this.hurt(76, BodyArchetype.PILGRIMAGE, 0.35);
        this.fell(96, BodyArchetype.CIRCLE);
        this.fell(118, BodyArchetype.CIRCLE);
        this.fell(122, BodyArchetype.PILGRIMAGE);
    }
}
