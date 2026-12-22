package td.tower;

import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import td.fixtures.TowerFixtures;
import td.fixtures.WorldFixtures;
import td.stat.DisruptionPenalty;
import td.tower.sniper.SniperTower;
import td.world.GameWorld;
import td.zone.Zone;
import td.zone.ZoneOwner;

import static org.assertj.core.api.Assertions.assertThat;

class TowerHindranceTest {

    @ParameterizedTest
    @CsvSource({
            "0,   0, 0,   false, false",
            "0.4, 0, 0,   true,  false",
            "0,   1, 0,   true,  false",
            "0,   0, 0.5, false, true",
            "0.4, 1, 0.5, true,  true"
    })
    void aTowerIsJammedByLostSpeedOrReachAndBlindedByMissesAndNeitherPassesForTheOther(float speedLost, float cellsLost,
            float missChance, boolean jammed, boolean blinded) {
        GameWorld world = WorldFixtures.newWorldOnBoard(() -> 0.5, 32, 500, 500);
        ComposedTower<SniperTower> tower = TowerFixtures.sniper(world, 0, 0);
        world.zones().add(Zone.jamming(tower.getX(), tower.getY(), 64, Zone.UNTIL_WAVE_END,
                new DisruptionPenalty(speedLost, cellsLost), ZoneOwner.nobody()));
        world.zones().add(Zone.blinding(tower.getX(), tower.getY(), 64, Zone.UNTIL_WAVE_END,
                DisruptionPenalty.blinding(missChance), ZoneOwner.nobody()));

        tower.beginTick(1);

        assertThat(tower.isJammed()).isEqualTo(jammed);
        assertThat(tower.isBlinded()).isEqualTo(blinded);
    }
}
