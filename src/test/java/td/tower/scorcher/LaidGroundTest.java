package td.tower.scorcher;

import org.junit.jupiter.api.Test;
import td.damage.DamageUnits;
import td.fixtures.BoardFixtures;
import td.fixtures.WorldFixtures;
import td.world.GameWorld;
import td.zone.Zone;
import td.zone.ZoneKind;
import td.zone.ZoneOwner;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

class LaidGroundTest {

    private static final int CELL = BoardFixtures.SCALE;
    /** Patches half a cell in radius, a cell apart, that outlast the test. */
    private static final BurningLine LINE = new BurningLine(DamageUnits.ofPoints(1f), 100_000, 0.5f, 1f);
    private static final float LENGTH = 6f * CELL;

    private final GameWorld world = WorldFixtures.newWorldOnBoard(BoardFixtures.SCALE, 20, 20);
    private final LaidGround ground = new LaidGround(this.world.zones(), ZoneOwner.nobody(), CELL);

    private List<Zone> patches() {
        return this.world.zones().zones().stream().filter(zone -> zone.kind() == ZoneKind.BURNING_GROUND).toList();
    }

    @Test
    void aLineLaysEveryPatchSideBySide() {
        this.ground.layLine(0, 0, 0, LENGTH, LINE);

        assertThat(this.patches()).hasSize(6);
    }

    @Test
    void aLineOnAnotherHeadingLaysNoPatchOverTheGroundStillAlightButOnlyWhereItHasMovedOff() {
        this.ground.layLine(0, 0, 0, LENGTH, LINE);
        int first = this.patches().size();

        this.ground.layLine(0, 0, 0.3, LENGTH, LINE);

        List<Zone> patches = this.patches();
        assertThat(patches).hasSizeGreaterThan(first);
        for (Zone one : patches) {
            for (Zone other : patches) {
                if (one != other) {
                    assertThat(Math.hypot(one.x() - other.x(), one.y() - other.y()))
                            .isGreaterThanOrEqualTo(one.radius() + other.radius() - 1.0);
                }
            }
        }
    }
}
