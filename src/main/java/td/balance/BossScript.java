package td.balance;

import td.enemy.BossPower;
import td.enemy.EnemyCatalog;
import td.enemy.Rank;
import td.wave.EnemySlot;
import td.wave.WaveScript;

import java.util.List;
import java.util.Optional;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * A lane's wave script as the one boss in it is tuned: what power it is sent at, and the same script sending it at
 * another. The wave parser says whether and how strong the lane sends it, so a boss that takes its rank or power from a
 * bracket, or is a boss by its id alone, is the same boss as one with its rank word before it. A lane without the boss
 * sends it last.
 *
 * @param bossId  the boss's wave-script id
 * @param catalog the level's enemies
 */
record BossScript(String script, String bossId, EnemyCatalog catalog) {

    private static final String WORD_START = "(?<![^ (])";
    private static final String WORD_END = "(?![^ )])";

    /** Whether the lane sends the boss as written. */
    boolean sends() {
        return !sentBy(this.script, this.bossId, this.catalog).isEmpty();
    }

    /** The power the lane sends the boss at; the standard where it does not. */
    int power() {
        int standard = BossPower.standard().percent();
        double authored = sentBy(this.at(standard), this.bossId, this.catalog).getFirst().definition().baseHealth();
        return sentBy(this.script, this.bossId, this.catalog).stream()
                .mapToInt(boss -> Math.toIntExact(Math.round(standard * boss.definition().baseHealth() / authored)))
                .findFirst().orElse(standard);
    }

    /** The script with its boss at {@code power}, everything else as written. */
    String at(int power) {
        String boss = "boss" + power + " " + this.bossId;
        int sent = sentBy(this.script, this.bossId, this.catalog).size();
        if (sent == 0) {
            return this.script + " " + boss;
        }
        if (sent > 1) {
            throw new IllegalArgumentException("'" + this.script + "' sends " + sent + " Bosses '" + this.bossId
                    + "': only a lane that sends one can be measured");
        }
        // The rank word nearest the id is the one that counts, whatever the brackets round it say.
        return this.replacedOnce(WORD_START + "boss\\d* +", boss)
                .or(() -> this.replacedOnce(WORD_START, boss))
                .orElseThrow(() -> new IllegalArgumentException("'" + this.script + "' names '" + this.bossId
                        + "' more than once: write the one to measure as 'boss " + this.bossId + "'"));
    }

    /** The script with {@code boss} for the id and the {@code before} it, when that stands in it exactly once. */
    private Optional<String> replacedOnce(String before, String boss) {
        Matcher named = Pattern.compile(before + Pattern.quote(this.bossId) + WORD_END).matcher(this.script);
        return named.results().count() == 1 ? Optional.of(named.replaceFirst(boss)) : Optional.empty();
    }

    private static List<EnemySlot> sentBy(String script, String bossId, EnemyCatalog catalog) {
        return WaveScript.parse(script, catalog).spawnSequence().stream()
                .filter(EnemySlot.class::isInstance).map(EnemySlot.class::cast)
                .filter(slot -> slot.rank() == Rank.BOSS && slot.definition().id().equals(bossId)).toList();
    }
}
