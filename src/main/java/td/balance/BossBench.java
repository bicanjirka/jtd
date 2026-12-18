package td.balance;

import ch.qos.logback.classic.Level;
import ch.qos.logback.classic.Logger;
import org.slf4j.LoggerFactory;
import td.balance.DefenceSearch.Found;
import td.enemy.BossPower;
import td.enemy.EnemyCatalog;
import td.enemy.EnemyDefinition;
import td.enemy.Rank;
import td.enemy.RankedEnemy;
import td.tower.TowerFactory.Type;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.EnumSet;
import java.util.List;
import java.util.Map;
import java.util.OptionalInt;
import java.util.Set;

/**
 * The boss benchmark (the feature request's "Boss power"): for each type boss, the health at which the best team of the
 * {@link GeneralPanel} on {@link BossArena} still just wins. That health is found as a fixed point: the boss is measured
 * at its own health, its health is scaled by the limit found, and it is measured again, until its limit is the standard
 * power within a twentieth. A boss's fight is measured as written, so a power that would move what it calls (a march's
 * ranks) does not bend the answer. Beside it: how fast the panel's best team fades past the limit, the boss's limit at that
 * health against the panel with half and with twice the purse, and, if asked, the limit of a defence searched for that
 * boss: a ceiling a player who knows the boss may reach, and its credit boundary: the least purse with which the panel's
 * best team still beats it at its own health.
 * <p>
 * {@code mvn -q compile exec:java -Dexec.mainClass=td.balance.BossBench -Dexec.args="--boss yeti"}; with no
 * {@code --boss} it measures every type boss, {@code --boss yeti,magma} some; {@code --credits 1500} sets another purse,
 * {@code --ceiling} also searches the ceiling, {@code --trials 800} capping each climb of it, {@code --boundary} also
 * searches the credit boundary, and
 * {@code --judged-from 201} judges on other seeds, for another sample. It stores
 * {@code boss-bench.tsv} (a run of some bosses replaces only their rows), {@code boss-bench-defences.tsv} (each boss's
 * best panel team, and its searched defence) and {@code boss-bench.html}.
 */
public final class BossBench {

    private static final String SHEET = "boss-bench";
    static final String DEFENCES = "boss-bench-defences";
    private static final String MEASURED = "AtHealth";
    private static final int TRIALS = 800;
    /** How often the health is scaled by its limit before the run takes what it has. */
    private static final int ROUNDS = 4;
    static final List<String> HEADER = List.of("boss", "credits", "own health", "health at 100", "limit at own health",
            "team", "fades by", "half purse", "double purse", "credit boundary", "ceiling", "searched towers", "limit there");
    static final List<String> DEFENCE_HEADER = List.of("boss", "defence", "tower");
    private static final String NOTE = "<b>health at 100</b>: the health at which the best team of the general panel"
            + " still just wins, losing no life on at least 85% of twelve seeds. <b>limit at own health</b>: that team's"
            + " limit, in percent, against the boss as written. <b>team</b>: which. <b>fades by</b>: how much more power that"
            + " team still wins half its seeds at: near 1, the boss turns from beaten to unbeatable within a small step."
            + " <b>half purse</b>, <b>double purse</b>: the boss's limit at its health at 100 against the panel with half"
            + " and twice the purse. <b>credit boundary</b>: the least purse, within a twentieth, with which the best"
            + " team of the panel still beats the boss at its own health and the standard power; none within four times"
            + " the purse; - unless asked. <b>ceiling</b>: the limit of a defence searched for the boss, at its health at 100;"
            + " its cells and nodes are in boss-bench-defences.tsv. <b>limit there</b>: the panel's limit at the health at"
            + " 100; more than a twentieth off 100, the search did not settle and that health is not to be used."
            + " A limit of <b>none</b>: lost even at the least power a script may write.";

    private BossBench() {
    }

    /** Measures the bosses asked for, prints and stores each as it is done. */
    public static void main(String[] args) {
        ((Logger) LoggerFactory.getLogger(org.slf4j.Logger.ROOT_LOGGER_NAME)).setLevel(Level.ERROR);
        EnemyCatalog catalog = EnemyCatalog.builtIn();
        ToolArguments given = ToolArguments.of(args, Set.of("--boss", "--trials", "--credits", "--judged-from"),
                Set.of("--ceiling", "--boundary"));
        List<String> asked = given.value("--boss").map(ids -> Arrays.asList(ids.split(",")))
                .orElseGet(() -> catalog.ids().stream().filter(id -> isTypeBoss(catalog.ranked(id))).toList());
        int trials = given.value("--trials").map(Integer::parseInt).orElse(TRIALS);
        int credits = given.value("--credits").map(Integer::parseInt).orElse(BossArena.CREDITS);
        OptionalInt ceilingTrials = given.has("--ceiling") ? OptionalInt.of(trials) : OptionalInt.empty();
        boolean boundary = given.has("--boundary");
        long judgedFrom = given.value("--judged-from").map(Long::parseLong).orElse(BossArena.JUDGED_FROM);
        Map<Type, List<BossDefence.Loadout>> loadouts = DefenceSearch.loadoutsOf(EnumSet.allOf(Type.class));
        for (String id : asked) {
            if (!catalog.contains(id) || !isTypeBoss(catalog.ranked(id))) {
                throw new IllegalArgumentException(id + " is no type boss");
            }
            Measured measured = measure(new Board(catalog.ranked(id), judgedFrom), credits, loadouts, ceilingTrials, boundary);
            store(measured, credits);
        }
    }

    private static boolean isTypeBoss(RankedEnemy enemy) {
        return !enemy.isUnique() && enemy.effectiveRank(Rank.BOSS) == Rank.BOSS;
    }

    /** One boss's row, and the defences it was measured with. */
    private record Measured(String id, List<String> row, BossDefence team, BossDefence searched) {
    }

    /** A boss's ladder, and the seeds its trials are judged on. */
    private record Board(RankedEnemy ladder, long judgedFrom) {

        /** The arena with the boss at {@code health}, every other part of its fight as written. */
        BossArena at(int health, int credits) {
            EnemyDefinition boss = this.ladder.definitionFor(Rank.BOSS);
            String measured = health == boss.baseHealth() ? boss.id() : boss.id() + MEASURED;
            List<RankedEnemy> natives = health == boss.baseHealth() ? List.of() : List.of(this.ladder.cloneAs(measured,
                    (rank, one) -> rank == Rank.BOSS ? one.withHealthAndPrice(health, one.price()) : one));
            return BossArena.onTheBenchmark(measured, credits, natives, this.judgedFrom);
        }
    }

    private static Measured measure(Board board, int credits, Map<Type, List<BossDefence.Loadout>> loadouts,
            OptionalInt ceilingTrials, boolean boundary) {
        String id = board.ladder().definitionFor(Rank.BOSS).id();
        int own = board.ladder().definitionFor(Rank.BOSS).baseHealth();
        ReportPage.say("== " + id + " with " + credits + " credits");
        int standard = BossPower.standard().percent();
        GeneralPanel.Best atOwn = GeneralPanel.best(board.at(own, credits), loadouts);
        int health = own;
        GeneralPanel.Best best = atOwn;
        for (int round = 0; round < ROUNDS && !settled(best.limit()); round++) {
            // A boss the panel never beats comes down by the largest step there is.
            health = (int) Math.round((double) health * best.limit().orElse(BossPower.LEAST) / standard);
            best = GeneralPanel.best(board.at(health, credits), loadouts);
            ReportPage.say("  at " + health + " health: " + PowerLimit.shown(best.limit()) + "% with " + best.team());
        }
        if (!settled(best.limit())) {
            ReportPage.say("  NOT SETTLED: still " + PowerLimit.shown(best.limit()) + "% at " + health + " health");
        }
        BossArena arena = board.at(health, credits);
        BossDefence team = best.defence();
        OptionalInt half = PowerLimit.of(power -> {
            BossArena.Trial trial = arena.judge(team, power);
            return trial.won() * 2 >= trial.seeds();
        });
        OptionalInt halfPurse = GeneralPanel.best(board.at(health, credits / 2), loadouts).limit();
        OptionalInt doublePurse = GeneralPanel.best(board.at(health, credits * 2), loadouts).limit();
        String creditBoundary = boundary ? PowerLimit.shown(CreditBoundary.of(purse -> panelWins(board.at(own, purse), loadouts),
                credits)) : "-";
        BossDefence searched = ceilingTrials.stream().mapToObj(trials -> searched(arena, loadouts, trials)).findFirst()
                .orElse(BossDefence.none());
        String ceiling = searched.posts().isEmpty() ? "-" : PowerLimit.shown(arena.limit(searched));
        List<String> row = List.of(id, String.valueOf(credits), String.valueOf(own), String.valueOf(health),
                PowerLimit.shown(atOwn.limit()), best.team(), fadesBy(half, best.limit()), PowerLimit.shown(halfPurse),
                PowerLimit.shown(doublePurse), creditBoundary,
                ceiling, searched.posts().isEmpty() ? "-" : searched.kinds(),
                PowerLimit.shown(best.limit()));
        ReportPage.say(String.join(" | ", row));
        return new Measured(id, row, team, searched);
    }

    /** How many times over {@code limit} the power {@code half} of the seeds are still won at lies; nothing without a limit. */
    private static String fadesBy(OptionalInt half, OptionalInt limit) {
        // Whoever wins nearly every seed wins half of them, so where there is a limit there is the other power too.
        return limit.stream().mapToObj(most -> ReportPage.number((double) half.orElseThrow() / most)).findFirst().orElse("-");
    }

    /** Whether a team of the panel that {@code arena}'s purse builds beats its boss at the standard power. */
    private static boolean panelWins(BossArena arena, Map<Type, List<BossDefence.Loadout>> loadouts) {
        int standard = BossPower.standard().percent();
        boolean wins = GeneralPanel.placed(arena, loadouts).stream().map(GeneralPanel.Placed::defence)
                .anyMatch(team -> arena.left(team).isPresent() && arena.judge(team, standard).wins());
        ReportPage.progress("  with " + arena.credits() + " credits: " + (wins ? "beaten" : "not beaten"));
        return wins;
    }

    /** Whether {@code limit}, the panel's at a health, is the standard power within a twentieth. */
    private static boolean settled(OptionalInt limit) {
        int standard = BossPower.standard().percent();
        return limit.stream().anyMatch(percent -> Math.abs(percent - standard) * 20 <= standard);
    }

    /** The best defence a search finds for the boss of {@code arena}, climbed at the standard power and at its limit. */
    private static BossDefence searched(BossArena arena, Map<Type, List<BossDefence.Loadout>> loadouts, int trials) {
        DefenceSearch search = new DefenceSearch(arena, EnumSet.allOf(Type.class), loadouts);
        int standard = BossPower.standard().percent();
        List<List<Type>> teams = StrategyTeams.all().stream().map(StrategyTeams.Strategy::members).toList();
        Found first = search.climb(search.start(teams, standard), standard, trials);
        int firstLimit = arena.limit(first.defence()).orElse(BossPower.LEAST);
        Found second = search.climb(new Found(first.defence(), arena.trial(first.defence(), firstLimit)), firstLimit,
                trials);
        return arena.limit(second.defence()).orElse(0) >= firstLimit ? second.defence() : first.defence();
    }

    /** Puts {@code measured} in the stored sheets in place of any earlier row of its boss, and publishes the page. */
    private static void store(Measured measured, int credits) {
        List<List<String>> rows = new ArrayList<>(earlier(SHEET, HEADER, measured.id()));
        rows.add(measured.row());
        List<List<String>> defences = new ArrayList<>(earlier(DEFENCES, DEFENCE_HEADER, measured.id()));
        measured.team().posts().forEach(post -> defences.add(List.of(measured.id(), "panel", post.line())));
        measured.searched().posts().forEach(post -> defences.add(List.of(measured.id(), "searched", post.line())));
        ReportPage.Table table = ReportPage.Table.of("Boss benchmark", HEADER, rows).noted(NOTE);
        ReportPage.store(SHEET, table);
        ReportPage.store(DEFENCES, ReportPage.Table.of("Defences", DEFENCE_HEADER, defences));
        ReportPage.publish(SHEET, "Boss benchmark", "Every type boss on the Amber Hive's lane, alone, against general"
                + " teams of " + credits + " credits, every tier open.", List.of(table));
    }

    /** The stored rows of {@code sheet} but those of {@code id}. */
    private static List<List<String>> earlier(String sheet, List<String> header, String id) {
        return ReportPage.rows(sheet, header).stream().filter(row -> !row.getFirst().equals(id)).toList();
    }
}
