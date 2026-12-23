package td.scripts;

import td.PlayedTowers;
import td.tower.TowerFactory.Type;
import td.util.TickSpeed;

/** One Aerie beside the end of the short lane at super fast, whose eagles reach who walks out past it in fewer ticks than a pulse takes. */
public final class EaglesAtSuperFast extends PlayedTowers {

    private static final int CASTS = 14;

    public EaglesAtSuperFast() {
        super(TickSpeed.SUPER_FAST, 7, "", "veteran (4 knight e 4 runner e 4 knight)");
        this.build(Type.AERIE, 4, 0, "aerie.moonstone");
        this.send(1);
        for (int i = 0; i < CASTS; i++) {
            this.fillBars(2.5 + i * 0.3);
        }
    }
}
