package td.tower;

import org.junit.jupiter.api.Test;
import td.fixtures.FakeTower;
import td.fixtures.TowerFixtures;
import td.fixtures.WorldFixtures;
import td.stat.Blackouts;
import td.world.GameWorld;

import java.util.List;
import java.util.stream.IntStream;
import java.util.stream.Stream;

import static org.assertj.core.api.Assertions.assertThat;

/** Towers that light others, while enemies keep them dark. */
class BlackoutTest {

    private static final long CASTER = 7;
    private static final long OTHER = 8;

    private final GameWorld world = WorldFixtures.newWorldOnStraightPath();
    private final Blackouts blackouts = this.world.towerFreezes().blackouts();
    /** In a row, the first the nearest to where the board begins. */
    private final List<Tower> lamps = IntStream.range(0, 4).mapToObj(this::lamp).toList();

    private Tower lamp(int x) {
        return FakeTower.giving(this.world, x, 0, TowerModifiers.range(0.5f));
    }

    /** Which of {@code towers} are frozen once their turn at {@code tick} begins, the caster still there. */
    private List<Integer> darkAt(int tick, List<Tower> towers) {
        this.blackouts.keep(CASTER, 0, 0, tick);
        return frozenAt(tick, towers);
    }

    private static List<Integer> frozenAt(int tick, List<Tower> towers) {
        towers.forEach(tower -> tower.beginTick(tick));
        return IntStream.range(0, towers.size()).filter(i -> towers.get(i).isFrozen()).boxed().toList();
    }

    @Test
    void aBlackoutFreezesEveryTowerThatLightsOthersAndNoOther() {
        Tower plain = TowerFixtures.sniper(this.world, 1, 2);

        this.blackouts.putOut(CASTER, 0, 0, 1);

        assertThat(darkAt(1, this.lamps)).containsExactly(0, 1, 2, 3);
        assertThat(darkAt(1, List.of(plain))).isEmpty();
        assertThat(this.lamps.getFirst().buffFor(plain).isNone()).isTrue();
    }

    @Test
    void theNearestAreRelitFirstAndThoseRelitStayLit() {
        this.blackouts.putOut(CASTER, 0, 0, 1);
        darkAt(1, this.lamps);

        this.blackouts.relight(CASTER, 0.25f, this.lamps.get(3).getX(), 0, 2);
        List<Integer> once = darkAt(2, this.lamps);
        this.blackouts.relight(CASTER, 0.5f, 0, 0, 3);

        assertThat(once).containsExactly(0, 1, 2);
        assertThat(darkAt(3, this.lamps)).containsExactly(1, 2);
    }

    @Test
    void oneSoldInTheDarkCountsNoMoreAndOneBuiltInItIsDark() {
        this.blackouts.putOut(CASTER, 0, 0, 1);
        darkAt(1, this.lamps);
        List<Tower> left = Stream.concat(this.lamps.subList(2, 4).stream(), Stream.of(this.lamp(5))).toList();
        List<Integer> built = darkAt(2, left);

        darkAt(3, left);
        this.blackouts.relight(CASTER, 0.34f, 0, 0, 4);

        assertThat(built).containsExactly(0, 1, 2);
        assertThat(darkAt(4, left)).containsExactly(1, 2);
    }

    @Test
    void theDarkOfOneOutlivesTheOtherAndEveryLampLightsOnceNoneKeepsItDark() {
        this.blackouts.putOut(CASTER, 0, 0, 0);
        this.blackouts.putOut(OTHER, 0, 0, 0);

        this.blackouts.keep(OTHER, 0, 0, 1);
        List<Integer> whileOneLives = frozenAt(1, this.lamps);

        assertThat(whileOneLives).containsExactly(0, 1, 2, 3);
        assertThat(frozenAt(2, this.lamps)).isEmpty();
    }

    @Test
    void aTowerKeptDarkTeachesNoOther() {
        Tower pupil = TowerFixtures.sniper(this.world, 1, 2);
        Tower mentor = this.lamps.getFirst();
        float lit = mentor.xpBonusFor(pupil);

        this.blackouts.putOut(CASTER, 0, 0, 1);
        mentor.beginTick(1);

        assertThat(lit).isPositive();
        assertThat(mentor.xpBonusFor(pupil)).isZero();
    }
}
