package td.scripts;

import td.PlayedTowers;
import td.tower.TowerFactory.Type;
import td.util.TickSpeed;

/** One Burst that pays for its Thunderstrikes with the enemies it brings close to their end. */
public final class ThunderstrikeOnAPack extends PlayedTowers {

    public ThunderstrikeOnAPack() {
        super(TickSpeed.NORMAL, 40, "soldier (3 column 12 walker)", "");
        this.build(Type.BURST, 6, 3, "burst.thunderstrike");
        this.send(1);
    }
}
