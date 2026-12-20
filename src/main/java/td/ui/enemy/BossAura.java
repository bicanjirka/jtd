package td.ui.enemy;

import td.ui.render.BossLightDraw;
import td.ui.render.BossWaveDraw;
import td.ui.render.EnemyLook;

import java.awt.Graphics2D;
import java.util.Map;

/** What one boss's light looks like on the ground, and what it sends out over it in the moments of its fight. */
interface BossAura {

    /** By boss; any other has the plain one. */
    Map<EnemyLook, BossAura> OF = Map.of(
            EnemyLook.TALOS, new TalosAura(),
            EnemyLook.THUNDER, new StormAura(EnemyLook.THUNDER),
            EnemyLook.LIGHTNING, new StormAura(EnemyLook.LIGHTNING),
            EnemyLook.PILGRIMAGE, new PilgrimageAura(),
            EnemyLook.LONG_WINTER, new LongWinterAura());

    static BossAura of(EnemyLook look) {
        return OF.getOrDefault(look, PlainAura.PLAIN);
    }

    void light(Graphics2D g2, BossLightDraw light, int cell);

    void wave(Graphics2D g2, BossWaveDraw wave, int cell);
}
