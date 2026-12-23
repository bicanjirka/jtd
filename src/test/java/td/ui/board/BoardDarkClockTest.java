package td.ui.board;

import org.junit.jupiter.api.Test;
import td.board.BoardGround;
import td.board.BoardMood;
import td.board.Darkness;
import td.damage.Damage;
import td.enemy.DefinedEnemyMob;
import td.enemy.EnemyMob;
import td.enemy.Phases;
import td.fixtures.EnemyFixtures;
import td.fixtures.WorldFixtures;
import td.ui.render.BoardDark;
import td.ui.render.GroundMood;
import td.util.TickRate;

import static org.assertj.core.api.Assertions.assertThat;

class BoardDarkClockTest {

    private static final BoardGround GROUND = BoardGround.floor(0x102030);
    private static final BoardMood BLACK = BoardMood.dark(Darkness.BLACK);
    private static final GroundMood DARKENED = new GroundMood(BLACK, false);

    private static final int HELD_TICKS = 20;
    private static final double HELD_SECONDS = HELD_TICKS / (double) TickRate.TICKS_PER_SECOND;

    private final BoardDarkClock clock = new BoardDarkClock();

    @Test
    void aFightThatEndsWhileTheDarkSweepsInStillLeavesTheLevelsLight() {
        this.clock.next(GroundMood.calm(), GROUND, 0);
        this.clock.next(DARKENED, GROUND, 1);

        for (int seconds = 2; seconds < 20; seconds++) {
            this.clock.next(GroundMood.calm(), GROUND, seconds);
        }

        assertThat(this.clock.next(GroundMood.calm(), GROUND, 20)).isEqualTo(BoardDark.none());
    }

    @Test
    void aFallenBossHoldsItsDarkForItsTicksAndNoLongerThanThatOnceTheTicksHaveStopped() {
        DefinedEnemyMob boss = EnemyFixtures.liveMob(WorldFixtures.newWorldOnStraightPath(), EnemyFixtures.simpleDefinition("boss")
                .withPhases(Phases.startingIn(BLACK)).withMoodHeld(HELD_TICKS));
        EnemyMob[] enemies = {boss};
        this.clock.next(enemies, GROUND, false, 1, 0);
        boss.doDamage(Damage.physical(boss.getHealth()));
        boss.doTick(2);

        BoardDark held = this.clock.next(enemies, GROUND, false, 2, HELD_SECONDS / 2);
        BoardDark stopped = this.clock.next(enemies, GROUND, false, 2, 2 * HELD_SECONDS);

        assertThat(held).isEqualTo(BoardDark.settled(DARKENED));
        assertThat(stopped.mood()).isEqualTo(GroundMood.calm());
    }
}
