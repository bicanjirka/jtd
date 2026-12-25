package td.scripts;

import td.PlayedTowers;
import td.tower.TowerFactory.Type;
import td.util.TickSpeed;

/** The Ice Shockwave, the Menhir and the Air Strike, a knell and a Release, and runners that leave their haste behind. */
public final class SpellsOfTheStones extends PlayedTowers {

    public SpellsOfTheStones() {
        super(TickSpeed.NORMAL, 75, "veteran (6 knight e 6 walker e 4 runner e 6 knight)", "veteran (4 runner e 4 runner)");
        this.build(Type.AERIE, 9, 6, "aerie.release", "aerie.moonstone");
        this.build(Type.AERIE, 8, 6, "aerie.bloodstone", "aerie.shatter");
        this.build(Type.OBELISK, 8, 9, "obelisk.knell", "obelisk.menhir");
        this.build(Type.OBELISK, 10, 9, "obelisk.sundial");
        this.build(Type.OBELISK, 9, 3, "obelisk.knell", "obelisk.menhir");
        this.build(Type.MORTAR, 7, 6, "mortar.air_strike");
        this.send(1);
        this.readyAll(12);
        this.readyAll(25);
        this.readyAll(40);
        this.readyAll(52);
    }
}
