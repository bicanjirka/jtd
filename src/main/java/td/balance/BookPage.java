package td.balance;

import td.damage.DamageUnits;
import td.enemy.Affix;
import td.enemy.AffixTier;
import td.enemy.AuraAffix;
import td.enemy.EnemyCatalog;
import td.enemy.EnemyDefinition;
import td.enemy.KindAffix;
import td.enemy.ProofAffix;
import td.enemy.Rank;
import td.enemy.RankedEnemy;
import td.enemy.StatAffix;
import td.enemy.TrickAffix;
import td.level.BuiltInLevelCatalog;
import td.level.LevelDefinition;
import td.stat.EnemyStat;
import td.tower.TowerFactory;
import td.tower.upgrade.UpgradeCluster;
import td.tower.upgrade.UpgradeNode;
import td.tower.upgrade.UpgradeTree;

import java.io.IOException;
import java.io.InputStream;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/**
 * The balance book: one page of everything the pipeline stored and everything the content defines, drawn as charts
 * and tables a person reads, where the stages' own pages are the sheets. It measures and judges nothing; every figure
 * is a stored sheet's or a definition's, embedded as data the page draws itself, so it opens from disk.
 */
public final class BookPage {

    /** The page's name in {@code target/balance/}. */
    public static final String PAGE = "book";
    private static final String TEMPLATE = "book.html";
    private static final String DATA_MARK = "\"__DATA__\"";
    private static final List<String> SHEETS = List.of(EnemyPowerReport.SHEET, TowerReport.STAGE_SHEET,
            TowerReport.PRICE_SHEET, TowerRounds.SHEET, TowerBench.TEAM_SHEET, WavePowerReport.SHEET, PlayCheck.SHEET,
            PlayCheck.ROUND_SHEET);

    private BookPage() {
    }

    /** Every enemy id the content defines, the built-in ones first, then each level's own. */
    public static List<Subject> enemies() {
        List<Subject> subjects = new ArrayList<>();
        EnemyCatalog builtIn = EnemyCatalog.builtIn();
        builtIn.ids().forEach(id -> subjects.add(new Subject(id, "", builtIn)));
        for (LevelDefinition level : new BuiltInLevelCatalog().levels()) {
            EnemyCatalog catalog = EnemyCatalog.builtIn();
            level.customEnemies().forEach(catalog::register);
            level.customRankedEnemies().forEach(catalog::register);
            catalog.ids().stream().filter(id -> !builtIn.contains(id))
                    .forEach(id -> subjects.add(new Subject(id, level.name(), catalog)));
        }
        return subjects;
    }

    /**
     * One enemy the book lists.
     *
     * @param level   the level that defines it, empty for a built-in one
     * @param catalog a catalog that holds it
     */
    public record Subject(String id, String level, EnemyCatalog catalog) {

        /** The rank it is pictured at: Veteran, or its only rank. */
        public Rank pictured() {
            return this.catalog.ranked(this.id).effectiveRank(Rank.VETERAN);
        }
    }

    /**
     * Writes the book from the stored sheets, the content and {@code pictures}: an image, as a data address, for each
     * enemy id and for each tower type at each tier ({@code SNIPER:2}).
     */
    public static void publish(Map<String, String> pictures) {
        Map<String, String> sheets = new LinkedHashMap<>();
        for (String sheet : SHEETS) {
            if (Files.exists(ReportPage.FOLDER.resolve(sheet + ".tsv"))) {
                sheets.put(sheet, Json.table(ReportPage.load(sheet)));
            }
        }
        Map<String, String> data = new LinkedHashMap<>();
        data.put("sheets", Json.object(sheets));
        data.put("enemies", Json.list(enemies().stream().map(BookPage::enemy).toList()));
        data.put("towers", Json.list(Arrays.stream(TowerFactory.Type.values()).map(BookPage::tower).toList()));
        data.put("levels", Json.list(new BuiltInLevelCatalog().levels().stream().map(BookPage::level).toList()));
        data.put("affixes", Json.list(Affix.all().stream().map(BookPage::affix).toList()));
        data.put("weights", Json.object(weights()));
        data.put("copyGrowth", Json.number(TowerFactory.Type.COPY_PRICE_GROWTH));
        Map<String, String> drawn = new LinkedHashMap<>();
        pictures.forEach((key, picture) -> drawn.put(key, Json.text(picture)));
        data.put("pictures", Json.object(drawn));
        ReportPage.page(PAGE, template().replace(DATA_MARK, Json.object(data)));
        ReportPage.say("Stored in " + ReportPage.FOLDER + ": " + PAGE + ".html");
    }

    private static String enemy(Subject subject) {
        RankedEnemy ladder = subject.catalog().ranked(subject.id());
        List<String> ranks = new ArrayList<>();
        for (Rank rank : Rank.values()) {
            if (ladder.effectiveRank(rank) != rank) {
                continue;
            }
            EnemyDefinition definition = subject.catalog().get(subject.id(), rank);
            Map<String, String> stats = new LinkedHashMap<>();
            for (EnemyStat stat : EnemyStat.values()) {
                if (stat != EnemyStat.MOVE_SPEED && definition.baseStats().isSet(stat)) {
                    stats.put(stat.title(), Json.number(shown(stat, definition.baseStats().value(stat))));
                }
            }
            Map<String, String> fields = new LinkedHashMap<>();
            fields.put("rank", Json.text(rank.name()));
            fields.put("health", Json.number(definition.baseHealth()));
            fields.put("bounty", Json.number(definition.price()));
            fields.put("speed", Json.number(definition.baseSpeed()));
            fields.put("traits", Json.number(definition.traitSlots().size()));
            fields.put("abilities", Json.number(definition.abilitySlots().size()));
            fields.put("text", Json.text(definition.description()));
            fields.put("stats", Json.object(stats));
            ranks.add(Json.object(fields));
        }
        Map<String, String> fields = new LinkedHashMap<>();
        fields.put("id", Json.text(subject.id()));
        fields.put("name", Json.text(subject.catalog().get(subject.id(), subject.pictured()).displayName()));
        fields.put("level", Json.text(subject.level()));
        fields.put("ranks", Json.list(ranks));
        return Json.object(fields);
    }

    /** {@code value} of {@code stat} in the points a player reads. */
    private static double shown(EnemyStat stat, float value) {
        return switch (stat) {
            case PLATING, INSULATION, REGENERATION -> DamageUnits.inPoints(value);
            case ARMOR, MAGIC_RESIST, MOVE_SPEED, PHYSICAL_DAMAGE_TAKEN, MAGIC_DAMAGE_TAKEN, RESILIENCE, AGILITY,
                 PERIODIC_DAMAGE_TAKEN, SPIRIT, TENACITY, STEALTH, CAST_SPEED -> value;
        };
    }

    private static String tower(TowerFactory.Type type) {
        UpgradeTree tree = BenchLane.treeOf(type);
        List<String> nodes = new ArrayList<>();
        for (UpgradeNode node : tree.nodes()) {
            Map<String, String> fields = new LinkedHashMap<>();
            fields.put("id", Json.text(node.id()));
            fields.put("name", Json.text(node.displayName()));
            fields.put("price", Json.number(node.price()));
            fields.put("tier", Json.number(node.tier()));
            fields.put("cluster", Json.text(tree.clusterOf(node).map(UpgradeCluster::name).orElse("")));
            fields.put("granted", String.valueOf(tree.isGranted(node)));
            nodes.add(Json.object(fields));
        }
        Map<String, String> fields = new LinkedHashMap<>();
        fields.put("type", Json.text(type.name()));
        fields.put("name", Json.text(type.displayName()));
        fields.put("price", Json.number(type.price));
        fields.put("judged", String.valueOf(TowerSheet.isRival(type.name())));
        fields.put("gates", Json.list(tree.tiers().stream().map(tier -> Json.number(tier.xp())).toList()));
        fields.put("nodes", Json.list(nodes));
        return Json.object(fields);
    }

    private static String level(LevelDefinition level) {
        Map<String, String> fields = new LinkedHashMap<>();
        fields.put("name", Json.text(level.name()));
        fields.put("credits", Json.number(level.startingCredits()));
        fields.put("lives", Json.number(level.startingLives()));
        fields.put("lanes", Json.number(level.paths().size()));
        fields.put("rounds", Json.number(level.paths().getFirst().waves().size()));
        return Json.object(fields);
    }

    private static String affix(Affix affix) {
        Map<String, String> fields = new LinkedHashMap<>();
        fields.put("word", Json.text(affix.word()));
        fields.put("name", Json.text(affix.title()));
        fields.put("family", Json.text(affix.family().name().toLowerCase(Locale.ROOT)));
        fields.put("text", Json.text(affix.describe().plain()));
        fields.put("tiers", Json.texts(switch (affix) {
            case StatAffix tiered -> Arrays.stream(AffixTier.values()).map(tier -> tiered.describe(tier).plain()).toList();
            case AuraAffix _, TrickAffix _, ProofAffix _, KindAffix _ -> List.<String>of();
        }));
        return Json.object(fields);
    }

    /** How much of a mixed wave each scenario teams fight stands for. */
    private static Map<String, String> weights() {
        Map<String, String> weights = new LinkedHashMap<>();
        BenchScenarios.teamed(BenchScenarios.all())
                .forEach(scenario -> weights.put(scenario.name(), Json.number(TowerSheet.weightOf(scenario.name()))));
        return weights;
    }

    private static String template() {
        try (InputStream stream = BookPage.class.getResourceAsStream(TEMPLATE)) {
            if (stream == null) {
                throw new IllegalStateException("No " + TEMPLATE + " beside " + BookPage.class.getName());
            }
            return new String(stream.readAllBytes(), StandardCharsets.UTF_8);
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }
}
