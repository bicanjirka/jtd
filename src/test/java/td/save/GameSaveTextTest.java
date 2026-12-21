package td.save;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import td.damage.DamageCount;
import td.path.Breach;
import td.path.Vec2;
import td.result.BossRow;
import td.tower.TowerBests;
import td.tower.TowerFactory;
import td.tower.TowerTotals;
import td.tower.ability.AbilityUnits;
import td.tower.mortar.ShellKind;

import java.util.List;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;

class GameSaveTextTest {

    private static final String FORMAT_LINE = "format " + GameSaveText.FORMAT + "\n";
    private static final String GAME = FORMAT_LINE + "level Curly Path\nwave 17\neconomy 120 3400 5\n";

    @Test
    void aTowerLineMissingItsTallyIsAProblemNotASave() {
        String text = FORMAT_LINE + "level Curly Path\nwave 17\neconomy 120 3400 5\ntower SNIPER 6 11 400\n";

        GameSaveText.Read read = GameSaveText.read(text);

        assertThat(read.save()).isEmpty();
        assertThat(read.problem()).contains("tower SNIPER 6 11 400");
    }

    @Test
    void aSaveOfAnotherFormatIsAProblemNotASave() {
        String text = "format 1\nlevel Curly Path\nwave 17\neconomy 120 3400 5\n";

        GameSaveText.Read read = GameSaveText.read(text);

        assertThat(read.save()).isEmpty();
        assertThat(read.problem()).contains("format 1");
    }

    @Test
    void aSaveWithAByteOrderMarkReadsAsWithout() {
        String text = FORMAT_LINE + "level Curly Path\nwave 17\neconomy 120 3400 5\n";

        GameSaveText.Read read = GameSaveText.read("﻿" + text);

        assertThat(read.save()).isEqualTo(GameSaveText.read(text).save());
        assertThat(read.save()).isPresent();
    }

    @Test
    void aLevelNameWithSpacesAndATowerWithNoUpgradesReadBack() {
        String text = FORMAT_LINE + "level Twisted Hourglass\nwave 4\neconomy 50 0 5\ntower MORTAR 3 2 0 0 0\n";

        GameSaveText.Read read = GameSaveText.read(text);

        assertThat(read.save()).hasValueSatisfying(save -> {
            assertThat(save.level()).isEqualTo("Twisted Hourglass");
            assertThat(save.towers()).singleElement().satisfies(tower -> assertThat(tower.nodes()).isEmpty());
        });
        assertThat(GameSaveText.write(read.save().orElseThrow())).isEqualTo(text);
    }

    @Test
    void everyFactOfAGameBetweenRoundsReadsBackAsWritten() {
        String text = FORMAT_LINE + """
                level Curly Path
                wave 9
                economy 120 3400 5
                seed -4116902350129335519
                leaked 3 7
                bonus 0 40
                bonus 2 55
                damage 1250000 480000
                truedamage 0 36000
                tower OBELISK 4 7 400 123456 40 paid=97 xp+=0.25 charge=3.0625,0.003125 best=5400 blast=14000x6 base.attune +base.awaken
                tower OBELISK 9 7 0 0 0 paid=112 unused=tower base.attune
                magazine 2 2 fired=TAR NORMAL HEAVY NUKE NAPALM TAR CRYO FLARE NORMAL NORMAL HEAVY
                spells 2 SNIPER BURST
                breach 1 2 breaker 6.5 0.1 -1.5707963267948966
                sold SNIPER 2 61000 12 best=3000
                sold MORTAR 1 90 0 best=30 blast=90x3
                boss first 1320 KILLED 412
                boss second 77 GOT_THROUGH 0
                """;

        GameSave save = GameSaveText.read(text).save().orElseThrow();

        assertThat(save.seed()).isEqualTo(-4116902350129335519L);
        assertThat(save.history().leaked()).containsExactlyInAnyOrder(3, 7);
        assertThat(save.history().bonusesPaid()).containsEntry(0, 40).containsEntry(2, 55);
        assertThat(save.damage()).isEqualTo(new DamageCount(1250000L, 480000L, 0L, 36000L));
        assertThat(save.towers().getFirst().tally().bests()).isEqualTo(new TowerBests(5400L, 14000L, 6));
        assertThat(save.sold().byType()).isEqualTo(Map.of(
                TowerFactory.Type.SNIPER, new TowerTotals.Total(2, 61000L, 12, new TowerBests(3000L, 0L, 0)),
                TowerFactory.Type.MORTAR, new TowerTotals.Total(1, 90L, 0, new TowerBests(30L, 90L, 3))));
        assertThat(save.bosses()).containsExactly(new BossRow("first", BossRow.End.KILLED, 1320, 412),
                new BossRow("second", BossRow.End.GOT_THROUGH, 77, 0));
        assertThat(save.towers().getFirst().paid()).hasValue(97);
        assertThat(save.towers().getFirst().tally().xpCarried()).isEqualTo(0.25f);
        assertThat(save.towers().getFirst().tally().charges())
                .containsExactly(AbilityUnits.of(3.0625f), new AbilityUnits(3125L));
        assertThat(save.towers().getLast().tally().charges()).isEmpty();
        assertThat(save.towers().getFirst().nodes()).containsExactly("base.attune", "base.awaken");
        assertThat(save.towers().getFirst().use().unusedNodes()).containsExactly("base.awaken");
        assertThat(save.towers().getLast().use().allUnused()).isTrue();
        assertThat(save.magazines()).singleElement().satisfies(magazine ->
                assertThat(magazine.shells()).startsWith(ShellKind.NORMAL, ShellKind.HEAVY, ShellKind.NUKE));
        assertThat(save.magazines().getFirst().lastFired()).hasValue(ShellKind.TAR);
        assertThat(save.breaches()).containsExactly(
                new BreachSave(1, new Breach(2, "breaker", new Vec2(6.5, 0.1), -Math.PI / 2)));
        assertThat(save.spells()).isEqualTo(new SpellsSave(2, List.of("SNIPER", "BURST")));
        assertThat(GameSaveText.write(save)).isEqualTo(text);
    }

    @Test
    void aMagazineWithAShellOfNoKnownKindIsAProblemNotASave() {
        String text = FORMAT_LINE + """
                level Curly Path
                wave 9
                economy 120 3400 5
                magazine 2 2 NORMAL BOMBLET
                """;

        GameSaveText.Read read = GameSaveText.read(text);

        assertThat(read.save()).isEmpty();
        assertThat(read.problem()).contains("magazine");
    }

    @Test
    void aSaveWithNoFormatLineIsAProblemNotASave() {
        String text = "level Curly Path\nwave 17\neconomy 120 3400 5\n";

        GameSaveText.Read read = GameSaveText.read(text);

        assertThat(read.save()).isEmpty();
        assertThat(read.problem()).isNotBlank();
    }

    @ParameterizedTest
    @ValueSource(strings = {
        FORMAT_LINE + "wave 17\neconomy 120 3400 5\n",
        FORMAT_LINE + "level\nwave 17\neconomy 120 3400 5\n",
        FORMAT_LINE + "level Curly Path\neconomy 120 3400 5\n",
        FORMAT_LINE + "level Curly Path\nwave 0\neconomy 120 3400 5\n",
        FORMAT_LINE + "level Curly Path\nwave 17\n"
    })
    void aSaveWithoutALevelARoundToComeOrAnEconomyIsAProblemNotASave(String text) {
        GameSaveText.Read read = GameSaveText.read(text);

        assertThat(read.save()).isEmpty();
        assertThat(read.problem()).isNotBlank();
    }

    @Test
    void aLineOfNoKnownKindIsAProblemNotASave() {
        GameSaveText.Read read = GameSaveText.read(GAME + "score 99\n");

        assertThat(read.save()).isEmpty();
        assertThat(read.problem()).contains("score 99");
    }

    @ParameterizedTest
    @ValueSource(strings = {
        "seed many",
        "leaked 3 x",
        "bonus 0 forty",
        "damage 12 lots",
        "tower SNIPER 6 eleven 400 123456 40",
        "tower SNIPER 6 11 400 123456 40 paid=lots",
        "tower SNIPER 6 11 400 123456 40 xp+=half",
        "sold SNIPER two 100 1",
        "boss first soon KILLED 412",
        "tower SNIPER 6 11 400 123456 40 blast=90xmany",
        "magazine 2 b NORMAL",
        "spells some SNIPER",
        "spells -1 SNIPER"
    })
    void aNumberThatIsNotOneIsAProblemNotASave(String line) {
        GameSaveText.Read read = GameSaveText.read(GAME + line + "\n");

        assertThat(read.save()).isEmpty();
        assertThat(read.problem()).contains(line);
    }

    @Test
    void aTowerOfNoKnownTypeIsAProblemNotASave() {
        GameSaveText.Read read = GameSaveText.read(GAME + "tower CATAPULT 6 11 0 0 0\n");

        assertThat(read.save()).isEmpty();
        assertThat(read.problem()).contains("tower CATAPULT 6 11 0 0 0");
    }

    @Test
    void oneGameWritesOneTextWhateverOrderItsRoundsWereGatheredIn() {
        GameSave gathered = GameSaveText.read(GAME + """
                leaked 21 3 30 7 12 1 18 25 9
                bonus 14 60
                bonus 0 40
                bonus 8 55
                bonus 2 45
                tower OBELISK 4 7 400 123456 40 paid=97 +base.awaken +base.attune
                """).save().orElseThrow();
        GameSave reversed = GameSaveText.read(GAME + """
                leaked 9 25 18 1 12 7 30 3 21
                bonus 2 45
                bonus 8 55
                bonus 0 40
                bonus 14 60
                tower OBELISK 4 7 400 123456 40 paid=97 +base.awaken +base.attune
                """).save().orElseThrow();

        String written = GameSaveText.write(gathered);

        assertThat(GameSaveText.write(reversed)).isEqualTo(written);
        assertThat(GameSaveText.write(GameSaveText.read(written).save().orElseThrow())).isEqualTo(written);
    }

    @ParameterizedTest
    @ValueSource(strings = {
        "format " + GameSaveText.FORMAT,
        "level Twisted Hourglass",
        "wave 4",
        "economy 50 0 5",
        "seed 7\nseed 8",
        "leaked 1\nleaked 2",
        "damage 1 2\ndamage 3 4",
        "bonus 2 45\nbonus 2 60",
        "truedamage 1 2\ntruedamage 3 4",
        "sold SNIPER 1 2 3\nsold sniper 4 5 6",
        "magazine 2 2 NORMAL\nmagazine 2 2 HEAVY",
        "breach 0 1 breaker 1 1 0\nbreach 0 1 other 2 2 0",
        "spells 0 SNIPER\nspells 0 BURST"
    })
    void aFactStatedTwiceIsAProblemNotASave(String lines) {
        GameSaveText.Read read = GameSaveText.read(GAME + lines + "\n");

        assertThat(read.save()).isEmpty();
        assertThat(read.problem()).isNotBlank();
    }

    @ParameterizedTest
    @ValueSource(strings = {
        "format " + GameSaveText.FORMAT + " 1\nlevel Curly Path\nwave 17\neconomy 120 3400 5\n",
        FORMAT_LINE + "level Curly Path\nwave 17 3\neconomy 120 3400 5\n",
        FORMAT_LINE + "level Curly Path\nwave 17\neconomy 120 3400 5 9\n",
        GAME + "seed 7 8\n",
        GAME + "bonus 2 45 60\n",
        GAME + "damage 1 2 3\n"
    })
    void aLineWithWordsPastItsFieldsIsAProblemNotASave(String text) {
        GameSaveText.Read read = GameSaveText.read(text);

        assertThat(read.save()).isEmpty();
        assertThat(read.problem()).isNotBlank();
    }

    @ParameterizedTest
    @ValueSource(strings = {
        "tower SNIPER 6 11 400 123456 40 paid=120 paid=80",
        "tower SNIPER 6 11 400 123456 40 xp+=0.25 xp+=0.5",
        "tower SNIPER 6 11 400 123456 40 xp+=NaN",
        "tower SNIPER 6 11 400 123456 40 xp+=Infinity",
        "tower SNIPER 6 11 0 0 0 unused=tower unused=tower",
        "tower SNIPER 6 11 400 123456 40 charge=1 charge=2",
        "tower SNIPER 6 11 400 123456 40 charge=-1",
        "tower SNIPER 6 11 400 123456 40 charge=NaN",
        "tower SNIPER 6 11 400 123456 40 charge=1,",
        "tower SNIPER 6 11 400 123456 40 best=1 best=2",
        "tower SNIPER 6 11 400 123456 40 blast=90",
        "sold SNIPER 1 2 3 blast=90x1 blast=90x2",
        "sold SNIPER 1 2 3 paid=4",
        "sold CATAPULT 1 2 3",
        "boss first 1320 FLED 412",
        "magazine 2 2 fired=TAR fired=HEAVY NORMAL",
        "breach 0 1 breaker NaN 1 0",
        "breach 0 -1 breaker 1 1 0"
    })
    void aLineStatingOneOfItsFactsTwiceOrNoNumberIsAProblemNotASave(String line) {
        GameSaveText.Read read = GameSaveText.read(GAME + line + "\n");

        assertThat(read.save()).isEmpty();
        assertThat(read.problem()).contains(line);
    }
}
