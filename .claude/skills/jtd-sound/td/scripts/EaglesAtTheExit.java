package td.scripts;

import td.PlayedTowers;
import td.tower.TowerFactory.Type;
import td.util.TickSpeed;

/** One Aerie, too weak to hold the short lane, whose eagles carry back who comes near its end: out, over their prey and home. */
public final class EaglesAtTheExit extends PlayedTowers {

    public EaglesAtTheExit() {
        super(TickSpeed.NORMAL, 60, "", "veteran (2 knight e 4 runner e 2 knight)");
        this.build(Type.AERIE, 8, 6, "aerie.moonstone");
        this.send(1);
        this.fillBars(5);
        this.fillBars(25);
        this.fillBars(35);
        this.fillBars(45);
    }
}
