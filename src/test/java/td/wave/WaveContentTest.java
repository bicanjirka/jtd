package td.wave;

import org.junit.jupiter.api.Test;
import td.enemy.AffixContext;
import td.enemy.EnemyCatalog;
import td.enemy.EnemyDefinition;
import td.enemy.Rank;
import td.enemy.TrickAffix;
import td.fixtures.EnemyFixtures;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

class WaveContentTest {

    private final EnemyCatalog catalog = EnemyCatalog.builtIn();
    private final EnemyDefinition simple = this.catalog.get("walker");
    private final EnemyDefinition armored = this.catalog.get("knight");

    @Test
    void anAffixsBountyMultiplierScalesTheSlotsBountyRoundedOnceOverItsMembers() {
        EnemyDefinition poor = EnemyFixtures.simpleDefinition("grub")
                .withAffixes(List.of(TrickAffix.POOR.plain()), new AffixContext(Rank.GRUNT, 1f));
        int members = 5;
        WaveContent content = new WaveContent(List.of(new EnemySlot(poor, Rank.GRUNT, SpawnShape.line(members), false)));

        int bounty = content.bounty();

        assertThat(bounty).isEqualTo(Math.round(poor.price() * TrickAffix.POOR.bountyMultiplier() * members));
    }

    @Test
    void aWavesHighestRankIsTheHighestAnyOfItsSlotsSpawnsAt() {
        EnemyDefinition grub = EnemyFixtures.simpleDefinition("grub");
        WaveContent content = new WaveContent(List.of(
                new EnemySlot(grub, Rank.SOLDIER, SpawnShape.normal(), false),
                new EnemySlot(grub, Rank.ELITE, SpawnShape.normal(), false),
                new EmptySlot(),
                new EnemySlot(grub, Rank.GRUNT, SpawnShape.normal(), false)));

        assertThat(content.highestRank()).isEqualTo(Rank.ELITE);
    }

    @Test
    void aNormalSlotCountsAsOneMember() {
        WaveContent content = new WaveContent(List.of(new EnemySlot(this.simple, Rank.GRUNT, SpawnShape.normal(), false)));

        assertThat(content.enemyCount()).isEqualTo(1);
        assertThat(content.enemyCount(this.simple)).isEqualTo(1);
    }

    @Test
    void aShapedSlotCountsItsMemberCountNotOne() {
        WaveContent content = new WaveContent(List.of(new EnemySlot(this.simple, Rank.GRUNT, SpawnShape.swarm(4), false)));

        assertThat(content.enemyCount()).isEqualTo(4);
        assertThat(content.enemyCount(this.simple)).isEqualTo(4);
    }

    @Test
    void memberCountsSumAcrossMultipleShapedSlotsOfTheSameDefinition() {
        WaveContent content = new WaveContent(List.of(
                new EnemySlot(this.simple, Rank.GRUNT, SpawnShape.swarm(3), false),
                new EnemySlot(this.simple, Rank.GRUNT, SpawnShape.line(2), false),
                new EnemySlot(this.armored, Rank.GRUNT, SpawnShape.normal(), false)));

        assertThat(content.enemyCount()).isEqualTo(6);
        assertThat(content.enemyCount(this.simple)).isEqualTo(5);
        assertThat(content.enemyCount(this.armored)).isEqualTo(1);
    }

    @Test
    void anEmptySlotContributesNoMembers() {
        WaveContent content = new WaveContent(List.of(
                new EnemySlot(this.simple, Rank.GRUNT, SpawnShape.swarm(3), false),
                new EmptySlot()));

        assertThat(content.enemyCount()).isEqualTo(3);
    }

    @Test
    void enemySetListsEachDefinitionOnceRegardlessOfItsMemberCount() {
        WaveContent content = new WaveContent(List.of(
                new EnemySlot(this.simple, Rank.GRUNT, SpawnShape.swarm(4), false),
                new EnemySlot(this.simple, Rank.GRUNT, SpawnShape.normal(), false)));

        assertThat(content.enemySet()).containsExactly(this.simple);
    }

    @Test
    void rankForReturnsTheEffectiveRankOfTheSlotThatSpawnsADefinition() {
        WaveContent content = new WaveContent(List.of(new EnemySlot(this.simple, Rank.VETERAN, SpawnShape.normal(), false)));

        assertThat(content.rankFor(this.simple)).isEqualTo(Rank.VETERAN);
    }
}
