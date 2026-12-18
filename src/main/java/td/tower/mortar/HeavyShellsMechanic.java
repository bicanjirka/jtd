package td.tower.mortar;

import td.term.TermText;
import td.tower.TowerTerm;

/**
 * Heavy shells: the magazine draws Heavies among its Normals. It names what every Mortar does from the start; the draw
 * itself is the magazine's, so the tower holds no check for it.
 */
public final class HeavyShellsMechanic implements MortarMechanic {

    @Override
    public TermText describe() {
        return TermText.of("its magazine draws ").plus(TowerTerm.HEAVY_SHELL)
                .plus(" shells by lot among its Normal ones");
    }
}
