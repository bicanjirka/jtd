package td.tower.mortar;

import td.board.BoardGeometry;
import td.enemy.EnemyRegistry;
import td.path.Path;
import td.projectile.ProjectileRoster;
import td.tower.TowerParts;
import td.tower.upgrade.OwnedMechanics;
import td.util.RandomSource;
import td.zone.ZoneRoster;

import java.util.List;
import java.util.function.Supplier;

/**
 * The parts a Mortar is made of, built together since they share its rules, magazine and impact: what sets its rules,
 * what holds its shells, what lands them, what fires them, what a frame reads, its sheet and its nodes' words.
 */
record MortarParts(OwnedMechanics<MortarMechanic> mechanics, MortarRules rules, MortarMagazine magazine,
                   MortarImpact impact, MortarGuns guns, AirStrike strike, MortarSpellCaster caster, MortarScene scene,
                   MortarSheet sheet, MortarNodeWords words) {

    /**
     * The parts of a Mortar built of {@code parts}, holding {@code mechanics}: it shells {@code enemies} along
     * {@code paths}, the loaded level's, draws by {@code random}, fires into {@code projectiles} and {@code zones}, and
     * sends its Air Strike across {@code board}.
     */
    static MortarParts of(TowerParts parts, OwnedMechanics<MortarMechanic> mechanics, EnemyRegistry enemies,
                          RandomSource random, ProjectileRoster projectiles, ZoneRoster zones,
                          Supplier<List<Path>> paths, Supplier<BoardGeometry> board) {
        MortarRules rules = new MortarRules(parts.site(), parts.published(), mechanics);
        MortarShells shells = new MortarShells(parts.site());
        MortarMagazine magazine = new MortarMagazine(rules, random);
        MortarAim aim = new MortarAim(parts.site(), parts.published(), enemies, paths);
        MortarImpact impact = new MortarImpact(enemies, parts.arming(), parts.hits(), zones, shells, rules,
                parts.abilityBars());
        MortarProfiles profiles = new MortarProfiles(parts.site(), parts.published(), mechanics, rules, magazine, shells);
        MortarGuns guns = new MortarGuns(parts.site(), parts.clock(), parts.published(), parts.arming(), projectiles,
                shells, magazine, aim, impact, MortarTower.COOLDOWN_MAX);
        AirStrike strike = new AirStrike(parts.site(), board, projectiles, impact, shells);
        return new MortarParts(mechanics, rules, magazine, impact, guns, strike,
                new MortarSpellCaster(mechanics, rules, random, parts.published(), parts.abilityBars(), aim, shells,
                        strike),
                new MortarScene(parts.published(), mechanics, magazine, profiles, guns, impact, strike),
                new MortarSheet(MortarTower.COOLDOWN_MAX, parts.published(), rules, magazine),
                new MortarNodeWords(parts.published(), parts.tree(), mechanics, rules, magazine));
    }
}
