package td.scripts;

import td.PlayedBoss;
import td.enemy.BodyArchetype;
import td.util.TickSpeed;

/**
 * The Landslide from its coming to its fall: the whole breaks, then each half, then two quarters one by one and two at once,
 * and its eighths fall one after another.
 */
public final class LandslideComesApart extends PlayedBoss {

    public LandslideComesApart() {
        super(TickSpeed.NORMAL, 64, "boss golem", "");
        this.send(1);
        this.fellOne(8, BodyArchetype.LANDSLIDE);
        this.fellOne(14, BodyArchetype.LANDSLIDE);
        this.fellOne(17, BodyArchetype.LANDSLIDE);
        this.fellOne(20, BodyArchetype.LANDSLIDE);
        this.fellOne(23, BodyArchetype.LANDSLIDE);
        this.fellOne(26, BodyArchetype.LANDSLIDE);
        this.fellOne(26, BodyArchetype.LANDSLIDE);
        for (int eighth = 0; eighth < 8; eighth++) {
            this.fellOne(30 + 3 * eighth, BodyArchetype.LANDSLIDE);
        }
    }
}
