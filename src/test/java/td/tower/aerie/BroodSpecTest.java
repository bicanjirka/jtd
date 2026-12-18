package td.tower.aerie;

import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.stream.IntStream;

import static org.assertj.core.api.Assertions.assertThat;

class BroodSpecTest {

    private static List<MissileKind> firstSix(BroodSpec brood) {
        return IntStream.rangeClosed(1, 6).mapToObj(brood::kindOf).toList();
    }

    @Test
    void frostAloneMakesOnlyFrost() {
        assertThat(firstSix(BroodSpec.frostOnly())).containsOnly(MissileKind.FROST);
    }

    @Test
    void aSecondKindComesEveryThirdMissile() {
        BroodSpec brood = BroodSpec.frostOnly().withSecond(MissileKind.RUBY);

        assertThat(firstSix(brood)).containsExactly(MissileKind.FROST, MissileKind.FROST, MissileKind.RUBY,
                MissileKind.FROST, MissileKind.FROST, MissileKind.RUBY);
    }

    @Test
    void aRichBroodBringsTheSecondKindEverySecondMissile() {
        BroodSpec brood = BroodSpec.frostOnly().withSecond(MissileKind.SHADE).richer();

        assertThat(firstSix(brood)).containsExactly(MissileKind.FROST, MissileKind.SHADE, MissileKind.FROST,
                MissileKind.SHADE, MissileKind.FROST, MissileKind.SHADE);
    }

    @Test
    void aStoneThatFillsTheSpecialPlacesPutsItsMissileWhereTheSecondKindStoodRichOrNot() {
        BroodSpec filled = BroodSpec.frostOnly().withSecond(MissileKind.SHADE)
                .fillingEverySpecialPlace(MissileKind.MOONSTONE);

        assertThat(filled.places()).containsExactly(MissileKind.FROST, MissileKind.FROST, MissileKind.MOONSTONE);
        assertThat(filled.richer().places()).containsExactly(MissileKind.FROST, MissileKind.MOONSTONE);
    }

    @Test
    void twoKindsBesideFrostEachTakeAPlaceOfTheRoundAndARichOneLeavesNoFrost() {
        BroodSpec both = BroodSpec.frostOnly().withSecond(MissileKind.RUBY).withSecond(MissileKind.SHADE);

        assertThat(firstSix(both)).containsExactly(MissileKind.FROST, MissileKind.RUBY, MissileKind.SHADE,
                MissileKind.FROST, MissileKind.RUBY, MissileKind.SHADE);
        assertThat(both.richer().places()).containsExactly(MissileKind.RUBY, MissileKind.SHADE);
    }

    @Test
    void thePlacesAreTheSameWhicheverOwnedNodeShapedTheSpecFirst() {
        BroodSpec secondFirst = BroodSpec.frostOnly().withSecond(MissileKind.SHADE).withSecond(MissileKind.RUBY)
                .fillingEverySpecialPlace(MissileKind.MOONSTONE).richer();
        BroodSpec stoneFirst = BroodSpec.frostOnly().richer().fillingEverySpecialPlace(MissileKind.MOONSTONE)
                .withSecond(MissileKind.RUBY).withSecond(MissileKind.SHADE);

        assertThat(stoneFirst).isEqualTo(secondFirst);
    }

    @Test
    void onlyFrostAndTheKindsAPlaceHoldsMayStayInTheNest() {
        BroodSpec brood = BroodSpec.frostOnly().withSecond(MissileKind.SHADE)
                .fillingEverySpecialPlace(MissileKind.MOONSTONE);

        assertThat(List.of(MissileKind.FROST, MissileKind.MOONSTONE)).allMatch(brood::owns);
        assertThat(List.of(MissileKind.SHADE, MissileKind.RUBY)).noneMatch(brood::owns);
    }
}
