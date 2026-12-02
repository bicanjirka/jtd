package td.ui.tower;

import org.junit.jupiter.api.Test;
import td.fixtures.WorldFixtures;
import td.ui.render.ZoneDraw;
import td.ui.render.ZoneLook;
import td.ui.render.ZonePatchDraw;
import td.world.GameWorld;
import td.zone.Zone;
import td.zone.ZoneKind;
import td.zone.ZoneOwner;
import td.zone.ZonePulse;

import java.util.HashSet;
import java.util.List;
import java.util.Set;

import static org.assertj.core.api.Assertions.assertThat;

class ZoneFrameBuilderTest {

    private final GameWorld world = WorldFixtures.newWorld();

    private void addZone(ZoneKind kind, double x, double y, float radius, int lifetimeTicks) {
        this.world.zones().add(new Zone(kind, x, y, radius, lifetimeTicks, ZonePulse.of(100), ZoneOwner.nobody()));
    }

    @Test
    void aZoneIsADiscInItsKindsPatchAtItsPlaceAndRadius() {
        this.addZone(ZoneKind.TAR, 40, 60, 30, 100);
        this.world.zones().doTick(1);

        List<ZonePatchDraw> patches = ZoneFrameBuilder.build(this.world.zones(), List.of(), 2.0);

        assertThat(patches).extracting(ZonePatchDraw::look).containsExactly(ZoneLook.TAR);
        ZoneDraw disc = patches.getFirst().discs().getFirst();
        assertThat(disc.centerX()).isEqualTo(40f);
        assertThat(disc.centerY()).isEqualTo(60f);
        assertThat(disc.radius()).isEqualTo(30f);
        assertThat(disc.fade()).isEqualTo(1f);
        assertThat(disc.phase()).isEqualTo(2f);
    }

    @Test
    void anEndingZoneShrinksInSteps() {
        this.addZone(ZoneKind.TAR, 40, 60, 30, 100);
        Set<Float> shrunk = new HashSet<>();

        for (int tick = 1; tick <= 100; tick++) {
            this.world.zones().doTick(tick);
            ZoneFrameBuilder.build(this.world.zones(), List.of(), tick).stream()
                    .flatMap(patch -> patch.discs().stream())
                    .filter(disc -> disc.radius() < 30f)
                    .forEach(disc -> shrunk.add(disc.radius()));
        }

        assertThat(shrunk).isNotEmpty().hasSizeLessThanOrEqualTo(4);
    }

    @Test
    void aDrawnDiscNeverExceedsItsZone() {
        int[] lifetimes = {7, 13, 100, 333};
        for (int i = 0; i < lifetimes.length; i++) {
            this.addZone(ZoneKind.FROST_GROUND, 100 * i, 0, 20 + i, lifetimes[i]);
        }

        for (int tick = 1; tick <= 333; tick++) {
            this.world.zones().doTick(tick);
            for (ZonePatchDraw patch : ZoneFrameBuilder.build(this.world.zones(), List.of(), tick)) {
                for (ZoneDraw disc : patch.discs()) {
                    assertThat(disc.radius()).isLessThanOrEqualTo(20 + Math.round(disc.centerX() / 100));
                }
            }
        }
    }

    @Test
    void touchingDiscsAreOneCluster() {
        this.addZone(ZoneKind.TAR, 0, 0, 10, 100);
        this.addZone(ZoneKind.TAR, 20, 0, 10, 100);
        this.addZone(ZoneKind.TAR, 38, 0, 10, 100);
        this.addZone(ZoneKind.TAR, 200, 0, 10, 100);
        this.world.zones().doTick(1);

        List<ZonePatchDraw> patches = ZoneFrameBuilder.build(this.world.zones(), List.of(), 2.0);

        assertThat(patches).extracting(patch -> patch.discs().stream().map(ZoneDraw::centerX).toList())
                .containsExactly(List.of(0f, 20f, 38f), List.of(200f));
    }
}
