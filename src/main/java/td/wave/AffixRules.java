package td.wave;

import td.enemy.Affix;
import td.stat.EnemyStat;

import java.util.List;
import java.util.Locale;
import java.util.Optional;
import java.util.stream.Stream;

/**
 * Which affixes one slot may carry together, decided from what each affix declares, so the next affix needs no list of
 * partners. The grammar asks it as it reads a slot, and so does what it offers next.
 */
final class AffixRules {

    private AffixRules() {
    }

    /** Why a slot that carries {@code carried} cannot take {@code added} too, if it cannot. */
    static Optional<String> refusal(Affix added, List<Affix> carried) {
        String word = added.word();
        if (carried.contains(added)) {
            return Optional.of("Affix '" + word + "' is on this slot already");
        }
        if (added.takesAPlace() && carried.stream().filter(Affix::takesAPlace).count() >= WaveScript.MAX_AFFIXES) {
            return Optional.of("A slot carries at most " + WaveScript.MAX_AFFIXES
                    + " affixes, its brackets' included and Rich or Poor not counted");
        }
        for (Affix other : carried) {
            Optional<String> clash = clash(added, other);
            if (clash.isPresent()) {
                return Optional.of("Affix '" + word + "' cannot go with '" + other.word() + "': " + clash.get());
            }
        }
        return Optional.empty();
    }

    /** What keeps {@code added} and {@code other} off one slot, if anything. */
    private static Optional<String> clash(Affix added, Affix other) {
        if (added.family() == other.family() && added.family().onePerSlot()) {
            return Optional.of("a slot takes one " + added.family().name().toLowerCase(Locale.ROOT) + " affix");
        }
        if (added.excludes(other) || other.excludes(added)) {
            return Optional.of("together they undo each other");
        }
        if (added.changesHealth() && other.changesHealth()) {
            return Optional.of("both change its health");
        }
        // In the stats' own order, so the reason named is the same on every run.
        return Stream.of(EnemyStat.values()).filter(added.changedStats()::contains)
                .filter(other.changedStats()::contains).findFirst().map(AffixRules::bothChange);
    }

    private static String bothChange(EnemyStat stat) {
        return "both change its " + stat.title().toLowerCase(Locale.ROOT);
    }
}
