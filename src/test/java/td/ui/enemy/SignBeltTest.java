package td.ui.enemy;

import org.junit.jupiter.api.Test;
import td.effect.EffectKind;
import td.ui.paint.MomentLength;
import td.ui.paint.Symbols;
import td.ui.render.BeltSign;
import td.ui.render.MarkerLook;

import java.util.Arrays;
import java.util.List;
import java.util.OptionalInt;
import java.util.Set;
import java.util.stream.IntStream;

import static org.assertj.core.api.Assertions.assertThat;

class SignBeltTest {

    private static final int LONG_AGO = 1_000;

    private static SignBelt.Worn worn(EffectKind kind) {
        return new SignBelt.Worn(kind, 1, OptionalInt.of(LONG_AGO), 1f);
    }

    private static List<SignBelt.Worn> wornAll(EffectKind... kinds) {
        return Arrays.stream(kinds).map(SignBeltTest::worn).toList();
    }

    private static List<MarkerLook> looks(SignBelt belt) {
        return belt.signs().stream().map(BeltSign::look).toList();
    }

    @Test
    void theBeltKeepsItsFixedOrder() {
        List<SignBelt.Worn> worn = wornAll(EffectKind.REVEALED, EffectKind.SUNDERED, EffectKind.BURN, EffectKind.TOLL,
                EffectKind.PRIORITY);

        SignBelt belt = SignBelt.of(worn, Set.of(), true);

        assertThat(looks(belt)).containsExactly(MarkerLook.TOLL, MarkerLook.PRIORITY, MarkerLook.SUNDERED,
                MarkerLook.REVEALED);
    }

    @Test
    void pastThreeSignsTheRestArePiled() {
        List<SignBelt.Worn> worn = wornAll(EffectKind.TOLL, EffectKind.EXPOSED, EffectKind.SUNDERED, EffectKind.CRACKED,
                EffectKind.WITHERED);

        SignBelt belt = SignBelt.of(worn, Set.of(), false);

        assertThat(belt.signs()).hasSize(worn.size());
        assertThat(belt.piled()).isEqualTo(worn.size() - SignBelt.ROOM);
        assertThat(looks(belt).subList(SignBelt.ROOM, worn.size())).containsExactly(MarkerLook.CRACKED,
                MarkerLook.WITHERED);
    }

    @Test
    void aSelectedEnemyIsUncapped() {
        List<SignBelt.Worn> worn = wornAll(EffectKind.TOLL, EffectKind.EXPOSED, EffectKind.SUNDERED, EffectKind.CRACKED,
                EffectKind.WITHERED);

        SignBelt belt = SignBelt.of(worn, Set.of(EffectKind.TOLL), true);

        assertThat(belt.signs()).hasSize(worn.size());
        assertThat(belt.piled()).isZero();
    }

    @Test
    void theSelectedTowersOwnSignsComeForwardAndNeverPile() {
        Set<EffectKind> focus = Set.of(EffectKind.REVEALED, EffectKind.DEAD_ZONE, EffectKind.WITHERED,
                EffectKind.SICKENED);
        List<SignBelt.Worn> worn = wornAll(EffectKind.TOLL, EffectKind.REVEALED, EffectKind.DEAD_ZONE,
                EffectKind.WITHERED, EffectKind.SICKENED);

        SignBelt belt = SignBelt.of(worn, focus, false);

        assertThat(looks(belt)).containsExactly(MarkerLook.SICKENED, MarkerLook.WITHERED, MarkerLook.DEAD_ZONE,
                MarkerLook.REVEALED, MarkerLook.TOLL);
        assertThat(belt.signs().subList(0, focus.size())).allMatch(BeltSign::forward);
        assertThat(belt.piled()).isEqualTo(worn.size() - focus.size());
    }

    @Test
    void onlyTheBeltDimsUnderFocus() {
        List<SignBelt.Worn> worn = wornAll(EffectKind.FREEZE, EffectKind.BURN, EffectKind.SHIELD, EffectKind.TOLL,
                EffectKind.SUNDERED);

        SignBelt focused = SignBelt.of(worn, Set.of(EffectKind.TOLL, EffectKind.FREEZE), false);
        SignBelt unfocused = SignBelt.of(worn, Set.of(), false);

        assertThat(looks(focused)).containsExactly(MarkerLook.TOLL, MarkerLook.SUNDERED);
        assertThat(focused.signs()).extracting(BeltSign::dimmed).containsExactly(false, true);
        assertThat(unfocused.signs()).noneMatch(BeltSign::dimmed);
    }

    @Test
    void aStackedSignIsFullOnlyAtItsCap() {
        int most = 10;

        List<Integer> below = IntStream.range(1, most).map(n -> SignBelt.strengthOf(n, most)).boxed()
                .toList();

        assertThat(below).allMatch(step -> step >= 1 && step < Symbols.CAPPED).isSorted();
        assertThat(SignBelt.strengthOf(most, most)).isEqualTo(Symbols.CAPPED);
    }

    @Test
    void aSignLandingPopsAndASignEndingFades() {
        SignBelt.Worn landing = new SignBelt.Worn(EffectKind.SUNDERED, 1, OptionalInt.of(0), 1f);
        SignBelt.Worn settled = new SignBelt.Worn(EffectKind.SUNDERED, 1, OptionalInt.of(MomentLength.QUICK.ticks()), 1f);
        SignBelt.Worn ending = new SignBelt.Worn(EffectKind.SUNDERED, 1, OptionalInt.of(LONG_AGO), 0.05f);

        BeltSign landed = SignBelt.of(List.of(landing), Set.of(), false).signs().getFirst();
        BeltSign steady = SignBelt.of(List.of(settled), Set.of(), false).signs().getFirst();
        BeltSign going = SignBelt.of(List.of(ending), Set.of(), false).signs().getFirst();

        assertThat(landed.pop()).isLessThan(1f);
        assertThat(steady.pop()).isEqualTo(1f);
        assertThat(steady.fade()).isZero();
        assertThat(going.fade()).isGreaterThan(0f);
        assertThat(going.pop()).isEqualTo(1f);
    }
}
