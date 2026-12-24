package td.tower.obelisk;

import td.enemy.EnemyRegistry;
import td.enemy.LaneBlocks;
import td.path.Lane;
import td.tower.TowerParts;
import td.tower.upgrade.OwnedMechanics;
import td.wave.WaveAnnouncer;

import java.util.List;
import java.util.function.Supplier;

/** Puts an Obelisk together from its parts: what its field, its shadow and its rune do, and the Menhirs it drops. */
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
        Menhir menhir = new Menhir(mechanics, parts.abilityBars(), parts.clock(), parts.site(), parts.hits(), enemies, lanes,
                paths, sky);
        return new ObeliskTower(parts.site(), parts.published(), parts.arming(), mechanics, enemies, waves, sky,
                new FieldStriker(parts.published(), parts.arming(), parts.hits()),
                new ShadowCaster(parts.site(), enemies, waves, sky, parts.arming(), parts.hits()),
                new RuneStriker(parts.published(), parts.arming(), parts.hits(), sky), menhir);
    }
}
