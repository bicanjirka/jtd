package td.balance;

import td.level.LevelDefinition;
import td.path.Point;
import td.tower.TowerFactory;
import td.tower.upgrade.UpgradeNode;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import java.util.stream.Collectors;

/**
 * The play check's tables: each player's verdict, the upgrades the best effort bought, every round of every play and
 * the towers each play ended with, in words and columns.
 */
final class PlayPage {

    static final List<String> HEADER = List.of("player", "may buy", "leaks", "first leak", "lost in", "towers",
            "on towers", "on upgrades", "upgrade share", "unspent", "verdict");
    static final List<String> ROUND_HEADER = List.of("player", "round", "unspent", "idle", "paid", "on towers",
            "on upgrades", "leaks", "leaked", "closest", "room", "bought");
    static final List<String> SCRIPT_HEADER = List.of("player", "seed", "round", "offset", "action");
    private static final List<String> TOWER_HEADER = List.of("player", "tower", "cell", "damage", "kills", "xp",
            "nodes");
    private static final List<String> NODE_HEADER = List.of("tower", "node", "name", "tier", "price", "bought",
            "first in round");

    private PlayPage() {
    }

    /** The console's line for {@code contestant}'s play, which took {@code seconds}. */
    static String played(Contestant contestant, PlayRecord play, double seconds) {
        return String.format(Locale.ROOT, "%-18s %s  (%.0f s)", contestant.name(),
                PlayJudge.verdict(contestant.expect(), play), seconds);
    }

    /** {@code contestant}'s row of the verdict table. */
    static List<String> row(Contestant contestant, PlayRecord play) {
        int onTowers = play.rounds().stream().mapToInt(round -> round.economy().spent().towers()).sum();
        int onUpgrades = play.rounds().stream().mapToInt(round -> round.economy().spent().upgrades()).sum();
        PlayRecord.Round last = play.rounds().getLast();
        return List.of(contestant.name(), contestant.mayBuy(), String.valueOf(play.result().leaks()),
                dashed(PlayJudge.firstLeak(play)), dashed(PlayJudge.lostIn(play)), String.valueOf(play.towers().size()),
                String.valueOf(onTowers), String.valueOf(onUpgrades),
                ReportPage.number(onUpgrades / (double) Math.max(1, onTowers + onUpgrades)),
                String.valueOf(last.economy().creditsAtStart() + last.economy().income().total()),
                PlayJudge.rowVerdict(contestant.expect(), play));
    }

    private static String dashed(int round) {
        return round == 0 ? "-" : String.valueOf(round);
    }

    /** One row a round of {@code player}'s {@code play}; {@code rooms} is the wave stage's room by round. */
    static List<List<String>> roundRows(String player, PlayRecord play, Map<String, String> rooms) {
        List<List<String>> rows = new ArrayList<>();
        for (PlayRecord.Round round : play.rounds()) {
            String bought = play.actions().stream().filter(action -> action.round() == round.number())
                    .map(action -> action.action().toLine()).collect(Collectors.joining("; "));
            rows.add(List.of(player, String.valueOf(round.number()), String.valueOf(round.economy().creditsAtStart()),
                    ReportPage.number(PlayJudge.idleShare(play, round.number())),
                    String.valueOf(round.economy().income().total()), String.valueOf(round.economy().spent().towers()),
                    String.valueOf(round.economy().spent().upgrades()), String.valueOf(round.pressure().leaked()),
                    leaked(play, round.number()),
                    ReportPage.number(round.pressure().closest()),
                    rooms.getOrDefault(String.valueOf(round.number()), ""), bought));
        }
        return rows;
    }

    /** What leaked in round {@code round} of {@code play}: each kind at its rank, with how many. */
    private static String leaked(PlayRecord play, int round) {
        Map<String, Integer> kinds = new LinkedHashMap<>();
        play.ends().stream().filter(end -> end.leaked() && end.round() == round)
                .forEach(end -> kinds.merge(end.foe().rank().name().toLowerCase(Locale.ROOT) + " " + end.foe().kind(), 1,
                        Integer::sum));
        return kinds.entrySet().stream().map(entry -> entry.getValue() + " " + entry.getKey())
                .collect(Collectors.joining(", "));
    }

    /** One row an action of {@code player}'s {@code play}: the script that replays it, on the seed it was played on. */
    static List<List<String>> scriptRows(String player, PlayRecord play) {
        return play.actions().stream().map(action -> List.of(player, String.valueOf(play.play().seed()),
                String.valueOf(action.round()), String.valueOf(action.offset()), action.action().toLine())).toList();
    }

    /** One row a tower {@code player}'s {@code play} ended with. */
    static List<List<String>> towerRows(String player, PlayRecord play) {
        return play.towers().stream().map(tower -> List.of(player, tower.type().displayName(),
                tower.cell().x() + "," + tower.cell().y(), String.valueOf(tower.score().damage()),
                String.valueOf(tower.score().kills()), String.valueOf(tower.score().xp()),
                String.join(" ", tower.nodes()))).toList();
    }

    /** Each node {@code play} bought: on how many towers, and the round it first was. */
    private static List<List<String>> nodeRows(PlayRecord play) {
        Map<Point, TowerFactory.Type> built = new LinkedHashMap<>();
        Map<String, int[]> bought = new LinkedHashMap<>();
        Map<String, TowerFactory.Type> owner = new LinkedHashMap<>();
        for (PlayRecord.TimedAction action : play.actions()) {
            switch (action.action()) {
                case PlayerAction.Build build -> built.put(build.cell(), build.type());
                case PlayerAction.Upgrade upgrade -> {
                    owner.put(upgrade.nodeId(), built.get(upgrade.cell()));
                    bought.computeIfAbsent(upgrade.nodeId(), _ -> new int[]{0, action.round()})[0]++;
                }
                case PlayerAction.Sell sell -> built.remove(sell.cell());
            }
        }
        List<List<String>> rows = new ArrayList<>();
        bought.forEach((id, count) -> {
            TowerFactory.Type type = owner.get(id);
            Optional<UpgradeNode> node = BenchLane.treeOf(type).nodes().stream()
                    .filter(one -> one.id().equals(id)).findFirst();
            rows.add(List.of(type.displayName(), id, node.map(UpgradeNode::displayName).orElse(""),
                    node.map(one -> String.valueOf(one.tier())).orElse(""),
                    node.map(one -> String.valueOf(one.price())).orElse(""), String.valueOf(count[0]),
                    String.valueOf(count[1])));
        });
        return rows;
    }

    static ReportPage.Table verdicts(List<List<String>> rows) {
        return ReportPage.Table.of("Verdicts", HEADER, rows).noted("""
                <b>leaks</b>: lives lost over the whole level, played on past the last life. <b>lost in</b>: the round \
                the level's own lives ran out. <b>on towers / on upgrades</b>: credits spent. <b>unspent</b>: credits \
                left at the end. The best effort must clear with no leak and need what the level paid before its last round; \
                every other player must lose.""");
    }

    static ReportPage.Table upgrades(PlayRecord best) {
        return ReportPage.Table.of("Upgrades the best effort bought", NODE_HEADER, nodeRows(best))
                .noted(PlayJudge.upgradeVerdict(best));
    }

    static ReportPage.Table rounds(List<List<String>> rows) {
        return ReportPage.Table.of("Rounds", ROUND_HEADER, rows).noted("""
                <b>unspent</b>: credits idle as the round started. <b>idle</b>: those as a share of everything paid \
                before the round: near 0 is a round that took all the level had paid. <b>paid</b>: what the round paid. <b>closest</b>: \
                how far the furthest enemy got, 1 once one leaked. <b>room</b>: the wave stage's bank over need for \
                the round, when its sheet is stored.""").heating("room");
    }

    static ReportPage.Table towers(List<List<String>> rows) {
        return ReportPage.Table.of("Towers at the end", TOWER_HEADER, rows);
    }

    /** The page's title for {@code level}. */
    static String title(LevelDefinition level) {
        return "Play check: " + level.name();
    }

    /** What the page says above its tables. */
    static String intro(LevelDefinition level, long seed) {
        return String.format(Locale.ROOT, """
                %s played headlessly, seed %d, by players that try before they buy: before each round a player \
                replays its own play as far as that round, and while it leaks it tries every purchase it can \
                afford and makes the cheapest that holds, or the one that takes the most off the leak for its \
                price. Each player may buy a different part of the shop. Lives never run out in these plays, so \
                a lost level still shows by how much. %d credits to start, %d lives.""", level.name(), seed,
                level.startingCredits(), level.startingLives());
    }
}
