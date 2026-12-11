package td.balance;

import org.junit.jupiter.api.Test;
import td.enemy.Rank;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

/** How far a boss got, which the health it is given is searched by. */
class BossTrialTest {

    @Test
    void aFightOfSeveralBodiesGetsAsFarAsTheFurthestOfThem() {
        List<PlayRecord.EnemyEnd> ends = List.of(killed(boss(), 0.3), killed(boss(), 0.7), killed(boss(), 0.5));

        double reach = BossTrial.reach(ends);

        assertThat(reach).isEqualTo(0.7);
    }

    @Test
    void aBossThatLeaksGetsFurtherThanOneKilledAtTheExitByTheHealthItKept() {
        List<PlayRecord.EnemyEnd> ends = List.of(killed(boss(), 0.99), leaked(boss(), 0.25));

        double reach = BossTrial.reach(ends);

        assertThat(reach).isEqualTo(1.25);
    }

    @Test
    void itsCompanyCountsForNothingHoweverFarItGets() {
        PlayRecord.Foe company = PlayRecord.Foe.of("company", Rank.CHAMPION, 100, 0);
        List<PlayRecord.EnemyEnd> ends = List.of(killed(boss(), 0.4), leaked(company, 1.0));

        double reach = BossTrial.reach(ends);

        assertThat(reach).isEqualTo(0.4);
    }

    private static PlayRecord.Foe boss() {
        return PlayRecord.Foe.of("boss", Rank.BOSS, 1000, 0).asTheBoss();
    }

    private static PlayRecord.EnemyEnd killed(PlayRecord.Foe foe, double progress) {
        return new PlayRecord.EnemyEnd(foe, 1, false, new PlayRecord.Spot(0, 0, progress, 0));
    }

    private static PlayRecord.EnemyEnd leaked(PlayRecord.Foe foe, double healthLeft) {
        return new PlayRecord.EnemyEnd(foe, 1, true, new PlayRecord.Spot(0, 0, 1.0, healthLeft));
    }
}
