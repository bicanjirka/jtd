package td.scripts;

import td.PlayedTowers;
import td.tower.TowerFactory.Type;
import td.util.TickSpeed;

/** The Eagles, the Menhir and the Air Strike, all cast at super fast on the tick before their wave ends, with no pulse between the two. */
public final class SpellsAsTheWaveEnds extends PlayedTowers {

    public SpellsAsTheWaveEnds() {
        super(TickSpeed.SUPER_FAST, 6, "", "veteran (4 knight e 4 runner e 4 knight)");
        this.build(Type.AERIE, 4, 0, "aerie.moonstone");
        this.build(Type.OBELISK, 5, 3, "obelisk.menhir");
        this.build(Type.MORTAR, 7, 6, "mortar.air_strike");
        this.send(1);
        this.fillBarsAsTheWaveEnds(3);
    }
}
