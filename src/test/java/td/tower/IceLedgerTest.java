package td.tower;

import org.junit.jupiter.api.Test;
import td.effect.DamageSink;
import td.effect.Effect;
import td.effect.EffectKind;
import td.effect.IceKind;
import td.fixtures.FakeEnemyMob;

import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;

class IceLedgerTest {

    private static final int HOLDS = 30;

    @Test
    void aFreezeEndsWithTheTowersOwnIceNotWithIceAnotherSourceLaysOnTheSameTick() {
        DamageSink towers = _ -> {
        };
        DamageSink another = _ -> {
        };
        IceLedger<String> ledger = new IceLedger<>();
        FakeEnemyMob enemy = FakeEnemyMob.at(0, 0);
        enemy.applyEffect(Effect.freeze(HOLDS, IceKind.FROST, towers));
        ledger.froze(enemy, IceKind.FROST, Optional.empty(), "the tower's");

        enemy.expire(EffectKind.FREEZE);
        enemy.applyEffect(Effect.freeze(HOLDS, IceKind.FROST, another));
        List<String> endedAsItsOwnThawed = ledger.settle().stream().map(IceLedger.Freeze::made).toList();
        enemy.expire(EffectKind.FREEZE);
        List<String> endedAsTheOtherThawed = ledger.settle().stream().map(IceLedger.Freeze::made).toList();

        assertThat(endedAsItsOwnThawed).containsExactly("the tower's");
        assertThat(endedAsTheOtherThawed).isEmpty();
    }
}
