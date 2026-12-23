package td.tower.aerie;

import td.board.BoardGeometry;
import td.enemy.EnemyRegistry;
import td.enemy.ExitWatch;
import td.path.Lane;
import td.projectile.ProjectileRoster;
import td.tower.TowerParts;
import td.tower.upgrade.OwnedMechanics;

import java.util.List;
import java.util.function.Supplier;

/** Puts an Aerie together from its parts: the nest, the ice, the stone's spell and its sheet, each told the others. */
public final class AerieFactory {

    private AerieFactory() {
    }

    /**
     * An Aerie from {@code parts}, holding {@code mechanics}: it hunts {@code enemies} with missiles it adds to
     * {@code projectiles}, its Alarm and its eagles ask {@code exitWatch}, its eagles take an enemy near the end of one
     * of {@code lanes}, and its ring of ice crosses {@code board}.
     */
    public static AerieTower of(TowerParts parts, OwnedMechanics<AerieMechanic> mechanics, EnemyRegistry enemies,
                                ExitWatch exitWatch, ProjectileRoster projectiles, BoardGeometry board,
                                Supplier<List<Lane>> lanes) {
        AerieSpecCache specs = new AerieSpecCache(parts.site(), parts.published(), mechanics);
        AerieBrood brood = new AerieBrood(parts.published(), AerieTower.COOLDOWN_MAX, exitWatch);
        AerieIce ice = new AerieIce(parts.site(), parts.clock(), enemies, parts.hits());
        AerieSpells spells = new AerieSpells(parts.site(), parts.clock(), enemies, exitWatch, parts.hits(),
                parts.published(), parts.abilityBars(), ice, brood, board, specs::now);
        AerieImpact impact = new AerieImpact(parts.arming(), parts.hits(), ice, brood, spells, specs::now);
        AerieSpec bare = AerieSpec.from(parts.site().viewpoint(0f));
        AerieSheet sheet = new AerieSheet(parts.site(), parts.published(), brood, specs::now,
                () -> mechanics.nodeBringing(mechanic -> mechanic.refineSpec(bare).releases()));
        return new AerieTower(parts.site(), enemies, projectiles, parts.arming(), mechanics, specs, brood, ice, impact,
                spells, new AerieSpellCaster(mechanics, spells, parts.abilityBars(), parts.site(), lanes), sheet);
    }
}
