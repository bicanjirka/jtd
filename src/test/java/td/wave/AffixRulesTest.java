package td.wave;

import org.junit.jupiter.api.Test;
import td.enemy.Affix;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;

class AffixRulesTest {

    @Test
    void twoAffixesGoTogetherUnlessTheyShareAStatOrHealthOrAFamilyOfOneOrUndoEachOtherAndARefusalNamesWhy() {
        List<String> wrong = new ArrayList<>();

        for (Affix first : Affix.all()) {
            for (Affix second : Affix.all()) {
                if (first == second) {
                    continue;
                }
                Optional<String> refusal = AffixRules.refusal(second, List.of(first));
                boolean sharesStat = second.changedStats().stream().anyMatch(first.changedStats()::contains);
                boolean bothHealth = second.changesHealth() && first.changesHealth();
                boolean oneOfFamily = second.family() == first.family() && first.family().onePerSlot();
                boolean undo = second.excludes(first) || first.excludes(second);
                boolean refused = sharesStat || bothHealth || oneOfFamily || undo;
                if (refusal.isPresent() != refused) {
                    wrong.add(first.word() + " + " + second.word() + ": " + refusal.orElse("allowed"));
                }
                if (refusal.isPresent() != AffixRules.refusal(first, List.of(second)).isPresent()) {
                    wrong.add(first.word() + " + " + second.word() + " depends on the order written");
                }
                refusal.filter(why -> !why.contains(first.word()) || !why.contains(second.word()))
                        .ifPresent(why -> wrong.add(first.word() + " + " + second.word() + ": " + why));
            }
        }

        assertThat(wrong).isEmpty();
    }
}
