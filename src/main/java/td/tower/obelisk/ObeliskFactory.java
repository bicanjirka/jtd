package td.tower.obelisk;

import td.enemy.EnemyRegistry;
import td.enemy.LaneBlocks;
import td.path.Lane;
import td.tower.TowerParts;
import td.tower.upgrade.OwnedMechanics;
import td.wave.WaveAnnouncer;

import java.util.List;
import java.util.function.Supplier;

/** Puts an Obelisk together from its parts: the stone, and the Menhirs it drops. */
public final class ObeliskFactory {

    private ObeliskFactory() {
    }

    /**
     * An Obelisk from {@code parts}, holding {@code mechanics}: it strikes at {@code enemies}, keeps time by the waves
     * {@code waves} sends, shares {@code sky} with every other stone, and drops its Menhirs on {@code lanes}, the paths
     * {@code paths} gives.
     */
    public static ObeliskTower of(TowerParts parts, OwnedMechanics<ObeliskMechanic> mechanics, EnemyRegistry enemies,
                                  WaveAnnouncer waves, StoneSky sky, LaneBlocks lanes, Supplier<List<Lane>> paths) {
        return new ObeliskTower(parts, mechanics, enemies, waves, sky,
                new Menhir(mechanics, parts, enemies, lanes, paths, sky));
    }
}
