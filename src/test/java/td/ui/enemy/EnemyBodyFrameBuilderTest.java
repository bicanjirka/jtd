package td.ui.enemy;

import org.junit.jupiter.api.Test;
import td.enemy.AffixPower;
import td.enemy.CarriedAffix;
import td.enemy.KindAffix;
import td.enemy.StatAffix;
import td.enemy.TrickAffix;
import td.ui.render.AffixLook;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

class EnemyBodyFrameBuilderTest {

    private static final CarriedAffix IRON = KindAffix.IRON.plain();
    private static final CarriedAffix ARMORED = StatAffix.ARMORED.at(new AffixPower(50));
    private static final CarriedAffix EXALTED = TrickAffix.EXALTED.plain();

    @Test
    void ofSeveralAffixesTheBodyShowsTheSameOneInWhateverOrderTheyWereWritten() {
        assertThat(EnemyBodyFrameBuilder.affixOf(List.of(IRON, ARMORED, EXALTED))).isEqualTo(AffixLook.IRON);
        assertThat(EnemyBodyFrameBuilder.affixOf(List.of(EXALTED, ARMORED, IRON))).isEqualTo(AffixLook.IRON);
        assertThat(EnemyBodyFrameBuilder.affixOf(List.of(ARMORED, EXALTED))).isEqualTo(AffixLook.ARMORED);
        assertThat(EnemyBodyFrameBuilder.affixOf(List.of(EXALTED, ARMORED))).isEqualTo(AffixLook.ARMORED);
        assertThat(EnemyBodyFrameBuilder.affixOf(List.of(EXALTED))).isEqualTo(AffixLook.EXALTED);
        assertThat(EnemyBodyFrameBuilder.affixOf(List.of())).isEqualTo(AffixLook.NONE);
    }
}
