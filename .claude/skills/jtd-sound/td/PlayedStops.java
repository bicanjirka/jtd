package td;

import td.enemy.BodyArchetype;
import td.tower.TowerFactory.Type;
import td.util.TickSpeed;

/**
 * A row of towers that jammers pass and among which a Juggernaut falls and leaves its blinding field, which stands until
 * the wave is brought to its end, at the speed it is given.
 */
public abstract class PlayedStops extends PlayedTowers {

    private static final double FALLS_AFTER = 52;
    private static final double ENDS_AFTER = 64;

    protected PlayedStops(TickSpeed speed) {
        super(speed, atSpeed(speed, ENDS_AFTER) + 3,
                "veteran (juggernaut e jamming raincloud e jamming raincloud e 2 jamming raincloud)", "");
        for (int x = 6; x <= 9; x++) {
            this.build(Type.SNIPER, x, 3);
            this.build(Type.BURST, x, 6);
        }
        this.send(1);
        this.fell(atSpeed(speed, FALLS_AFTER), BodyArchetype.JUGGERNAUT);
        this.endWave(atSpeed(speed, ENDS_AFTER));
    }

    /** When it is {@code seconds} at the normal speed since the wave was sent. */
    private static double atSpeed(TickSpeed speed, double seconds) {
        return 1 + seconds / speed.multiplier();
    }
}
