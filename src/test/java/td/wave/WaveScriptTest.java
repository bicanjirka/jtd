package td.wave;

import org.junit.jupiter.api.Test;
import td.enemy.AffixPower;
import td.enemy.AuraAffix;
import td.enemy.BodyArchetype;
import td.enemy.BossPower;
import td.enemy.BossScore;
import td.enemy.EnemyCatalog;
import td.enemy.EnemyDefinition;
import td.enemy.Rank;
import td.enemy.RankGrowth;
import td.enemy.RankedEnemy;
import td.enemy.SpawnParameters;
import td.enemy.StatAffix;
import td.enemy.TrickAffix;
import td.fixtures.EnemyFixtures;
import td.util.GameStartupException;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class WaveScriptTest {

    private final EnemyCatalog catalog = catalogWithAWarlord();

    /** The built-in enemies and a unique one of the test's own. */
    private static EnemyCatalog catalogWithAWarlord() {
        EnemyCatalog catalog = EnemyCatalog.builtIn();
        catalog.register(RankedEnemy.unique(EnemyFixtures.simpleDefinition("warlord"), 10));
        return catalog;
    }
    private final EnemyDefinition simple = this.catalog.get("walker");
    private final EnemyDefinition armored = this.catalog.get("knight");
    private final EnemyDefinition ghost = this.catalog.get("ghost");

    @Test
    void aLeadingSpacingTokenSetsTheWavesSpacingAndSpawnsNothing() {
        WaveContent content = WaveScript.parse("w30 2 walker", Rank.GRUNT, this.catalog);

        assertThat(content.delayTicksPerSlot()).isEqualTo(30f);
        assertThat(content.enemyCount()).isEqualTo(2);
    }

    @Test
    void aFaultEndsWithTheGrammarsRulesSoTheOrderItBrokeIsInSight() {
        assertThatThrownBy(() -> WaveScript.parse("line 3 soldier walker", Rank.GRUNT, this.catalog))
                .isInstanceOf(GameStartupException.class)
                .hasMessageEndingWith(WaveScriptGrammar.RULES);
    }

    @Test
    void aWaveWithNoSpacingTokenUsesTheDefaultSpacing() {
        WaveContent content = WaveScript.parse("2 walker", Rank.GRUNT, this.catalog);

        assertThat(content.delayTicksPerSlot()).isEqualTo(SpawnParameters.DEFAULT_DELAY_TICKS_PER_SLOT);
    }

    @Test
    void aSpacingTokenAnywhereButFirstFailsAtThatToken() {
        assertThatThrownBy(() -> WaveScript.parse("3 walker w30 walker", Rank.GRUNT, this.catalog))
                .isInstanceOf(GameStartupException.class)
                .hasMessageContaining("»w30«")
                .hasMessageContaining("first word");
        assertThatThrownBy(() -> WaveScript.parse("soldier (w30 walker)", Rank.GRUNT, this.catalog))
                .isInstanceOf(GameStartupException.class)
                .hasMessageContaining("»w30«");
    }

    @Test
    void aCountBeforeBracketsRepeatsTheWholeGroupInOrder() {
        WaveContent grouped = WaveScript.parse("3 (2 walker e knight)", Rank.GRUNT, this.catalog);
        WaveContent written = WaveScript.parse("2 walker e knight 2 walker e knight 2 walker e knight", Rank.GRUNT,
                this.catalog);

        assertThat(grouped.spawnSequence()).isEqualTo(written.spawnSequence());
    }

    @Test
    void groupsNestAndTheirCountsMultiply() {
        WaveContent nested = WaveScript.parse("2 (knight 2 (walker e)) ghost", Rank.GRUNT, this.catalog);
        WaveContent written = WaveScript.parse("knight walker e walker e knight walker e walker e ghost", Rank.GRUNT,
                this.catalog);

        assertThat(nested.spawnSequence()).isEqualTo(written.spawnSequence());
    }

    @Test
    void bracketsNeedNoSpaceBesideThem() {
        WaveContent tight = WaveScript.parse("2(walker(knight))ghost", Rank.GRUNT, this.catalog);
        WaveContent spaced = WaveScript.parse("2 ( walker ( knight ) ) ghost", Rank.GRUNT, this.catalog);

        assertThat(tight.spawnSequence()).isEqualTo(spaced.spawnSequence());
    }

    @Test
    void theInnermostRankWinsAndEndsWithItsBrackets() {
        WaveContent content = WaveScript.parse("soldier (walker veteran (knight elite ghost) runner) mender",
                Rank.GRUNT, this.catalog);

        assertThat(content.spawnSequence()).extracting(slot -> ((EnemySlot) slot).rank())
                .containsExactly(Rank.SOLDIER, Rank.VETERAN, Rank.ELITE, Rank.SOLDIER, Rank.GRUNT);
    }

    @Test
    void aGroupsAffixesAddToThoseInsideAndEndWithItsBrackets() {
        WaveContent content = WaveScript.parse("taunting (shielded walker (knight)) ghost", Rank.GRUNT, this.catalog);

        assertThat(content.spawnSequence()).extracting(slot -> ((EnemySlot) slot).definition().affixes())
                .containsExactly(List.of(TrickAffix.TAUNTING.plain(), TrickAffix.SHIELDED.plain()),
                        List.of(TrickAffix.TAUNTING.plain()), List.of());
    }

    @Test
    void anAffixAlreadyOnTheBracketsFailsInside() {
        assertThatThrownBy(() -> WaveScript.parse("armored25 (armored25 walker)", Rank.GRUNT, this.catalog))
                .isInstanceOf(GameStartupException.class)
                .hasMessageContaining("token 3")
                .hasMessageContaining("already");
    }

    @Test
    void aFourthAffixAcrossBracketsFailsAtItsToken() {
        assertThatThrownBy(() -> WaveScript.parse("huge (armored25 (taunting (shielded walker)))", Rank.GRUNT,
                this.catalog))
                .isInstanceOf(GameStartupException.class)
                .hasMessageContaining("»shielded«")
                .hasMessageContaining("at most");
    }

    @Test
    void anAffixThatTakesNoPlaceStillFitsBesideAFullSlot() {
        WaveContent content = WaveScript.parse("huge (armored25 (taunting (rich walker)))", Rank.GRUNT, this.catalog);

        assertThat(((EnemySlot) content.spawnSequence().getFirst()).definition().affixes()).hasSize(4);
    }

    @Test
    void aSecondAffixOfAFamilyASlotTakesOneOfFails() {
        assertThatThrownBy(() -> WaveScript.parse("commanding warding walker", Rank.GRUNT, this.catalog))
                .isInstanceOf(GameStartupException.class)
                .hasMessageContaining("»warding«")
                .hasMessageContaining("one aura");
    }

    @Test
    void aSpacerStandsInsideRankedAndAffixedBrackets() {
        WaveContent content = WaveScript.parse("elite armored25 (walker e)", Rank.GRUNT, this.catalog);

        assertThat(content.spawnSequence()).hasSize(2).last().isEqualTo(new EmptySlot());
    }

    @Test
    void aUniqueEnemyInRankedBracketsStillComesAsBoss() {
        WaveContent content = WaveScript.parse("elite (warlord)", Rank.GRUNT, this.catalog);

        assertThat(content.rankFor(this.catalog.get("warlord"))).isEqualTo(Rank.BOSS);
    }

    @Test
    void aUniqueEnemyInAffixedBracketsFails() {
        assertThatThrownBy(() -> WaveScript.parse("armored25 (walker warlord)", Rank.GRUNT, this.catalog))
                .isInstanceOf(GameStartupException.class)
                .hasMessageContaining("»warlord«")
                .hasMessageContaining("no affix");
    }

    @Test
    void aShapeBeforeBracketsFails() {
        assertThatThrownBy(() -> WaveScript.parse("flank (walker)", Rank.GRUNT, this.catalog))
                .isInstanceOf(GameStartupException.class)
                .hasMessageContaining("»(«")
                .hasMessageContaining("cannot go on brackets");
    }

    @Test
    void aBracketNeverClosedFailsAtTheEnd() {
        assertThatThrownBy(() -> WaveScript.parse("2 (walker (knight)", Rank.GRUNT, this.catalog))
                .isInstanceOf(GameStartupException.class)
                .hasMessageContaining("ends early")
                .hasMessageContaining("never closed");
    }

    @Test
    void aBracketThatClosesNoneFailsAtItself() {
        assertThatThrownBy(() -> WaveScript.parse("walker) knight", Rank.GRUNT, this.catalog))
                .isInstanceOf(GameStartupException.class)
                .hasMessageContaining("»)«")
                .hasMessageContaining("closes no");
    }

    @Test
    void emptyBracketsFail() {
        assertThatThrownBy(() -> WaveScript.parse("walker 3 ()", Rank.GRUNT, this.catalog))
                .isInstanceOf(GameStartupException.class)
                .hasMessageContaining("at least one slot");
    }

    @Test
    void wordsLeftBeforeAClosingBracketFail() {
        assertThatThrownBy(() -> WaveScript.parse("(walker elite) knight", Rank.GRUNT, this.catalog))
                .isInstanceOf(GameStartupException.class)
                .hasMessageContaining("»)«")
                .hasMessageContaining("rank token");
    }

    @Test
    void nestedCountsThatMultiplyPastTheMostSlotsAreRejected() {
        assertThatThrownBy(() -> WaveScript.parse("100 (100 (100 walker))", Rank.GRUNT, this.catalog))
                .isInstanceOf(GameStartupException.class)
                .hasMessageContaining("at most " + WaveScript.MAX_SLOTS + " slots");
    }

    @Test
    void aWaveMayHoldExactlyTheMostSlots() {
        WaveContent content = WaveScript.parse("10 (100 walker)", Rank.GRUNT, this.catalog);

        assertThat(content.spawnSequence()).hasSize(WaveScript.MAX_SLOTS);
    }

    @Test
    void aScriptUnderARankGivesEverySlotThatRank() {
        WaveContent content = WaveScript.parse(WaveScript.underRank(Rank.VETERAN, "2 walker knight"), this.catalog);

        assertThat(content.spawnSequence()).extracting(slot -> ((EnemySlot) slot).rank())
                .containsOnly(Rank.VETERAN);
    }

    @Test
    void aRepeatCountAboveTheMaximumIsRejectedBeforeAnySlotIsBuilt() {
        assertThatThrownBy(() -> WaveScript.parse("999999999 walker", Rank.GRUNT, this.catalog))
                .isInstanceOf(GameStartupException.class)
                .hasMessageContaining(String.valueOf(WaveScript.MAX_REPEAT));
    }

    @Test
    void aCountOfTooManyDigitsIsRefusedWithTheNumberAsWritten() {
        assertThatThrownBy(() -> WaveScript.parse("99999999999 walker", Rank.GRUNT, this.catalog))
                .isInstanceOf(GameStartupException.class).hasMessageContaining("Repeat count 99999999999 ");
        assertThatThrownBy(() -> WaveScript.parse("swarm 99999999999 walker", Rank.GRUNT, this.catalog))
                .isInstanceOf(GameStartupException.class).hasMessageContaining("members, not 99999999999");
    }

    @Test
    void aSpacingOfZeroIsRejected() {
        assertThatThrownBy(() -> WaveScript.parse("w0 walker", Rank.GRUNT, this.catalog))
                .isInstanceOf(GameStartupException.class)
                .hasMessageContaining("greater than zero");
    }

    @Test
    void plainTokensCountAsOneEnemyEach() {
        WaveContent content = WaveScript.parse("walker e walker", Rank.GRUNT, this.catalog);

        // "e" is the reserved spacer token and is excluded from enemyCount()
        assertThat(content.enemyCount()).isEqualTo(2);
        assertThat(content.spawnSequence()).hasSize(3);
    }

    @Test
    void numericPrefixMultipliesTheFollowingToken() {
        WaveContent content = WaveScript.parse("2 walker", Rank.GRUNT, this.catalog);

        assertThat(content.enemyCount()).isEqualTo(2);
        assertThat(content.enemyCount(this.simple)).isEqualTo(2);
    }

    @Test
    void aNumericPrefixBeforeTheSpacerRepeatsItTheSameWayAsAnyOtherToken() {
        WaveContent fourSeparateSpacers = WaveScript.parse("walker e e e e walker", Rank.GRUNT, this.catalog);
        WaveContent oneCountedSpacer = WaveScript.parse("walker 4 e walker", Rank.GRUNT, this.catalog);

        assertThat(oneCountedSpacer.spawnSequence()).isEqualTo(fourSeparateSpacers.spawnSequence());
        assertThat(oneCountedSpacer.spawnSequence()).hasSize(6);
        assertThat(oneCountedSpacer.enemyCount()).isEqualTo(2);
    }

    @Test
    void aCountAppliesOnlyToTheTokenImmediatelyFollowingItAndThenResets() {
        WaveContent content = WaveScript.parse("2 walker knight", Rank.GRUNT, this.catalog);

        assertThat(content.enemyCount(this.simple)).isEqualTo(2);
        assertThat(content.enemyCount(this.armored)).isEqualTo(1);
    }

    @Test
    void enemySetAndPerEnemyCountReflectTheParsedTokens() {
        WaveContent content = WaveScript.parse("walker e walker", Rank.GRUNT, this.catalog);

        // the spacer never appears in enemySet()
        assertThat(content.enemySet()).containsExactly(this.simple);
        assertThat(content.enemyCount(this.simple)).isEqualTo(2);
        assertThat(content.enemyCount(this.ghost)).isZero();
    }

    @Test
    void anUnrecognizedTokenFailsTheParseRatherThanSilentlyChangingTheWave() {
        assertThatThrownBy(() -> WaveScript.parse("walker ? walker", Rank.GRUNT, this.catalog))
                .isInstanceOf(GameStartupException.class)
                .hasMessageContaining("'?'")
                .hasMessageContaining("enemy catalog");
    }

    @Test
    void repeatedSpacesBetweenTokensAreNotThemselvesTokens() {
        WaveContent content = WaveScript.parse("walker   walker", Rank.GRUNT, this.catalog);

        assertThat(content.enemyCount()).isEqualTo(2);
    }

    @Test
    void emptyStringParsesToNoSpawns() {
        WaveContent content = WaveScript.parse("", Rank.GRUNT, this.catalog);

        assertThat(content.spawnSequence()).isEmpty();
    }

    @Test
    void aPerLevelCustomIdResolvesTheSameWayABuiltInDoes() {
        EnemyDefinition tankySquare = EnemyDefinition.of("tankySquare", "Tanky Square", 100, 5, 1.28f,
                BodyArchetype.SQUARE);
        EnemyCatalog perLevelCatalog = EnemyCatalog.builtIn();
        perLevelCatalog.register(tankySquare);

        WaveContent content = WaveScript.parse("walker tankySquare", Rank.GRUNT, perLevelCatalog);

        assertThat(content.enemySet()).containsExactlyInAnyOrder(this.simple, tankySquare);
        assertThat(content.enemyCount(tankySquare)).isEqualTo(1);
    }

    @Test
    void anAffixRightBeforeTheIdGoesOnTheSlotsDefinition() {
        WaveContent content = WaveScript.parse("elite flank armored25 walker", Rank.GRUNT, this.catalog);

        EnemySlot slot = (EnemySlot) content.spawnSequence().getFirst();
        assertThat(slot.definition().affixes()).containsExactly(StatAffix.ARMORED.at(new AffixPower(25)));
        assertThat(slot.rank()).isEqualTo(Rank.ELITE);
    }

    @Test
    void theNumberOnAStatAffixIsItsPowerAndTheBareWordIsAHundred() {
        WaveContent content = WaveScript.parse("armored140 walker armored walker", Rank.GRUNT, this.catalog);

        assertThat(content.spawnSequence()).extracting(slot -> ((EnemySlot) slot).definition().affixes()).containsExactly(
                List.of(StatAffix.ARMORED.at(new AffixPower(140))), List.of(StatAffix.ARMORED.at(new AffixPower(100))));
    }

    @Test
    void aNumberOnAnAffixOfOneStrengthFails() {
        assertThatThrownBy(() -> WaveScript.parse("fireproof50 walker", Rank.GRUNT, this.catalog))
                .isInstanceOf(GameStartupException.class)
                .hasMessageContaining("»fireproof50«")
                .hasMessageContaining("takes no number");
    }

    @Test
    void anAffixPowerOutOfRangeFails() {
        for (String word : new String[] {"armored0", "armored9", "armored301", "resilient101"}) {
            assertThatThrownBy(() -> WaveScript.parse(word + " walker", Rank.GRUNT, this.catalog))
                    .isInstanceOf(GameStartupException.class)
                    .hasMessageContaining("»" + word + "«")
                    .hasMessageContaining("Affix power");
        }
    }

    @Test
    void anAffixPowerOfTooManyDigitsIsRefusedWithTheNumberAsWritten() {
        assertThatThrownBy(() -> WaveScript.parse("armored99999999999 walker", Rank.GRUNT, this.catalog))
                .isInstanceOf(GameStartupException.class).hasMessageContaining("Affix power 99999999999 ");
    }

    @Test
    void anAffixOnABossIsRefused() {
        assertThatThrownBy(() -> WaveScript.parse("armored25 warlord", Rank.GRUNT, this.catalog))
                .isInstanceOf(GameStartupException.class)
                .hasMessageContaining("»warlord«")
                .hasMessageContaining("no affix");
    }

    @Test
    void aRankOrShapeAfterAnAffixFails() {
        assertThatThrownBy(() -> WaveScript.parse("armored25 elite walker", Rank.GRUNT, this.catalog))
                .isInstanceOf(GameStartupException.class)
                .hasMessageContaining("»elite«");
        assertThatThrownBy(() -> WaveScript.parse("armored25 swarm 3 walker", Rank.GRUNT, this.catalog))
                .isInstanceOf(GameStartupException.class)
                .hasMessageContaining("»swarm«");
    }

    @Test
    void aSpacerAfterAnAffixFails() {
        assertThatThrownBy(() -> WaveScript.parse("armored25 e walker", Rank.GRUNT, this.catalog))
                .isInstanceOf(GameStartupException.class)
                .hasMessageContaining("»e«");
    }

    @Test
    void twoAffixesThatUndoEachOtherFail() {
        assertThatThrownBy(() -> WaveScript.parse("regenerating50 rotting walker", Rank.GRUNT, this.catalog))
                .isInstanceOf(GameStartupException.class)
                .hasMessageContaining("»rotting«");
    }

    @Test
    void anAffixThatHasNothingToDoOnTheEnemyFailsAtItsId() {
        EnemyCatalog catalog = new EnemyCatalog();
        catalog.register(EnemyFixtures.simpleDefinition("grub"));

        assertThatThrownBy(() -> WaveScript.parse("exalted grub", Rank.GRUNT, catalog))
                .isInstanceOf(GameStartupException.class)
                .hasMessageContaining("»grub«");
    }

    @Test
    void anAffixThatWorksOnAlliesFailsOnASwarmButGoesOnAnyOtherShape() {
        assertThatThrownBy(() -> WaveScript.parse("swarm 4 commanding walker", Rank.GRUNT, this.catalog))
                .isInstanceOf(GameStartupException.class)
                .hasMessageContaining("»walker«")
                .hasMessageContaining("swarm");

        WaveContent content = WaveScript.parse("line 4 commanding walker", Rank.GRUNT, this.catalog);

        assertThat(content.enemySet()).allSatisfy(definition ->
                assertThat(definition.affixes()).containsExactly(AuraAffix.COMMANDING.plain()));
    }

    @Test
    void aSwarmRefusesAnAffixLeftOnTheGroundAtDeathButTakesOneThatCountsItsAllies() {
        assertThatThrownBy(() -> WaveScript.parse("swarm 4 blinding walker", Rank.GRUNT, this.catalog))
                .isInstanceOf(GameStartupException.class)
                .hasMessageContaining("swarm");

        WaveContent content = WaveScript.parse("swarm 4 united walker", Rank.GRUNT, this.catalog);

        assertThat(content.enemySet()).allSatisfy(definition ->
                assertThat(definition.affixes()).containsExactly(TrickAffix.UNITED.plain()));
    }

    @Test
    void anAffixWordCannotBeAnEnemyId() {
        EnemyCatalog catalog = new EnemyCatalog();

        assertThatThrownBy(() -> catalog.register(EnemyFixtures.simpleDefinition(StatAffix.ARMORED.word())))
                .isInstanceOf(GameStartupException.class);
    }

    @Test
    void aSpawnTypeKeywordWithNoCountShapesExactlyOneSlot() {
        WaveContent content = WaveScript.parse("flank warlord", Rank.GRUNT, this.catalog);

        assertThat(content.spawnSequence()).hasSize(1);
        EnemySlot slot = (EnemySlot) content.spawnSequence().getFirst();
        assertThat(slot.shape()).isEqualTo(SpawnShape.flank());
    }

    @Test
    void aCountBeforeASpawnTypeKeywordRepeatsTheWholeShapedSlot() {
        WaveContent content = WaveScript.parse("3 flank warlord", Rank.GRUNT, this.catalog);

        assertThat(content.spawnSequence()).hasSize(3);
    }

    @Test
    void aCountAfterASpawnTypeKeywordSetsThatSlotsMemberCount() {
        WaveContent content = WaveScript.parse("swarm 4 walker", Rank.GRUNT, this.catalog);

        assertThat(content.spawnSequence()).hasSize(1);
        EnemySlot slot = (EnemySlot) content.spawnSequence().getFirst();
        assertThat(slot.shape()).isEqualTo(SpawnShape.swarm(4));
        assertThat(content.enemyCount()).isEqualTo(4);
    }

    @Test
    void aLeadingCountAndAMemberCountComposeIndependently() {
        WaveContent content = WaveScript.parse("3 swarm 4 walker", Rank.GRUNT, this.catalog);

        assertThat(content.spawnSequence()).hasSize(3);
        assertThat(content.enemyCount()).isEqualTo(12);
    }

    @Test
    void swarmLineColumnAndDripRequireAMemberCount() {
        assertThatThrownBy(() -> WaveScript.parse("swarm walker", Rank.GRUNT, this.catalog))
                .isInstanceOf(GameStartupException.class);
        assertThatThrownBy(() -> WaveScript.parse("line walker", Rank.GRUNT, this.catalog))
                .isInstanceOf(GameStartupException.class);
        assertThatThrownBy(() -> WaveScript.parse("column walker", Rank.GRUNT, this.catalog))
                .isInstanceOf(GameStartupException.class);
        assertThatThrownBy(() -> WaveScript.parse("drip walker", Rank.GRUNT, this.catalog))
                .isInstanceOf(GameStartupException.class);
    }

    @Test
    void flankRejectsAMemberCount() {
        // A count before the spawn-type keyword ("3 flank walker") legally repeats the whole shaped
        // slot - it's a count immediately after the keyword, before the enemy id, that a shape of
        // fixed size rejects.
        assertThatThrownBy(() -> WaveScript.parse("flank 3 walker", Rank.GRUNT, this.catalog))
                .isInstanceOf(GameStartupException.class);
    }

    @Test
    void flankAlwaysProducesExactlyTwoMembersWithNoCount() {
        WaveContent content = WaveScript.parse("flank walker", Rank.GRUNT, this.catalog);

        assertThat(content.enemyCount()).isEqualTo(2);
    }

    @Test
    void twoSpawnTypeKeywordsInARowFailTheParse() {
        assertThatThrownBy(() -> WaveScript.parse("swarm flank warlord", Rank.GRUNT, this.catalog))
                .isInstanceOf(GameStartupException.class);
    }

    @Test
    void aWaveEndingWithADanglingSpawnTypeKeywordFailsTheParse() {
        assertThatThrownBy(() -> WaveScript.parse("walker swarm 3", Rank.GRUNT, this.catalog))
                .isInstanceOf(GameStartupException.class);
    }

    @Test
    void theSpacerCannotFollowASpawnTypeKeyword() {
        assertThatThrownBy(() -> WaveScript.parse("swarm e", Rank.GRUNT, this.catalog))
                .isInstanceOf(GameStartupException.class);
    }

    @Test
    void aSlotWithNoRankTokenUsesTheWavesDefaultRank() {
        WaveContent content = WaveScript.parse("walker", Rank.VETERAN, this.catalog);

        assertThat(content.rankFor(this.catalog.get("walker", Rank.VETERAN))).isEqualTo(Rank.VETERAN);
    }

    @Test
    void aRankTokenBeforeAnEnemyIdOverridesTheWavesDefaultForThatSlotOnly() {
        WaveContent content = WaveScript.parse("elite walker knight", Rank.GRUNT, this.catalog);

        EnemyDefinition eliteSimple = this.catalog.get("walker", Rank.ELITE);
        EnemyDefinition gruntArmored = this.catalog.get("knight", Rank.GRUNT);
        assertThat(content.enemySet()).containsExactlyInAnyOrder(eliteSimple, gruntArmored);
        assertThat(content.rankFor(eliteSimple)).isEqualTo(Rank.ELITE);
        assertThat(content.rankFor(gruntArmored)).isEqualTo(Rank.GRUNT);
    }

    @Test
    void aRankTokenAskingForARankTheEnemyDoesNotDefineFallsBackSilentlyToItsHighestRank() {
        EnemyDefinition oneRank = EnemyDefinition.of("oneRank", "One Rank", 100, 5, 1.28f, BodyArchetype.SQUARE);
        this.catalog.register(oneRank);

        WaveContent content = WaveScript.parse("boss oneRank", Rank.GRUNT, this.catalog);

        assertThat(content.rankFor(oneRank)).isEqualTo(Rank.GRUNT);
    }

    @Test
    void theChampionKeywordSpawnsAtChampion() {
        RankedEnemy grown = RankedEnemy.startingAt(EnemyFixtures.simpleDefinition("grown"), RankGrowth.of(4f)).build();
        this.catalog.register(grown);

        WaveContent content = WaveScript.parse("champion grown", Rank.GRUNT, this.catalog);

        assertThat(content.rankFor(grown.definitionFor(Rank.CHAMPION))).isEqualTo(Rank.CHAMPION);
    }

    @Test
    void aBossSlotForAnEnemyWithoutABossIsItsChampion() {
        RankedEnemy grown = RankedEnemy.startingAt(EnemyFixtures.simpleDefinition("grown"), RankGrowth.of(4f)).build();
        this.catalog.register(grown);

        WaveContent content = WaveScript.parse("boss grown", Rank.GRUNT, this.catalog);

        assertThat(content.rankFor(grown.definitionFor(Rank.CHAMPION))).isEqualTo(Rank.CHAMPION);
        assertThat(content.highestRank()).isEqualTo(Rank.CHAMPION);
    }

    @Test
    void aUniqueEnemyComesAtBossRankWhateverRankItsWaveDefaultsTo() {
        WaveContent content = WaveScript.parse("warlord walker", Rank.GRUNT, this.catalog);

        assertThat(content.rankFor(this.catalog.get("warlord"))).isEqualTo(Rank.BOSS);
        assertThat(content.highestRank()).isEqualTo(Rank.BOSS);
    }

    @Test
    void aRankTokenOtherThanBossBeforeAUniqueEnemyFailsTheParse() {
        assertThatThrownBy(() -> WaveScript.parse("elite warlord", Rank.BOSS, this.catalog))
                .isInstanceOf(GameStartupException.class)
                .hasMessageContaining("unique");
        assertThat(WaveScript.parse("boss warlord", Rank.GRUNT, this.catalog).highestRank()).isEqualTo(Rank.BOSS);
    }

    @Test
    void aRankTokenBeforeASpawnTypeKeywordShapesAndRanksTheSameSlot() {
        WaveContent content = WaveScript.parse("elite swarm 4 walker", Rank.GRUNT, this.catalog);

        assertThat(content.spawnSequence()).hasSize(1);
        EnemySlot slot = (EnemySlot) content.spawnSequence().getFirst();
        assertThat(slot.rank()).isEqualTo(Rank.ELITE);
        assertThat(slot.shape()).isEqualTo(SpawnShape.swarm(4));
        assertThat(slot.definition()).isEqualTo(this.catalog.get("walker", Rank.ELITE));
    }

    @Test
    void aCountBeforeARankTokenRepeatsTheWholeRankedAndShapedSlot() {
        WaveContent content = WaveScript.parse("3 elite swarm 4 walker", Rank.GRUNT, this.catalog);

        assertThat(content.spawnSequence()).hasSize(3);
        assertThat(content.enemyCount()).isEqualTo(12);
        for (WaveSlot slot : content.spawnSequence()) {
            assertThat(((EnemySlot) slot).rank()).isEqualTo(Rank.ELITE);
        }
    }

    @Test
    void aRepeatCountAfterARankFailsAtTheCount() {
        assertThatThrownBy(() -> WaveScript.parse("elite 3 walker", Rank.GRUNT, this.catalog))
                .isInstanceOf(GameStartupException.class)
                .hasMessageContaining("»3«")
                .hasMessageContaining("goes first in its slot");
    }

    @Test
    void twoCountsInARowFailAtTheSecond() {
        assertThatThrownBy(() -> WaveScript.parse("2 3 walker", Rank.GRUNT, this.catalog))
                .isInstanceOf(GameStartupException.class)
                .hasMessageContaining("»3«");
    }

    @Test
    void aCountLeftAtTheEndOfTheScriptFails() {
        assertThatThrownBy(() -> WaveScript.parse("walker 3", Rank.GRUNT, this.catalog))
                .isInstanceOf(GameStartupException.class)
                .hasMessageContaining("ends early")
                .hasMessageContaining("count 3");
    }

    @Test
    void aCountBeforeARankTokenWithNoShapeRepeatsTheWholeRankedSlot() {
        WaveContent content = WaveScript.parse("3 elite walker", Rank.GRUNT, this.catalog);

        assertThat(content.spawnSequence()).hasSize(3);
        assertThat(content.enemyCount()).isEqualTo(3);
    }

    @Test
    void twoRankTokensInARowFailTheParse() {
        assertThatThrownBy(() -> WaveScript.parse("elite boss walker", Rank.GRUNT, this.catalog))
                .isInstanceOf(GameStartupException.class);
    }

    @Test
    void aRankTokenAfterASpawnTypeKeywordFailsTheParse() {
        assertThatThrownBy(() -> WaveScript.parse("swarm elite 4 walker", Rank.GRUNT, this.catalog))
                .isInstanceOf(GameStartupException.class);
    }

    @Test
    void theSpacerCannotFollowARankToken() {
        assertThatThrownBy(() -> WaveScript.parse("elite e", Rank.GRUNT, this.catalog))
                .isInstanceOf(GameStartupException.class);
    }

    @Test
    void aWaveEndingWithADanglingRankTokenFailsTheParse() {
        assertThatThrownBy(() -> WaveScript.parse("walker elite", Rank.GRUNT, this.catalog))
                .isInstanceOf(GameStartupException.class);
    }

    @Test
    void aParseFailureMarksTheOffendingTokenInTheScript() {
        assertThatThrownBy(() -> WaveScript.parse("2 walker e nonsense walker", Rank.GRUNT, this.catalog))
                .isInstanceOf(GameStartupException.class)
                .hasMessageContaining("token 4 'nonsense'")
                .hasMessageContaining("\"2 walker e »nonsense« walker\"");
    }

    @Test
    void aWaveEndingEarlyPointsPastTheLastToken() {
        assertThatThrownBy(() -> WaveScript.parse("walker elite", Rank.GRUNT, this.catalog))
                .hasMessageContaining("\"walker elite »«\"");
    }

    @Test
    void aBossPowerScalesTheBossesHealthInProportionAndItsBountyAndScoreByTheSquareRoot() {
        RankedEnemy chief = chief();

        EnemySlot slot = (EnemySlot) WaveScript.parse("boss400 chief", Rank.GRUNT, this.catalog).spawnSequence().getFirst();

        assertThat(slot.definition().baseHealth()).isEqualTo(4000);
        assertThat(slot.definition().price()).isEqualTo(40);
        assertThat(slot.definition().fight().score()).contains(new BossScore(100));
        assertThat(chief.definitionFor(Rank.BOSS).baseHealth()).isEqualTo(1000);
    }

    @Test
    void aBracketsBossPowerReachesTheBossesInItAndTheInnermostRankWordWins() {
        RankedEnemy chief = chief();

        List<Integer> healths = WaveScript.parse("boss400 (chief boss chief elite chief)", Rank.GRUNT, this.catalog)
                .spawnSequence().stream().map(slot -> ((EnemySlot) slot).definition().baseHealth()).toList();

        assertThat(healths).containsExactly(4000, 1000, chief.definitionFor(Rank.ELITE).baseHealth());
    }

    @Test
    void aBossPowerOnAnotherRankOrOutOfRangeFailsAtItsToken() {
        chief();

        assertThatThrownBy(() -> WaveScript.parse("chief elite140 chief", Rank.GRUNT, this.catalog))
                .isInstanceOf(GameStartupException.class).hasMessageContaining("»elite140«");
        assertThatThrownBy(() -> WaveScript.parse("boss" + (BossPower.LEAST - 1) + " chief", Rank.GRUNT, this.catalog))
                .isInstanceOf(GameStartupException.class).hasMessageContaining("token 1");
    }

    @Test
    void aBossPowerOfTooManyDigitsIsRefusedWithTheNumberAsWritten() {
        chief();

        assertThatThrownBy(() -> WaveScript.parse("boss99999999999 chief", Rank.GRUNT, this.catalog))
                .isInstanceOf(GameStartupException.class).hasMessageContaining("Boss power 99999999999 ");
    }

    @Test
    void aBossPowerOnAnEnemyWithNoBossFailsTheParse() {
        chief();
        this.catalog.register(RankedEnemy.startingAt(EnemyFixtures.simpleDefinition("grown"), RankGrowth.of(4f)).build());

        assertThatThrownBy(() -> WaveScript.parse("boss140 (chief grown)", Rank.GRUNT, this.catalog))
                .isInstanceOf(GameStartupException.class).hasMessageContaining("»grown«");
    }

    @Test
    void aUniqueEnemyTakesABossPower() {
        EnemySlot slot = (EnemySlot) WaveScript.parse("boss250 warlord", Rank.GRUNT, this.catalog).spawnSequence().getFirst();

        assertThat(slot.definition().baseHealth()).isEqualTo(this.catalog.get("warlord").baseHealth() * 5 / 2);
    }

    /** A ladder of the test's own whose Boss has health a thousand, bounty twenty and score fifty, registered. */
    private RankedEnemy chief() {
        RankedEnemy chief = RankedEnemy.startingAt(EnemyFixtures.simpleDefinition("chief"), RankGrowth.of(4f))
                .thenBoss(50, e -> e.withHealthAndPrice(1000, 20)).build();
        this.catalog.register(chief);
        return chief;
    }
}
