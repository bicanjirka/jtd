package td.balance;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import td.enemy.EnemyCatalog;
import td.enemy.RankedEnemy;
import td.fixtures.EnemyFixtures;
import td.wave.EnemySlot;
import td.wave.WaveScript;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

/** The boss a lane already sends is the one whose power is changed, however its script makes it one. */
class BossScriptTest {

    private static final int HEALTH = 1000;

    private final EnemyCatalog catalog = new EnemyCatalog();

    BossScriptTest() {
        this.catalog.register(RankedEnemy.unique(EnemyFixtures.simpleDefinition("chief").withHealthAndPrice(HEALTH, 10), 0));
        this.catalog.register(EnemyFixtures.simpleDefinition("grub"));
    }

    @ParameterizedTest
    @CsvSource({"boss chief, 100", "boss140 chief, 140", "boss (chief), 100", "boss150 (2 e chief) 3 grub, 150",
            "elite (chief 8 e 4 grub), 100", "chief e 2 elite grub, 100", "2 grub boss60 (chief) 2 grub, 60"})
    void aBossTheLaneSendsKeepsItsCompanyAndTakesThePowerAskedForInPlaceOfItsOwn(String lane, int written) {
        BossScript script = new BossScript(lane, "chief", this.catalog);

        String powered = script.at(50);

        assertThat(script.power()).isEqualTo(written);
        assertThat(this.chiefs(powered)).containsExactly(HEALTH / 2);
        assertThat(this.grubs(powered)).isEqualTo(this.grubs(lane));
    }

    @Test
    void aBossTheLaneDoesNotSendIsAddedAfterItsCompany() {
        BossScript script = new BossScript("3 grub", "chief", this.catalog);

        String powered = script.at(200);

        assertThat(script.sends()).isFalse();
        assertThat(this.chiefs(powered)).containsExactly(HEALTH * 2);
        assertThat(this.grubs(powered)).isEqualTo(3);
    }

    @Test
    void aLaneThatSendsTheBossTwiceIsRefusedRatherThanMeasuredWithOneOfThemChanged() {
        BossScript script = new BossScript("2 (boss chief e)", "chief", this.catalog);

        assertThatThrownBy(() -> script.at(50)).isInstanceOf(IllegalArgumentException.class);
    }

    private List<Integer> chiefs(String script) {
        return this.slots(script, "chief").stream().map(slot -> slot.definition().baseHealth()).toList();
    }

    private int grubs(String script) {
        return this.slots(script, "grub").size();
    }

    private List<EnemySlot> slots(String script, String id) {
        return WaveScript.parse(script, this.catalog).spawnSequence().stream().filter(EnemySlot.class::isInstance)
                .map(EnemySlot.class::cast).filter(slot -> slot.definition().id().equals(id)).toList();
    }
}
