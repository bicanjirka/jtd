package td.tower.burst;

import org.junit.jupiter.api.Test;
import td.fixtures.FakeAbilityMechanic;
import td.fixtures.FakeTerm;
import td.term.TermText;
import td.tower.ability.AbilityBar;
import td.tower.ability.AbilityCharge;
import td.tower.ability.AbilityUnits;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

class BurstCastsTest {

    private static final FakeTerm SPELL = new FakeTerm("fake.spell", "Spell", TermText.of("a fake ability"));
    private static final FakeTerm OTHER = new FakeTerm("fake.other", "Other", TermText.of("another currency"));

    @Test
    void sparksHeldFollowItsAbilityBar() {
        FakeAbilityMechanic cheap = FakeAbilityMechanic.of(SPELL, FakeAbilityMechanic.SPARK, 2);
        FakeAbilityMechanic dear = FakeAbilityMechanic.of(SPELL, FakeAbilityMechanic.SPARK, 4);
        FakeAbilityMechanic elsewhere = FakeAbilityMechanic.of(SPELL, OTHER, 1);
        List<FakeAbilityMechanic> owned = List.of(cheap, dear, elsewhere);
        AbilityCharge cheapBar = cheap.ability().orElseThrow();
        AbilityCharge dearBar = dear.ability().orElseThrow();
        elsewhere.ability().orElseThrow().earn(AbilityUnits.whole(AbilityBar.CAPACITY));

        int atStart = BurstCasts.held(owned, FakeAbilityMechanic.SPARK);
        cheapBar.earn(AbilityUnits.whole(2));
        dearBar.earn(AbilityUnits.of(1.5f));
        int earned = BurstCasts.held(owned, FakeAbilityMechanic.SPARK);
        cheapBar.spend();
        int afterTheCheapOneCast = BurstCasts.held(owned, FakeAbilityMechanic.SPARK);
        dearBar.earn(AbilityUnits.whole(AbilityBar.CAPACITY));
        int full = BurstCasts.held(owned, FakeAbilityMechanic.SPARK);
        int ofNone = BurstCasts.held(List.of(), FakeAbilityMechanic.SPARK);

        assertThat(earned).isEqualTo(atStart + 2);
        assertThat(afterTheCheapOneCast).isEqualTo(atStart + 1);
        assertThat(full).isEqualTo(AbilityBar.CAPACITY);
        assertThat(ofNone).isZero();
    }
}
