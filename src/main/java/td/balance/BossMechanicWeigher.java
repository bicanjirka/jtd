package td.balance;

import ch.qos.logback.classic.Level;
import ch.qos.logback.classic.Logger;
import org.slf4j.LoggerFactory;
import td.enemy.BossPower;
import td.enemy.EnemyCatalog;
import td.enemy.EnemyDefinition;
import td.enemy.IdentifiedTrait;
import td.enemy.Rank;
import td.enemy.RankedEnemy;
import td.tower.TowerFactory.Type;
import td.util.GameStartupException;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.EnumSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;
import java.util.function.UnaryOperator;

/**
 * What each part of a type boss's fight is worth on the boss benchmark: the boss's limit whole and with one part taken
 * away (a trait, every ability of one term, or a mechanic of its fight), against two defences. One is the defence the
 * benchmark searched for that boss, stored in {@code boss-bench-defences.tsv} by a run with {@code --ceiling}; the other
 * is the best of the {@link GeneralPanel}. A part whose loss lifts the panel's limit
 * but not the searched one is a check the boss's own counter sidesteps; one whose loss lifts neither asks nothing.
 * <p>
 * {@code mvn -q compile exec:java -Dexec.mainClass=td.balance.BossMechanicWeigher -Dexec.args="--boss juggernaut"};
 * {@code --credits 800} sets another purse. It stores {@code boss-mechanics.tsv} and {@code boss-mechanics.html}, a run of
 * some bosses replacing only their rows.
 */
public final class BossMechanicWeigher {

    private static final String SHEET = "boss-mechanics";
    private static final String WHOLE = "nothing";
    private static final String PROBE = "Weighed";
    private static final List<String> HEADER = List.of("boss", "without", "searched", "panel", "panel team");
    private static final String NOTE = "<b>without</b>: the part taken away. <b>searched</b>: the limit, in percent of the"
            + " boss's own health, of the defence the benchmark searched for it; not built where this run's purse does not cover it."
            + " <b>panel</b>: the best limit of the general"
            + " teams, each placed where its kinds cover most lane, with no search; <b>panel team</b>: which.";
    private BossMechanicWeigher() {
    }

    /** Weighs the parts of the bosses asked for, prints and stores each boss as it is done. */
    public static void main(String[] args) {
        ((Logger) LoggerFactory.getLogger(org.slf4j.Logger.ROOT_LOGGER_NAME)).setLevel(Level.ERROR);
        EnemyCatalog catalog = EnemyCatalog.builtIn();
        ToolArguments given = ToolArguments.of(args, Set.of("--boss", "--credits"), Set.of());
        List<String> bosses = Arrays.asList(given.value("--boss")
                .orElseThrow(() -> new IllegalArgumentException("Which boss? --boss juggernaut,templar")).split(","));
        int credits = given.value("--credits").map(Integer::parseInt).orElse(BossArena.CREDITS);
        Map<Type, List<BossDefence.Loadout>> loadouts = DefenceSearch.loadoutsOf(EnumSet.allOf(Type.class));
        for (String id : bosses) {
            RankedEnemy ladder = catalog.ranked(id);
            BossDefence searched = stored(id, loadouts);
            List<GeneralPanel.Placed> panel = GeneralPanel.placed(BossArena.onTheBenchmark(id, credits, List.of(),
                    BossArena.JUDGED_FROM), loadouts);
            List<List<String>> rows = new ArrayList<>();
            for (Part part : partsOf(ladder.definitionFor(Rank.BOSS))) {
                String weighedId = part.name().equals(WHOLE) ? id : id + PROBE;
                List<RankedEnemy> natives = part.name().equals(WHOLE) ? List.of()
                        : List.of(ladder.cloneAs(weighedId, (rank, one) -> rank == Rank.BOSS ? part.change().apply(one) : one));
                BossArena arena = BossArena.onTheBenchmark(weighedId, credits, natives, BossArena.JUDGED_FROM);
                List<String> row = new ArrayList<>(List.of(id, part.name()));
                row.addAll(whyNotAlone(arena).map(why -> List.of("-", "-", "cannot go alone: " + why))
                        .orElseGet(() -> weighed(arena, searched, panel)));
                ReportPage.say(String.join(" | ", row));
                rows.add(row);
            }
            store(id, rows);
        }
    }

    /** A part of a fight, and the change to the boss that takes it away. */
    private record Part(String name, UnaryOperator<EnemyDefinition> change) {
    }

    /** The whole boss, then each trait kind, each ability term and each mechanic it has. */
    private static List<Part> partsOf(EnemyDefinition boss) {
        List<Part> parts = new ArrayList<>(List.of(new Part(WHOLE, UnaryOperator.identity())));
        boss.traitSlots().stream().map(slot -> slot.template().getClass().getSimpleName()).distinct()
                .forEach(kind -> parts.add(new Part("trait " + kind, one -> one.withIdentifiedTraits(one.traitSlots()
                        .stream().filter(slot -> !kindOf(slot).equals(kind)).toList()))));
        boss.abilitySlots().stream().map(slot -> slot.ability().term()).distinct()
                .forEach(term -> parts.add(new Part("ability " + term, one -> one.withIdentifiedAbilities(one.abilitySlots()
                        .stream().filter(slot -> slot.ability().term() != term).toList()))));
        boss.fight().mechanics().forEach(mechanic -> parts.add(new Part("mechanic " + mechanic.getClass().getSimpleName(),
                one -> one.withMechanics(one.fight().mechanics().stream()
                        .filter(other -> !Objects.equals(other, mechanic)).toList()))));
        return parts;
    }

    private static String kindOf(IdentifiedTrait slot) {
        return slot.template().getClass().getSimpleName();
    }

    private static String limitOf(BossDefence searched, BossArena arena) {
        if (searched.posts().isEmpty()) {
            return "-";
        }
        return arena.left(searched).isPresent() ? PowerLimit.shown(arena.limit(searched)) : "not built";
    }

    /**
     * What is wrong with the fight of {@code arena} with a part taken away: a part others lean on cannot always go alone.
     * Only the load is tried, so a fault of the measuring itself still ends the run.
     */
    private static Optional<String> whyNotAlone(BossArena arena) {
        try {
            arena.survey(BossPower.standard().percent());
            return Optional.empty();
        } catch (GameStartupException broken) {
            return Optional.of(broken.getMessage());
        }
    }

    /** The searched limit, the panel's best and its team. */
    private static List<String> weighed(BossArena arena, BossDefence searched, List<GeneralPanel.Placed> panel) {
        GeneralPanel.Best best = GeneralPanel.best(arena, panel);
        return List.of(limitOf(searched, arena), PowerLimit.shown(best.limit()), best.team());
    }

    /** The defence the benchmark stored for {@code id}; none if it has not been benched. */
    private static BossDefence stored(String id, Map<Type, List<BossDefence.Loadout>> loadouts) {
        return new BossDefence(ReportPage.rows(BossBench.DEFENCES, BossBench.DEFENCE_HEADER).stream()
                .filter(row -> row.getFirst().equals(id) && row.get(1).equals("searched"))
                .map(row -> BossDefence.Post.parse(row.get(2), loadouts)).toList());
    }

    private static void store(String id, List<List<String>> rows) {
        List<List<String>> all = new ArrayList<>(ReportPage.rows(SHEET, HEADER).stream()
                .filter(row -> !row.getFirst().equals(id)).toList());
        all.addAll(rows);
        ReportPage.Table table = ReportPage.Table.of("What each part of a boss's fight is worth", HEADER, all)
                .noted(NOTE);
        ReportPage.store(SHEET, table);
        ReportPage.publish(SHEET, "Boss mechanics", "Each type boss's limit on the boss benchmark, whole and with one"
                + " part of its fight taken away.", List.of(table));
    }
}
