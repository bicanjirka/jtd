package td.balance;

import td.balance.DefencePricer.Yardstick;
import td.balance.RoundJudge.RoundStanding;
import td.balance.RoundMeter.RoundPower;
import td.level.LevelDefinition;
import td.tower.upgrade.UpgradeTier;

import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.stream.Collectors;

/** The wave stage's tables: every round of a level in columns, with what it asks for and its verdict. */
final class WavePage {

    static final String TITLE = "Waves";
    static final List<String> HEADER = List.of("level", "round", "walkers", "bounty", "bonus", "pays", "bank",
            "need", "room", "even", "xp", "opens", "asks for", "verdict", "lanes");
    /** A round asks for a part of a defence it leans on this many times as much as Walkers do. */
    private static final double ASKS_FROM = 1.4;

    private WavePage() {
    }

    /** The stored row of {@code standing}, a round of the level named {@code level}, in {@link #HEADER}'s order. */
    static List<String> row(String level, RoundStanding standing) {
        RoundPower power = standing.power();
        double had = standing.bank();
        String xp = standing.xp().stream().map(String::valueOf).collect(Collectors.joining(" | "));
        String scripts = power.lanes().stream()
                .map(sent -> String.format(Locale.ROOT, "[%.0f] %s", sent.walkers(), sent.script()))
                .collect(Collectors.joining(" | "));
        return List.of(level, String.valueOf(power.round()), ReportPage.number(power.walkers()),
                String.valueOf(power.bounty()), String.valueOf(power.bonus()),
                ReportPage.number((power.bounty() + power.bonus()) / power.walkers()),
                String.format(Locale.ROOT, "%.0f", had), String.format(Locale.ROOT, "%.0f", power.need()),
                ReportPage.number(had / power.need()), ReportPage.number(standing.even()), xp,
                opened(standing.xp().stream().mapToInt(Integer::intValue).max().orElse(0)), asksFor(power.answers()),
                standing.verdict(), scripts);
    }

    /** The highest tier a tower with {@code xp} has opened at the standard gates. */
    static String opened(int xp) {
        List<UpgradeTier> tiers = UpgradeTier.standard();
        int open = 0;
        for (int tier = 0; tier < tiers.size(); tier++) {
            if (tiers.get(tier).xp() <= xp) {
                open = tier;
            }
        }
        return UpgradeTier.nameOf(open);
    }

    /** The parts of a defence a round leans on more than Walkers do, the most first. */
    static String asksFor(Map<String, Double> answers) {
        return answers.entrySet().stream()
                .filter(answer -> answer.getValue() >= ASKS_FROM)
                .sorted(Map.Entry.<String, Double>comparingByValue().reversed())
                .map(answer -> Double.isInfinite(answer.getValue()) ? "needs " + answer.getKey()
                        : String.format(Locale.ROOT, "%s %.1f", answer.getKey(), answer.getValue()))
                .reduce((left, right) -> left + ", " + right).orElse("");
    }

    /** The console's line before {@code level}'s rows. */
    static String heading(LevelDefinition level) {
        return String.format(Locale.ROOT, "%s: starts with %d credits, %d lives, %d lanes", level.name(),
                level.startingCredits(), level.startingLives(), level.paths().size());
    }

    /** The table of {@code level}'s {@code rows}, without the level's column. */
    static ReportPage.Table level(LevelDefinition level, Yardstick yardstick, List<List<String>> rows) {
        return ReportPage.Table.of(level.name(), HEADER.subList(1, HEADER.size()),
                rows.stream().map(row -> row.subList(1, row.size())).toList())
                .noted(String.format(Locale.ROOT, "Starts with %d credits: %.1f towers at the average price of %.0f. "
                                + "%d lives, %d lanes.", level.startingCredits(),
                        level.startingCredits() / yardstick.steps().getFirst().cost(),
                        yardstick.steps().getFirst().cost(), level.startingLives(), level.paths().size()))
                .heating("room", "even");
    }

    /** What the page says above its tables. */
    static String intro(Yardstick yardstick) {
        return String.format(Locale.ROOT, """
                Every round of every level, measured with no tower on the board, against what the level has paid \
                by then. <b>walkers</b>: the round's strength in Walkers of the lowest rank. <b>pays</b>: bounty \
                and clear bonus per Walker of strength. <b>bank</b>: the starting credits and everything earlier \
                rounds paid. <b>need</b>: what the cheapest defence that holds the round costs, built of the \
                average member of the team of every judged tower (bare %.0f credits for %.1f Walkers on the bench; \
                each later copy dearer; tiers after, each worth what the team holds at it), best cell first. <b>room</b>: bank over need. <b>even</b>: room over the line the \
                level's rooms follow; under %.1f is a gate. <b>xp</b>: what a tower that has stood on each lane \
                since the first round has earned before this one; <b>opens</b>: the tier the richest lane's has \
                opened at the standard gates. <b>asks for</b>: the part of a defence the round leans on more \
                than Walkers do.""", yardstick.steps().getFirst().cost(), yardstick.steps().getFirst().walkers(),
                RoundJudge.GATE);
    }
}
