package td.balance;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Locale;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Writes each type boss's health at 100, as the boss benchmark stored it, into the boss step of its type's source,
 * rounded to the hundred; the owner reads the change and plays before it is kept. It changes that number and nothing
 * else, and leaves a boss whose stored health is already there.
 * <p>
 * {@code mvn -q compile exec:java -Dexec.mainClass=td.balance.BossHealthWriter}, after {@link BossBench}.
 */
public final class BossHealthWriter {

    private static final Path ENEMIES = Path.of("src", "main", "java", "td", "enemy");
    private static final String BOSS_STEP = ".thenBoss(";
    /** The boss step's health: the first one written after the step begins. */
    private static final Pattern HEALTH = Pattern.compile("\\.withHealthAndPrice\\(([0-9_]+),");
    private static final int ROUNDED_TO = 100;
    private static final int GROUPED_FROM = 10_000;

    private BossHealthWriter() {
    }

    /** Applies the stored benchmark sheet. */
    public static void main(String[] args) {
        List<List<String>> sheet = ReportPage.load(BossBench.SHEET);
        int id = sheet.getFirst().indexOf("boss");
        int health = sheet.getFirst().indexOf("health at 100");
        int there = sheet.getFirst().indexOf("limit there");
        int changed = 0;
        for (List<String> row : sheet.subList(1, sheet.size())) {
            if (!BossBench.settled(Integer.parseInt(row.get(there)))) {
                ReportPage.say(row.get(id) + ": its search did not settle; left as it is");
                continue;
            }
            Path file = ENEMIES.resolve(Character.toUpperCase(row.get(id).charAt(0)) + row.get(id).substring(1)
                    + "Enemy.java");
            long rounded = Math.round(Double.parseDouble(row.get(health)) / ROUNDED_TO) * ROUNDED_TO;
            String text = read(file);
            int bossStep = text.indexOf(BOSS_STEP);
            Matcher step = HEALTH.matcher(text);
            if (bossStep < 0 || !step.find(bossStep)) {
                ReportPage.say(row.get(id) + ": no boss step with its health in " + file + "; set it by hand");
                continue;
            }
            if (Long.parseLong(step.group(1).replace("_", "")) == rounded) {
                continue;
            }
            ReportPage.say(row.get(id) + ": " + step.group(1) + " -> " + written(rounded));
            write(file, text.substring(0, step.start(1)) + written(rounded) + text.substring(step.end(1)));
            changed++;
        }
        ReportPage.say(changed + " healths written. Read the change, and play before it is kept.");
    }

    /** {@code points} as a source writes it: {@code 9000}, {@code 11_000}. */
    private static String written(long points) {
        return points < GROUPED_FROM ? String.valueOf(points)
                : String.format(Locale.ROOT, "%,d", points).replace(',', '_');
    }

    private static String read(Path file) {
        try {
            return Files.readString(file, StandardCharsets.UTF_8);
        } catch (IOException e) {
            throw new UncheckedIOException("Cannot read " + file, e);
        }
    }

    private static void write(Path file, String text) {
        try {
            Files.writeString(file, text, StandardCharsets.UTF_8);
        } catch (IOException e) {
            throw new UncheckedIOException("Cannot write " + file, e);
        }
    }
}
