package td.zone;

import org.junit.jupiter.api.Test;
import td.effect.Effect;
import td.fixtures.EnemyFixtures;
import td.fixtures.FakeEnemyMob;
import td.fixtures.WorldFixtures;
import td.world.GameWorld;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

class HeatGridTest {

    private static final float PLATE = 10f;
    private static final float REACH = 100f;
    private static final int COOLS = 6 * ZoneRoster.PULSE_TICKS;
    private static final int STRENGTH = 900;
    private static final HeatGrid.Fire EVERYWHERE = (_, _) -> true;

    private final GameWorld world = WorldFixtures.newWorld();
    private final HeatGrid heat = HeatGrid.round(100, 100, REACH, PLATE, COOLS);
    private final Zone zone = Zone.cooling(ZoneKind.BURNING_GROUND, this.heat, ZonePulse.of(STRENGTH), new FakeZoneOwner());
    private final FakeEnemyMob enemy = FakeEnemyMob.at(120, 100);
    private int now = 0;

    HeatGridTest() {
        this.world.zones().add(this.zone);
        EnemyFixtures.spawn(this.world, this.enemy);
    }

    /** Ticks the ground, {@code fire} burning on it after each, as a tower's does. */
    private void tick(int ticks, HeatGrid.Fire fire) {
        for (int i = 0; i < ticks; i++) {
            this.world.zones().doTick(this.now++);
            this.heat.light(fire);
        }
    }

    private void cool(int ticks) {
        this.tick(ticks, (_, _) -> false);
    }

    private List<Float> fed() {
        return this.enemy.appliedEffects().stream().map(Effect::fuelLevel).toList();
    }

    @Test
    void groundUnderAFireFeedsNothingHoweverLongTheFireLies() {
        this.tick(3 * COOLS, EVERYWHERE);

        assertThat(this.fed()).isEmpty();
    }

    @Test
    void groundTheFireHasLeftFeedsLessAndLessUntilItIsCold() {
        this.tick(1, EVERYWHERE);
        this.cool(2 * COOLS);

        assertThat(this.fed()).hasSizeGreaterThan(3).isSortedAccordingTo((a, b) -> Float.compare(b, a));
        assertThat(this.fed().getLast()).isPositive().isLessThan(this.fed().getFirst());
        assertThat(this.world.zones().zones()).isEmpty();
    }

    @Test
    void aFireComingBackStartsItsGroundAnew() {
        this.tick(1, EVERYWHERE);
        this.cool(COOLS - 1);
        this.tick(1, EVERYWHERE);
        int before = this.fed().size();
        this.cool(ZoneRoster.PULSE_TICKS);

        assertThat(this.fed()).hasSizeGreaterThan(before);
        assertThat(this.fed().get(before)).isEqualTo(this.fed().getFirst());
    }

    @Test
    void onlyWhereTheFireLayBurns() {
        this.tick(1, (x, _) -> x < 100);
        this.cool(COOLS);

        assertThat(this.fed()).isEmpty();
    }

    @Test
    void groundAlongAHeadingBurnsToItsStraightSidesAndNoFurther() {
        HeatGrid lane = HeatGrid.along(0, 0, Math.PI / 6, REACH, 2.5f * PLATE, PLATE, COOLS);
        lane.light(EVERYWHERE);
        lane.age();
        double cos = Math.cos(Math.PI / 6);
        double sin = Math.sin(Math.PI / 6);

        for (double along = PLATE; along < REACH; along += 1) {
            for (int side : List.of(-1, 1)) {
                double in = side * 2.4 * PLATE;
                double out = side * 2.6 * PLATE;
                assertThat(lane.strengthAt(along * cos - in * sin, along * sin + in * cos)).as("in at %s", along).isPositive();
                assertThat(lane.strengthAt(along * cos - out * sin, along * sin + out * cos)).as("out at %s", along).isZero();
            }
        }
    }
}
