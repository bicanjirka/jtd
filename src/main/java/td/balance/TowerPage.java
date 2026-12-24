package td.balance;

import td.balance.NodePricer.NodePrice;
import td.balance.NodePricer.NodeWorth;
import td.balance.TowerJudge.ClusterStanding;
import td.balance.TowerJudge.MemberStanding;
import td.balance.TowerJudge.RoleCheck;
import td.balance.TowerJudge.StageStanding;
import td.balance.TowerJudge.StrategyStanding;
import td.balance.TowerJudge.TierCost;
import td.balance.TowerJudge.TowerPrice;
import td.balance.TowerSheet.Held;
import td.tower.upgrade.UpgradeTier;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import java.util.OptionalDouble;
import java.util.stream.Collectors;
import java.util.stream.Stream;

/**
 * The tower report's tables: the judge's and the pricer's values in words and columns, each table with a note of
 * what its columns mean and a verdict at the end of each row.
 */
final class TowerPage {

    private static final String NONE = "-";
    private static final String SYNERGY = " synergy";

    private final TowerSheet sheet;
    private final NodePricer pricer;
    private final TowerJudge judge;
    private final List<List<String>> pairs;
    private final TeamSheet teams;

    /**
     * A page of what {@code sheet} measured, what {@code pairs}, the stored pair sheet, holds side by side, and what
     * {@code teams} hold all together.
     */
    TowerPage(TowerSheet sheet, NodePricer pricer, TowerJudge judge, List<List<String>> pairs,
              TeamSheet teams) {
        this.teams = teams;
        this.sheet = sheet;
        this.pricer = pricer;
        this.judge = judge;
        this.pairs = List.copyOf(pairs);
    }

    /** Every table of the page, in the order it shows them: the tower prices first, then the stages. */
    List<ReportPage.Table> tables() {
        return List.of(this.towers(), this.stages(), this.roles(), this.profiles(), this.tiers(), this.nodes(),
                this.clusterPicks(), this.strategies(), this.synergies(), this.climbs(), this.teams(), this.teamShares(), this.teamStrategies(),
                this.bareGrowth());
    }

    /** Every tower's price against its bare worth, and what its whole tree comes to. */
    ReportPage.Table towers() {
        List<List<String>> rows = new ArrayList<>();
        for (String tower : this.sheet.towers()) {
            Held bare = this.sheet.bare(tower);
            Held top = this.judge.best(tower, this.sheet.topStage(tower));
            TowerPrice price = this.judge.price(tower);
            rows.add(List.of(tower, bare.name(), String.valueOf(bare.cost()), ReportPage.number(this.sheet.power(bare)),
                    ReportPage.number(this.sheet.worth(bare)), String.valueOf(price.suggested()), top.label(),
                    String.valueOf(top.cost()), ReportPage.number(this.sheet.worth(top)), ReportPage.number(this.judge.value(top)),
                    String.valueOf(price.topSuggested()), ReportPage.number(this.sheet.worth(top) / price.topSuggested()),
                    price.verdict()));
        }
        return ReportPage.Table.of("Tower prices", List.of("tower", "name", "price", "power", "fair", "suggested", "top build",
                "top cost", "top worth", "top value", "top suggested", "value then", "verdict"), rows).noted("""
                power: the Walkers of a mixed wave the bare tower adds to the partners. fair: that power in credits
                at the going rate. suggested: the price it has when that is near its fair one, else the fair one as
                a round number. top build: its best way to buy the whole tree, what that costs now, what it is
                worth, and value, worth over cost: under 1 the tree costs more than the same power bought as bare
                towers. top suggested and value then: the same build at
                the suggested tower and node prices.""").heating("top value", "value then");
    }

    /** What every bare tower is worth as its free tier nodes open: the figures a tower's price is set against. */
    ReportPage.Table bareGrowth() {
        List<List<String>> rows = new ArrayList<>();
        for (String tower : this.sheet.towers()) {
            Held bare = this.sheet.bare(tower);
            List<Held> grown = new ArrayList<>(List.of(bare));
            this.sheet.raised(bare).stream().sorted(Comparator.comparingInt(Held::raisedTo)).forEach(grown::add);
            List<String> row = new ArrayList<>(List.of(tower, bare.name(), String.valueOf(bare.cost())));
            for (int tier = 0; tier <= this.sheet.topStage(); tier++) {
                row.add(tier < grown.size() ? ReportPage.number(this.sheet.worth(grown.get(tier))) : "");
            }
            for (int tier = 0; tier <= this.sheet.topStage(); tier++) {
                row.add(tier < grown.size() ? ReportPage.number(this.judge.value(grown.get(tier))) : "");
            }
            rows.add(row);
        }
        List<String> header = new ArrayList<>(List.of("tower", "name", "price"));
        List<String> values = new ArrayList<>();
        for (int tier = 0; tier <= this.sheet.topStage(); tier++) {
            header.add("fair at " + stageName(tier));
            values.add("value at " + stageName(tier));
        }
        header.addAll(values);
        return ReportPage.Table.of("Bare growth", header, rows).noted("""
                A tower nothing was bought for, at the XP that opens each tier, so holding that tier's free nodes and
                those below. fair at: what it is worth then, in credits at the going rate. value at: that over its
                price.""").heating(values.toArray(String[]::new));
    }

    /** Every tower at every stage it is bought to, by its best build: what a credit buys there, against its rivals. */
    ReportPage.Table stages() {
        List<List<String>> rows = new ArrayList<>();
        for (String tower : this.sheet.towers()) {
            for (int stage = -1; stage <= this.sheet.topStage(tower); stage++) {
                StageStanding standing = this.judge.stage(tower, stage);
                Held best = standing.best();
                rows.add(List.of(tower, best.name(), String.valueOf(stage), stageName(stage), best.label(),
                        String.valueOf(best.cost()), ReportPage.number(this.sheet.power(best)),
                        ReportPage.number(this.sheet.worth(best)), ReportPage.number(this.judge.value(best)),
                        ReportPage.number(standing.against()), listed(standing.bestAt()), standing.verdict()));
            }
        }
        return ReportPage.Table.of("Stages", List.of("tower", "name", "stage", "bought to", "build", "cost", "power", "worth",
                "value", "vs rivals", "best buy against", "verdict"), rows).noted("""
                One row for each tier a tower is bought whole to, by the build of that tier that pays best. value:
                worth over cost. vs rivals: its value over the median of the judged towers bought to the same tier.
                best buy against: the scenarios where no judged tower of that tier holds more for a credit alone.""")
                .heating("value", "vs rivals");
    }

    /**
     * Every strategy a tower's retune named, set against that tower's other strategies: what a credit of it buys, where
     * it holds the most for a credit, and whether it is the answer to everything or pays far less than a sibling.
     */
    ReportPage.Table strategies() {
        List<List<String>> rows = new ArrayList<>();
        for (StrategyStanding standing : this.judge.strategies()) {
            Held strategy = standing.build();
            List<String> row = new ArrayList<>(List.of(strategy.tower(), strategy.label(), String.valueOf(strategy.cost()),
                    ReportPage.number(this.sheet.power(strategy)), ReportPage.number(this.judge.value(strategy))));
            this.sheet.scenarios().forEach(scenario -> row.add(ReportPage.number(
                    100 * strategy.alone(scenario) / strategy.cost())));
            row.add(listed(standing.leads()));
            row.add(standing.verdict());
            rows.add(row);
        }
        List<String> header = new ArrayList<>(List.of("tower", "strategy", "cost", "power", "value"));
        this.sheet.scenarios().forEach(scenario -> header.add(scenario + " /100"));
        header.addAll(List.of("leads in", "verdict"));
        return ReportPage.Table.of("Strategies", header, rows).noted("""
                The builds a tower's retune named (StrategyBuilds), each bought whole at its own cost. value: worth over
                cost. /100: Walkers held alone for 100 credits. leads in: the scenarios where it holds the most for a
                credit of the tower's strategies. A strategy is the go-to when it leads most of a mixed wave, and weak
                when it pays well under the best of its siblings.""").heating("value");
    }

    /** Every rule a tower's role sets, at every stage, in every scenario it names. */
    ReportPage.Table roles() {
        List<List<String>> rows = new ArrayList<>();
        for (RoleCheck check : this.judge.roles()) {
            String subject = check.rule().subject();
            TowerJudge.Rival rival = this.judge.closest(check);
            rows.add(List.of(check.rule().claim(), this.sheet.bare(subject).name(), stageName(check.stage()), check.scenario(),
                    ReportPage.number(this.judge.perCredit(subject, check.stage(), check.scenario()) * 100),
                    ReportPage.number(this.judge.most(subject, check.stage(), check.scenario())), rival.name(),
                    ReportPage.number(rival.perCredit() * 100), ReportPage.number(rival.most()), check.verdict()));
        }
        return ReportPage.Table.of("Roles", List.of("rule", "tower", "bought to", "scenario", "per 100 credits", "alone",
                "strongest rival", "its per 100 credits", "its alone", "verdict"), rows).noted("""
                Each rule compares what a credit holds alone, by each tower's best build of the same tier: towers
                cost up to three times each other, so a tower is the top of its role when a credit spent on it holds
                the most there. per 100 credits and alone: the subject's Walkers held, for 100 credits and in all. The
                rival shown is the one that most breaks the rule, or comes closest to.""");
    }

    /** What a credit holds alone of each scenario, for every tower at every stage, against the judged towers' median. */
    ReportPage.Table profiles() {
        List<List<String>> rows = new ArrayList<>();
        for (int stage = -1; stage <= this.sheet.topStage(); stage++) {
            for (String tower : this.sheet.towers()) {
                if (this.sheet.stage(tower, stage).isEmpty()) {
                    continue;
                }
                List<String> row = new ArrayList<>(List.of(stageName(stage), this.sheet.bare(tower).name()));
                for (String scenario : this.sheet.scenarios()) {
                    row.add(ReportPage.number(this.judge.profile(tower, stage, scenario)));
                }
                rows.add(row);
            }
        }
        List<String> header = new ArrayList<>(List.of("bought to", "tower"));
        header.addAll(this.sheet.scenarios());
        return ReportPage.Table.of("Profiles", header, rows).noted("""
                What a credit holds alone in each scenario, over the median of the judged towers bought to the same
                tier: 1 is the middle tower, 2 holds twice as much for the money, 0 lets something through at any
                health. A tower's row should be warm where its role is and cool elsewhere; a row warm everywhere is a
                tower with no weakness.""").heating(this.sheet.scenarios().toArray(String[]::new));
    }

    /** Every node: what it is worth alone, in its tier and in the whole tree, and the price that follows. */
    ReportPage.Table nodes() {
        List<List<String>> rows = new ArrayList<>();
        for (String tower : this.sheet.towers()) {
            this.pricer.lines(tower).forEach(line -> rows.add(this.nodeRow(tower, line)));
        }
        return ReportPage.Table.of("Nodes", List.of("tower", "node", "name", "tier", "price", "alone", "in tier", "at top",
                "worth", "fair", "suggested", "share", "moves", "verdict"), rows).noted("""
                alone, in tier, at top: the credits of power the node adds on only the nodes it needs, to its tier
                bought whole, and to the whole tree; a node others need is not credited with them. Nodes multiply
                each other, so those grow with the build and add up to more than the tree. worth: the mean of the
                node's share of what its tier adds to the tiers below it, which is what it gives when bought, and its
                share of what the whole tree adds to the bare tower, which is what it gives in the end; a tower's
                worths add up to its tree. fair: worth as a multiple of five, at the same rate in every tier, and five at
                the least. suggested: the fair price; the
                members of a cluster and the sides of a fork are switched for free, so they share the dearest
                member's. share: the part of the whole tree's power lost without it. moves: the scenarios it changes
                most at the top, alone.""");
    }

    private List<String> nodeRow(String tower, Held line) {
        NodeWorth worth = this.pricer.worth(tower, line);
        NodePrice price = this.pricer.price(tower, line);
        return List.of(tower, line.node(), line.nodeName(), line.tier(), String.valueOf(price.now()),
                ReportPage.number(worth.alone()), number(worth.inTier()), number(worth.atTop()),
                ReportPage.number(worth.worth()), fair(price), String.valueOf(price.suggested()),
                ReportPage.number(worth.share()), this.moves(tower, line.node()), price.verdict());
    }

    /** What each tier of each tower's best whole tree costs, now and as suggested, against its rivals. */
    ReportPage.Table tiers() {
        List<List<String>> rows = new ArrayList<>();
        for (String tower : this.sheet.towers()) {
            for (int tier = 0; tier <= this.sheet.topStage(tower); tier++) {
                TierCost cost = this.judge.tier(tower, tier);
                rows.add(List.of(tower, this.sheet.bare(tower).name(), UpgradeTier.nameOf(tier),
                        String.valueOf(cost.nodes().size()), ReportPage.number(cost.cost()),
                        ReportPage.number(cost.suggested()), ReportPage.number(cost.mine()),
                        ReportPage.number(cost.vsRivals()), cost.verdict()));
            }
        }
        return ReportPage.Table.of("Tiers", List.of("tower", "name", "tier", "nodes", "cost", "suggested", "tower prices",
                "vs rivals", "verdict"), rows).noted("""
                Each tier of the tower's best whole tree: how many nodes it buys there, what they cost now and at
                the suggested prices, that in suggested tower prices, and that over the median of the judged towers'
                same tier. Prices follow what nodes do, so a tier far from its rivals is one whose nodes do too little
                or too much for where they sit.""")
                .heating("vs rivals");
    }

    /** The scenarios the node changes most in the whole tree, alone. */
    private String moves(String tower, String node) {
        String text = this.pricer.moves(tower, node).entrySet().stream()
                .map(move -> move.getKey() + " " + ReportPage.times(move.getValue())).collect(Collectors.joining(", "));
        return text.isEmpty() ? NONE : text;
    }

    /** Every cluster and fork, member by member, as the whole tree holds with each. */
    ReportPage.Table clusterPicks() {
        List<List<String>> rows = new ArrayList<>();
        for (ClusterStanding standing : this.judge.clusters()) {
            for (MemberStanding member : standing.members()) {
                rows.add(List.of(standing.tower(),
                        standing.cluster().fork() ? "fork: " + standing.cluster().name() : standing.cluster().name(),
                        member.pick().name(), member.build().label(), String.valueOf(member.build().cost()),
                        ReportPage.number(this.sheet.power(member.build())), ReportPage.number(standing.vsBest(member)),
                        listed(member.ahead()), member.verdict()));
            }
        }
        return ReportPage.Table.of("Clusters and forks", List.of("tower", "cluster", "member", "build", "cost", "power",
                "vs best", "ahead at", "verdict"), rows).noted("""
                Each member of a cluster, and each side of a fork, in the whole tree bought with it. vs best: the
                power a credit of that build buys, over the best member's. ahead at: the scenarios where it adds
                clearly more than every other member. Members should sit within a band of each other and each be
                ahead somewhere.""").heating("vs best");
    }

    /** Every two towers side by side: what they hold together over what they hold apart. */
    ReportPage.Table synergies() {
        List<String> stored = this.pairs.getFirst();
        List<String> columns = stored.stream().filter(column -> column.endsWith(" synergy")).toList();
        List<List<String>> rows = new ArrayList<>();
        for (List<String> pair : this.pairs.subList(1, this.pairs.size())) {
            List<String> cells = columns.stream().map(column -> pair.get(stored.indexOf(column))).toList();
            TowerJudge.Synergy synergy = TowerJudge.synergy(pair.get(0), pair.get(2), cells);
            List<String> row = new ArrayList<>(pair.subList(0, 5));
            row.addAll(cells);
            row.add(ReportPage.number(synergy.mean()));
            row.add(synergy.verdict());
            rows.add(row);
        }
        List<String> header = new ArrayList<>(stored.subList(0, 5));
        header.addAll(columns);
        header.addAll(List.of("mean", "verdict"));
        List<String> heat = new ArrayList<>(columns);
        heat.add("mean");
        return ReportPage.Table.of("Synergies", header, rows).noted("""
                Two towers on neighbouring cells: what they hold together over what each holds alone, added up, by
                scenario, and the geometric mean. Above 1 they help each other; below 1 they waste hits on the same
                enemy or undo each other's work.""").heating(heat.toArray(String[]::new));
    }

    /** Every tier of every tower by its best build: what a credit buys there over what it buys a tier below. */
    ReportPage.Table climbs() {
        List<List<String>> rows = new ArrayList<>();
        for (String tower : this.sheet.towers()) {
            for (int stage = 0; stage <= this.sheet.topStage(tower); stage++) {
                double value = this.judge.value(this.judge.best(tower, stage));
                double below = this.judge.value(this.judge.best(tower, stage - 1));
                rows.add(List.of(tower, this.sheet.bare(tower).name(), stageName(stage), ReportPage.number(value),
                        below > 0 ? ReportPage.number(value / below) : NONE,
                        below > 0 ? TowerJudge.climbVerdict(tower, value / below) : TowerJudge.NOT_JUDGED));
            }
        }
        return ReportPage.Table.of("Climbs", List.of("tower", "name", "bought to", "value", "vs tier below", "verdict"),
                rows).noted("""
                One row for each tier of a tower, by the build of that tier that pays best. value: worth over cost.
                vs tier below: that over the value of the tower bought whole to the tier below. At 1 a credit spent
                on the tier buys what a credit bought before it; well above 1 the tier's nodes are priced under
                what they add, and buying up beats every other purchase.""").heating("vs tier below");
    }

    /** Every team at every stage: what it holds over its parts, and what a credit holds in it. */
    ReportPage.Table teams() {
        List<String> scenarios = this.teams.scenarios();
        List<List<String>> rows = new ArrayList<>();
        for (String name : this.teams.names()) {
            List<TeamSheet.Team> climb = this.teams.climb(name);
            for (int i = 0; i < climb.size(); i++) {
                TeamSheet.Team team = climb.get(i);
                List<String> cells = scenarios.stream().map(team.synergy()::get).toList();
                double overBelow = i == 0 ? 1 : team.aCredit() / climb.get(i - 1).aCredit();
                List<String> row = new ArrayList<>(List.of(name, stageName(team.stage()), String.valueOf(team.cost())));
                row.addAll(cells);
                row.addAll(List.of(ReportPage.number(TowerJudge.mean(cells)), ReportPage.number(team.holds()),
                        String.format(Locale.ROOT, "%.3f", team.aCredit()),
                        i == 0 ? NONE : ReportPage.number(team.aCredit() / climb.getFirst().aCredit()),
                        i == 0 ? NONE : ReportPage.number(overBelow), TowerJudge.teamVerdict(name, overBelow)));
                rows.add(row);
            }
        }
        List<String> columns = scenarios.stream().map(scenario -> scenario + SYNERGY).toList();
        List<String> header = new ArrayList<>(List.of("team", "bought to", "cost"));
        header.addAll(columns);
        header.addAll(List.of("mean", "holds", "a credit holds", "vs bare", "vs tier below", "verdict"));
        List<String> heat = new ArrayList<>(columns);
        heat.addAll(List.of("mean", "vs tier below"));
        return ReportPage.Table.of("Teams", header, rows).noted("""
                One of every judged tower round one stretch of lane, each bought whole to the tier, the same
                with the support towers among them, and each team a strategy names. The synergy columns are what
                the team holds together over what its towers hold each alone, by scenario, and their geometric
                mean. holds: the Walkers of a mixed wave the team holds; a credit holds: that over what the team
                cost, then against the bare team and against the tier below. This, not a tower alone, is what a
                late round meets.""")
                .heating(heat.toArray(String[]::new));
    }

    /** The team of every judged tower, bought whole, less each tower in turn: what the team holds without it. */
    ReportPage.Table teamShares() {
        TeamSheet.Team whole = this.teams.top(TeamMeter.JUDGED);
        List<List<String>> rows = new ArrayList<>();
        for (String tower : whole.members()) {
            this.teams.less(tower).ifPresent(less -> {
                double left = less.holds() / whole.holds();
                rows.add(List.of(tower, this.sheet.bare(tower).name(), String.valueOf(whole.cost() - less.cost()),
                        ReportPage.number((double) (whole.cost() - less.cost()) / whole.cost()),
                        ReportPage.number(less.holds()), ReportPage.number(left),
                        String.format(Locale.ROOT, "%.3f", less.aCredit()), this.teams.plus(tower)
                                .map(plus -> ReportPage.number(plus.holds() / whole.holds())).orElse(NONE), TowerJudge.shareVerdict(left)));
            });
        }
        return ReportPage.Table.of("Team shares", List.of("tower", "name", "cost", "of the team's cost", "holds without",
                "of what the team holds", "a credit holds without", "with a second one", "verdict"), rows).noted(String.format(Locale.ROOT, """
                The team of every judged tower bought whole (%d credits, %s Walkers of a mixed wave, %.3f a credit),
                and the same team with one tower taken out. A tower the team holds little without is one whose
                slows, stops or marks every other tower's damage runs on: tune it against this row, not only
                against its own. with a second one: what the team holds with two of it, over what it holds; what a
                second tower adds is the most it can be worth to build two of a kind.""", whole.cost(), ReportPage.number(whole.holds()), whole.aCredit()))
                .heating("of what the team holds");
    }

    /** Every team but the supported one bought whole, set against the others: what a credit holds in each, and where. */
    ReportPage.Table teamStrategies() {
        List<String> scenarios = this.teams.scenarios();
        List<TeamSheet.Team> tops = this.teams.names().stream().filter(name -> !TeamMeter.SUPPORTED.equals(name))
                .map(this.teams::top).toList();
        List<List<String>> rows = new ArrayList<>();
        for (TeamSheet.Team team : tops) {
            List<TeamSheet.Team> others = tops.stream().filter(other -> other != team).toList();
            List<String> leads = scenarios.stream().filter(scenario -> {
                double most = others.stream().mapToDouble(other -> other.aCredit(List.of(scenario))).max().orElse(0);
                double own = team.aCredit(List.of(scenario));
                return own > 0 && !others.isEmpty() && own >= most * (1 - TowerSheet.NOISE);
            }).toList();
            double best = others.stream().mapToDouble(TeamSheet.Team::aCredit).max().orElse(Double.NaN);
            double share = leads.stream().mapToDouble(TowerSheet::weightOf).sum()
                    / scenarios.stream().mapToDouble(TowerSheet::weightOf).sum();
            rows.add(List.of(team.name(), String.join(" ", team.members()), String.valueOf(team.cost()),
                    ReportPage.number(team.holds()), String.format(Locale.ROOT, "%.3f", team.aCredit()),
                    Double.isNaN(best) ? NONE : ReportPage.number(team.aCredit() / best), listed(leads), team.builds(),
                    TowerJudge.strategyVerdict(team.aCredit(), best, share)));
        }
        return ReportPage.Table.of("Team strategies", List.of("team", "members", "cost", "holds", "a credit holds",
                "vs best other", "leads at", "builds", "verdict"), rows).noted("""
                The team of every judged tower and each team a strategy names, bought whole, set against each
                other. a credit holds: the Walkers of a mixed wave the team holds over what it cost. leads at:
                the scenarios where a credit holds most in this team. builds: the way each member is bought
                whole, searched in the team. Each team should lead somewhere and none everywhere: then which
                towers to combine is a choice.""").heating("vs best other");
    }

    /** The rows of {@code tables} whose verdict breaks a rule, gathered. */
    static ReportPage.Table findings(List<ReportPage.Table> tables) {
        List<List<String>> rows = new ArrayList<>();
        for (ReportPage.Table table : tables) {
            for (List<String> row : table.rows()) {
                String verdict = row.getLast();
                if (Stream.of("BREACH", "DOMINANT", "RUNAWAY").anyMatch(verdict::startsWith)) {
                    rows.add(List.of(table.title(), String.join(" / ", row.subList(0, Math.min(4, row.size() - 1))), verdict));
                }
            }
        }
        return ReportPage.Table.of("Breaches and dominant picks", List.of("table", "what", "verdict"), rows).noted("""
                Every row of the tables below that breaks a role, lowers a build, outclasses its rivals or undoes what an
                enemy does. Warnings
                (prices off, nodes weak or strong for their tier, unmeasured nodes) stay in their own tables.""");
    }

    /** The prices as the next stage and the retune read them: one row for each tower and each node. */
    ReportPage.Table prices() {
        List<List<String>> rows = new ArrayList<>();
        for (String tower : this.sheet.towers()) {
            Held bare = this.sheet.bare(tower);
            double worth = this.sheet.worth(bare);
            TowerPrice price = this.judge.price(tower);
            rows.add(List.of(tower, "", bare.name(), "", String.valueOf(bare.cost()), ReportPage.number(worth),
                    String.valueOf(atLeastOne(worth)), String.valueOf(price.suggested()), price.verdict()));
            for (Held line : this.pricer.lines(tower)) {
                NodePrice node = this.pricer.price(tower, line);
                rows.add(List.of(tower, line.node(), line.nodeName(), line.tier(), String.valueOf(node.now()),
                        ReportPage.number(this.pricer.worth(tower, line).worth()), fair(node),
                        String.valueOf(node.suggested()), node.verdict()));
            }
        }
        return ReportPage.Table.of("Prices", List.of("tower", "node", "name", "tier", "price", "worth", "fair", "suggested",
                "verdict"), rows);
    }

    private static String fair(NodePrice price) {
        return price.fair() == 0 ? NONE : String.valueOf(price.fair());
    }

    private static String listed(List<String> scenarios) {
        return scenarios.isEmpty() ? NONE : String.join(", ", scenarios);
    }

    private static String stageName(int stage) {
        return stage < 0 ? BenchBuilds.BARE : UpgradeTier.nameOf(stage);
    }

    private static String number(OptionalDouble value) {
        return value.stream().mapToObj(ReportPage::number).findFirst().orElse(NONE);
    }

    private static int atLeastOne(double credits) {
        return Math.max(1, (int) Math.round(credits));
    }
}
