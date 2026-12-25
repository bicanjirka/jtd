package td.scripts;

import td.PlayedTowers;
import td.tower.TowerFactory.Type;
import td.util.TickSpeed;

/** One tower at a time beside a file of enemies that outlives it: each shot, landing and burst is seen and heard with no other over it. */
public final class TowersOneByOne extends PlayedTowers {

    private static final double FIRST = 16;
    private static final double EACH = 9;
    /** Between one sold and the next built. */
    private static final double PAUSE = 1.5;

    private int built;

    public TowersOneByOne() {
        super(TickSpeed.NORMAL, FIRST + 14 * EACH, "elite (60 (walker 2 e))", "");
        this.send(1);
        this.next(Type.SNIPER, 7, 3);
        this.next(Type.SNIPER, 8, 3, "sniper.ricochet_always");
        this.next(Type.BURST, 9, 3);
        this.next(Type.BURST, 10, 3, "burst.stormcaller");
        this.next(Type.BURST, 6, 3, "burst.hexer");
        this.next(Type.MORTAR, 7, 6);
        this.next(Type.MORTAR, 8, 6, "mortar.aftershock");
        this.next(Type.MORTAR, 9, 6, "mortar.heavy_rack");
        this.next(Type.SCORCHER, 6, 4);
        this.next(Type.SCORCHER, 10, 4, "scorcher.yetis_breath");
        this.next(Type.AERIE, 7, 7);
        this.next(Type.AERIE, 8, 7, "aerie.shatter");
        this.next(Type.OBELISK, 9, 7);
        this.next(Type.OBELISK, 6, 6, "obelisk.sundial");
    }

    private void next(Type type, int x, int y, String... nodes) {
        this.buildFor(FIRST + this.built++ * EACH, EACH - PAUSE, type, x, y, nodes);
    }
}
