package td.balance;

import org.junit.jupiter.api.Test;
import td.fixtures.FakeEnemyMob;
import td.fixtures.FakeSpellCaster;
import td.tower.CastMark;
import td.tower.SpellHolder;
import td.tower.spell.AimShape;
import td.tower.spell.SpellAim;
import td.tower.spell.SpellCaster;
import td.util.RandomSource;

import java.util.List;
import java.util.Optional;
import java.util.stream.LongStream;

import static org.assertj.core.api.Assertions.assertThat;

/** When a bench's hand casts, on towers that hold a spell and nothing else. */
class CastingHandTest {

    private static final int LONGEST_WAIT = 40;
    private static final SpellAim AIM = SpellAim.on(FakeEnemyMob.at(1, 1));

    @Test
    void aReadySpellIsCastWithinTheLongestWaitAndNotAlwaysAfterTheSameOne() {
        List<Integer> waits = LongStream.range(0, 50).mapToObj(seed -> {
            FakeSpellCaster spell = FakeSpellCaster.readySince(AimShape.ENEMY, 0).aimingItselfAt(AIM);
            CastingHand hand = new CastingHand(List.of(new Holder(spell)), LONGEST_WAIT, RandomSource.seeded(seed));
            int tick = 0;
            while (spell.casts().isEmpty() && tick <= LONGEST_WAIT + 1) {
                hand.afterTick(tick++);
            }
            return tick - 1;
        }).toList();

        assertThat(waits).allMatch(wait -> wait <= LONGEST_WAIT);
        assertThat(waits.stream().distinct().count()).isGreaterThan(1);
    }

    @Test
    void aSpellThatFoundNobodyWhenDueIsCastOnceSomebodyIsThere() {
        FakeSpellCaster spell = FakeSpellCaster.readySince(AimShape.ENEMY, 0);
        CastingHand hand = new CastingHand(List.of(new Holder(spell)), LONGEST_WAIT, RandomSource.seeded(1));
        for (int tick = 0; tick <= LONGEST_WAIT; tick++) {
            hand.afterTick(tick);
        }

        spell.aimingItselfAt(AIM);
        hand.afterTick(LONGEST_WAIT + 1);

        assertThat(spell.casts()).containsExactly(AIM);
    }

    /** A tower that is its spell alone. */
    private record Holder(FakeSpellCaster spell) implements SpellHolder {

        @Override
        public Optional<SpellCaster> spellCaster() {
            return Optional.of(this.spell);
        }

        @Override
        public boolean spellReady() {
            return this.spell.ready();
        }

        @Override
        public Optional<CastMark> lastPlayerCast(int gameTime) {
            return Optional.empty();
        }
    }
}
