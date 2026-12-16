package td.ui.enemy;

import org.junit.jupiter.api.Test;
import td.enemy.DefinedEnemyMob;
import td.enemy.EnemyCatalog;
import td.enemy.Rank;
import td.fixtures.EnemyFixtures;
import td.ui.render.EnemyLook;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static td.ui.enemy.EnemyFrameBuilds.contextWithStraightPath;

/** What the art has room for and every built-in boss that wears it keeps to, so that no figure on it is cut short. */
class BuiltInBossFiguresTest {

    @Test
    void everyVigilHasACandleForEachSideOfItsWindow() {
        List<DefinedEnemyMob> vigils = bossesLooking(EnemyLook.VIGIL);

        assertThat(vigils).isNotEmpty().allSatisfy(mob -> assertThat(VigilPoses.candles(mob)).isEqualTo(VigilArt.SIX));
    }

    @Test
    void everyPilgrimageHasALampForEachOfItsCalledThatMustFall() {
        List<DefinedEnemyMob> pilgrimages = bossesLooking(EnemyLook.PILGRIMAGE);

        assertThat(pilgrimages).isNotEmpty()
                .allSatisfy(mob -> assertThat(PilgrimagePoses.faith(mob)).isBetween(1, PilgrimagePoses.LAMPS));
    }

    private static List<DefinedEnemyMob> bossesLooking(EnemyLook look) {
        EnemyCatalog catalog = EnemyCatalog.builtIn();
        return catalog.ids().stream().map(id -> catalog.get(id, Rank.BOSS)).filter(boss -> EnemyFrameBuilder.lookFor(boss.archetype()) == look)
                .map(boss -> EnemyFixtures.liveMob(contextWithStraightPath(), boss, Rank.BOSS)).toList();
    }
}
