package td.scripts;

import td.PlayedBoss;

import td.enemy.BodyArchetype;
import td.util.TickSpeed;

/** The Grandmaster from his coming to his fall: his Knights taken one by one, two sets sent in his place, and his last phase. */
public final class GrandmasterMovesHisPieces extends PlayedBoss {

    public GrandmasterMovesHisPieces() {
        super(TickSpeed.NORMAL, 62, "boss knight", "");
        this.send(1);
        this.fellOne(9, BodyArchetype.SQUARE);
        this.fellOne(11, BodyArchetype.SQUARE);
        this.fell(13, BodyArchetype.SQUARE);
        this.fellOne(26, BodyArchetype.SQUARE);
        this.fell(28, BodyArchetype.SQUARE);
        this.hurt(31, BodyArchetype.GRANDMASTER, 0.49);
        this.fellOne(44, BodyArchetype.SQUARE);
        this.fell(47, BodyArchetype.SQUARE);
        this.fell(51, BodyArchetype.GRANDMASTER);
    }
}
