package td.scripts;

import td.PlayedTowers;
import td.enemy.BodyArchetype;
import td.util.TickSpeed;

/**
 * One boss alone in its round: it is hurt to the health its last phase begins with, for which the game stands still, and
 * then brought down, which wins the level in the same tick.
 */
public final class BossBreaksAndFalls extends PlayedTowers {

    public BossBreaksAndFalls() {
        super(TickSpeed.NORMAL, 36, "boss magma", "");
        this.send(1);
        this.hurt(18, BodyArchetype.CALDERA, 0.5);
        this.fell(27, BodyArchetype.CALDERA);
    }
}
