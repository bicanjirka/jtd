package td.tower.upgrade;

import org.junit.jupiter.api.Test;
import td.effect.EffectKind;
import td.fixtures.TowerFixtures;
import td.stat.StatModifiers;
import td.term.TermText;
import td.tower.TowerModifiers;
import td.tower.TowerStat;
import td.tower.TowerStatus;
import td.tower.TowerTerm;
import td.tower.proc.HitAdjustment;
import td.tower.proc.HitBonus;
import td.tower.proc.HitCondition;
import td.tower.proc.HitKind;
import td.tower.proc.Proc;
import td.tower.proc.ProcCondition;
import td.tower.proc.ProcPayload;
import td.tower.targeting.TargetPriority;

import java.util.List;
import java.util.Set;

import static org.assertj.core.api.Assertions.assertThat;

class UpgradeNodeTest {

    @Test
    void ofStartsWithNoBuffNoPrerequisiteAndNoExtraEffect() {
        UpgradeNode node = UpgradeNode.of("id", "Name", 10);

        assertThat(node.effects().modifiers()).isEqualTo(StatModifiers.none());
        assertThat(node.requires()).isEqualTo(UpgradeCondition.always());
        assertThat(node.effects().note()).isEmpty();
    }

    @Test
    void bonusesListEveryNonZeroBuffAxisWithASignedPercentage() {
        UpgradeNode node = UpgradeNode.of("id", "Veteran", 30)
                .withModifiers(TowerModifiers.damagePercent(0.3f).plus(TowerFixtures.percent(TowerStat.RANGE, 0.1f)).plus(TowerModifiers.bounty(0.25f)).plus(TowerModifiers.critChance(0.15f)));

        assertThat(words(node)).containsExactly("Range +10%", "Damage +30%", "Crit chance +15%", "Bounty bonus +25%");
    }

    @Test
    void theExtraEffectIsASentenceApartFromTheBuffAxes() {
        UpgradeNode node = UpgradeNode.of("id", "Siege", 35)
                .withModifiers(TowerModifiers.damagePercent(0.35f))
                .withNote("+30% splash radius");

        assertThat(words(node)).containsExactly("Damage +35%");
        assertThat(node.effects().sentences()).extracting(TermText::plain).containsExactly("+30% splash radius");
    }

    @Test
    void aNegativeAxisIsABonusWithAMinusSign() {
        UpgradeNode node = UpgradeNode.of("id", "Concussive", 35)
                .withModifiers(TowerModifiers.attackSpeed(-0.5f))
                .withNote("blast applies slow");

        assertThat(words(node)).containsExactly("Fire rate -50%");
        assertThat(node.effects().sentences()).extracting(TermText::plain).containsExactly("blast applies slow");
    }

    @Test
    void aRangeNodeReadsInCells() {
        UpgradeNode range = UpgradeNode.of(RangeNodes.RANGE_ID, "Range", 10).withModifiers(TowerModifiers.range(0.6f));

        assertThat(words(range)).containsExactly("Range +0.6 cells");
    }

    @Test
    void anEmissionRowSaysWhatNearbyTowersGet() {
        UpgradeNode node = UpgradeNode.of("id", "Keen Edge", 10)
                .withEmission(TowerModifiers.critChance(0.5f));

        assertThat(node.effects().statRows()).singleElement().satisfies(bonus -> {
            assertThat(bonus.given()).isTrue();
            assertThat(bonus.stat().changeText(bonus.change()).plain()).isEqualTo("Crit chance +50%");
        });
    }

    @Test
    void aStatTheNodeLeavesAtNothingShowsNoRow() {
        UpgradeNode node = UpgradeNode.of("id", "Knobs", 10)
                .withModifiers(TowerModifiers.damage(0f).plus(TowerModifiers.flow(5f)).plus(TowerModifiers.refill(0f)));

        assertThat(node.effects().statRows()).extracting(UpgradeBonus::stat).containsExactly(TowerStat.FLOW);
    }

    /** Each stat row as its short name and change: "Damage +30%". */
    private static List<String> words(UpgradeNode node) {
        return node.effects().statRows().stream()
                .map(bonus -> bonus.stat().shortName() + " " + bonus.stat().change(bonus.change())).toList();
    }

    private static List<String> sentences(UpgradeNode node) {
        return node.effects().sentences().stream().map(TermText::plain).toList();
    }

    @Test
    void aNodeThatSetsTheTargetSaysWhomItAimsAt() {
        UpgradeNode node = UpgradeNode.of("id", "Hunter", 10).withTargeting(TargetPriority.HUNTED_FIRST);

        assertThat(node.effects().statRows()).isEmpty();
        assertThat(sentences(node)).hasSize(1);
    }

    @Test
    void aNodesHitBonusesAndProcsAreItsSentences() {
        UpgradeNode node = UpgradeNode.of("id", "Hunter", 10)
                .withHitBonus(HitBonus.when(new HitCondition.TargetHasAnyOf(Set.of(EffectKind.EXPOSED)), HitAdjustment.damage(0.75f)))
                .withProc(Proc.onKill(new ProcPayload.GrantStatus(TowerStatus.timed(TowerTerm.HASTE,
                        TowerModifiers.attackSpeed(1f), 100))).when(new ProcCondition.HitKindIn(Set.of(HitKind.DIRECT))));

        assertThat(sentences(node)).containsExactlyInAnyOrder("Damage +75% against an enemy with " + EffectKind.EXPOSED.title(),
                "a shot that kills grants Haste");
    }
}
