package td.balance;

import ch.qos.logback.classic.Level;
import ch.qos.logback.classic.Logger;
import org.slf4j.LoggerFactory;
import td.damage.DamageMix;
import td.enemy.Ability;
import td.enemy.ApplyEffectAction;
import td.enemy.EnemyCatalog;
import td.enemy.EnemyDefinition;
import td.enemy.LeaveZoneAction;
import td.enemy.Rank;
import td.enemy.RankedEnemy;
import td.enemy.RewindAction;
import td.enemy.ShoveAlliesAction;
import td.enemy.SpawnEnemiesAction;
import td.level.BuiltInLevelCatalog;
import td.level.LevelDefinition;
import td.path.Point;
import td.wave.PathDefinition;
import td.wave.WaveDefinition;
import td.wave.WaveScript;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.EnumMap;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.function.DoubleFunction;

/**
 * Weighs every enemy at every rank against the Walker of that rank, with no tower involved: how much of each kind of
 * answer ({@link PowerProbe}) it takes to let none of a group through a straight lane, as a multiple of what the same
 * group of Walkers takes. From that it reads each enemy's power blind (against a mix of every answer) and countered
 * (against its best answer), what it is worth beside Walkers, how much less it is held back, and the bounty that power
 * asks for. A tool run on demand, not a test: several minutes.
 * <p>
 * Usage: {@code EnemyPowerReport [--kinds walker,golem] [--ranks grunt,elite] [--fit golem=1.7,yeti=1.7]}. A full run
 * stores {@code enemy-power.tsv}, {@code enemy-baseline.tsv} and {@code enemies.html} in {@code target/balance/}. {@code --fit} prints, in place of the table, the health at which
 * each enemy named weighs the number given at the low ranks, and that times {@link #weightGrowthAt} above them.
 */
public final class EnemyPowerReport {

    static final String BASELINE = LevelKinds.PLAIN;
    /** The Walker is the weakest enemy of every rank: nothing else may weigh less blind. */
    private static final double BLIND_FLOOR = 1.0;
    /**
     * The kinds allowed under the floor: one fragile on purpose and paid as a prize for catching it, one a swarm member
     * a single probe hit kills whatever its numbers.
     */
    private static final Set<String> UNDER_THE_FLOOR = Set.of("courier", "mite");
    private static final double MIX_HEADROOM = 1.15;
    private static final long PAY_SEED = 1L;
    private static final DamageMix ALL_PHYSICAL = new DamageMix(1_000_000, 0);
    private static final DamageMix ALL_MAGIC = new DamageMix(0, 1_000_000);
    private static final double PURE_START = 32;
    private static final int ESCORT_SLOTS = 6;
    private static final double FIT_LEAST = 0.1;
    private static final double FIT_MOST = 10;
    private static final int FIT_STEPS = 9;
    static final LevelDefinition NO_CONTENT = PowerBench.lane(
            LevelDefinition.of("None", 1, 1, List.of(PathDefinition.of(
                    List.of(new Point(0, 0), new Point(1, 0)), List.of(new WaveDefinition("e"))))), "e");

    private EnemyPowerReport() {
    }

    public static void main(String[] args) {
        ((Logger) LoggerFactory.getLogger(org.slf4j.Logger.ROOT_LOGGER_NAME)).setLevel(Level.WARN);
        Set<String> onlyKinds = option(args, "--kinds");
        Set<String> onlyRanks = option(args, "--ranks");
        List<Rank> ranks = Arrays.stream(Rank.values())
                .filter(rank -> onlyRanks.isEmpty() || onlyRanks.contains(rank.name().toLowerCase(Locale.ROOT)))
                .toList();
        Map<Rank, Baseline> baselines = new EnumMap<>(Rank.class);
        ranks.parallelStream().map(Baseline::of).toList().forEach(baseline -> baselines.put(baseline.rank(), baseline));

        List<Subject> subjects = new ArrayList<>();
        Set<String> seen = new LinkedHashSet<>();
        List<LevelDefinition> contents = new ArrayList<>(List.of(NO_CONTENT));
        contents.addAll(new BuiltInLevelCatalog().levels());
        for (LevelDefinition content : contents) {
            EnemyCatalog catalog = catalogOf(content);
            for (String kind : LevelKinds.probedKinds(content)) {
                if (!seen.add(kind) || !onlyKinds.isEmpty() && !onlyKinds.contains(kind)) {
                    continue;
                }
                boolean unique = catalog.ranked(kind).isUnique();
                for (Rank rank : ranks) {
                    if (!unique || rank == Rank.BOSS) {
                        subjects.add(new Subject(content, kind, rank, unique));
                    }
                }
            }
        }
        Map<String, Double> targets = new LinkedHashMap<>();
        for (String target : option(args, "--fit")) {
            String[] parts = target.split("=");
            targets.put(parts[0], Double.parseDouble(parts[1]));
        }
        if (!targets.isEmpty()) {
            Map<String, List<String>> fitted = new LinkedHashMap<>();
            subjects.parallelStream().filter(subject -> targets.containsKey(subject.kind()))
                    .map(subject -> Map.entry(subject.kind(), subject.fitted(
                            targets.get(subject.kind()) * weightGrowthAt(subject.rank()), baselines.get(subject.rank()))))
                    .toList()
                    .forEach(entry -> fitted.computeIfAbsent(entry.getKey(), kind -> new ArrayList<>()).add(entry.getValue()));
            fitted.forEach((kind, healths) -> System.out.println(kind + ": " + String.join(", ", healths)));
            return;
        }
        List<EnemyPower> powers = subjects.parallelStream()
                .map(subject -> EnemyPower.of(subject, baselines.get(subject.rank())))
                .toList();

        List<List<String>> rows = new ArrayList<>();
        List<List<String>> walkers = new ArrayList<>();
        for (Rank rank : ranks) {
            Baseline baseline = baselines.get(rank);
            System.out.printf(Locale.ROOT, "%n== %s  (group of %d; the Walker takes shot %.0f, bolt %.0f, blast %.0f, burn %.0f"
                            + " damage a second, and %.2f of the mix)%n", rank, groupAt(rank),
                    baseline.pure().get(PowerProbe.SHOT), baseline.pure().get(PowerProbe.BOLT),
                    baseline.pure().get(PowerProbe.BLAST), baseline.pure().get(PowerProbe.BURN), baseline.mix());
            System.out.println(String.join(" ", EnemyPower.HEADER));
            walkers.add(List.of(rank.name().toLowerCase(Locale.ROOT), String.valueOf(groupAt(rank)),
                    ReportPage.number(baseline.pure().get(PowerProbe.SHOT)),
                    ReportPage.number(baseline.pure().get(PowerProbe.BOLT)),
                    ReportPage.number(baseline.pure().get(PowerProbe.BLAST)),
                    ReportPage.number(baseline.pure().get(PowerProbe.BURN)), ReportPage.number(baseline.mix())));
            for (EnemyPower power : powers) {
                if (power.subject().rank() == rank) {
                    System.out.println(String.join(" ", power.cells()));
                    rows.add(power.cells());
                }
            }
        }
        ReportPage.Table matrix = ReportPage.Table.of("Every enemy at every rank", EnemyPower.HEADER, rows).noted("""
                Each number is a multiple of the Walker of the same rank. shot, bolt, blast, burn: what it takes of one
                answer alone (a heavy physical hit, a heavy magic hit, small area hits, damage over time). seen: the shot
                while it is kept revealed. blind: what it takes of a balanced mix, its power when the player has not
                prepared. countered: its best answer. hardness: blind per health and walking time. company: what it adds
                among Walkers. unheld: how much less a chill holds it. oneType: how much more a one-type defence takes.
                fair: the bounty its power asks for.""")
                .heating("shot", "bolt", "blast", "burn", "seen", "blind", "hardness", "countered", "company", "unheld",
                        "oneType");
        ReportPage.Table unit = ReportPage.Table.of("The Walker, the unit",
                List.of("rank", "group", "shot", "bolt", "blast", "burn", "mix"), walkers).noted("""
                What a group of Walkers of each rank takes of each probe alone, in damage a second, and the share of the
                balanced mix that just holds it. An enemy's axis times this is its absolute figure.""");
        if (onlyKinds.isEmpty() && onlyRanks.isEmpty()) {
            ReportPage.store("enemy-power", matrix);
            ReportPage.store("enemy-baseline", unit);
            ReportPage.publish("enemies", "Enemy power", """
                    Stage 1 of the balance pipeline: every enemy weighed against a rig of probes, with no tower. No
                    enemy but the Courier and the Mite may weigh less than the Walker of its rank blind; there is no
                    ceiling. Click a
                    column to sort.""", List.of(matrix, unit));
        }
    }

    private static Set<String> option(String[] args, String name) {
        for (int i = 0; i + 1 < args.length; i++) {
            if (args[i].equals(name)) {
                return Set.of(args[i + 1].split(","));
            }
        }
        return Set.of();
    }

    private static EnemyCatalog catalogOf(LevelDefinition content) {
        EnemyCatalog catalog = EnemyCatalog.builtIn();
        content.customEnemies().forEach(catalog::register);
        content.customRankedEnemies().forEach(catalog::register);
        return catalog;
    }

    /** How many of an enemy walk together at {@code rank}: the higher ranks come few at a time. */
    static int groupAt(Rank rank) {
        return switch (rank) {
            case GRUNT, SOLDIER, VETERAN -> 6;
            case ELITE -> 3;
            case BOSS -> 1;
        };
    }

    /** How many times their first size a defence's hits have grown by the time {@code rank} walks in. */
    static float hitScaleAt(Rank rank) {
        return switch (rank) {
            case GRUNT -> 1f;
            case SOLDIER -> 1.1f;
            case VETERAN -> 1.25f;
            case ELITE -> 1.4f;
            case BOSS -> 1.5f;
        };
    }

    /**
     * How many times its weight at the low ranks {@code --fit} aims an enemy at {@code rank}: what makes it special
     * comes in from Elite, and a Boss's strengths are stronger still.
     */
    static double weightGrowthAt(Rank rank) {
        return switch (rank) {
            case GRUNT, SOLDIER, VETERAN -> 1.0;
            case ELITE -> 1.25;
            case BOSS -> 1.5;
        };
    }

    private static DoubleFunction<ProbeRig.Loadout> alone(PowerProbe probe, Rank rank) {
        return scale -> ProbeRig.Loadout.only(probe, scale).hitting(hitScaleAt(rank));
    }

    static String group(String kind, Rank rank) {
        int count = groupAt(rank);
        return WaveScript.underRank(rank, count == 1 ? kind : "column " + count + " " + kind);
    }

    /** Half the group of Walkers, the enemy, and the rest of the Walkers: the enemy in company. */
    private static String escorted(String kind, Rank rank) {
        return WaveScript.underRank(rank, "3 " + BASELINE + " " + kind + " " + (ESCORT_SLOTS - 4) + " " + BASELINE);
    }

    /** An enemy at a rank, and the level whose content it comes from. */
    record Subject(LevelDefinition content, String kind, Rank rank, boolean unique) {

        EnemyDefinition definition() {
            return catalogOf(this.content).get(this.kind, this.rank);
        }

        /** This enemy with {@code factor} times its health, as an enemy of its own in the same content. */
        Subject scaled(double factor) {
            String id = this.kind + "Scaled";
            RankedEnemy scaled = catalogOf(this.content).ranked(this.kind).cloneAs(id, definition -> definition
                    .withHealthAndPrice((int) Math.round(definition.baseHealth() * factor), definition.price()));
            List<RankedEnemy> ladders = new ArrayList<>(this.content.customRankedEnemies());
            ladders.add(scaled);
            return new Subject(this.content.withCustomRankedEnemies(ladders), id, this.rank, this.unique);
        }

        /** Whether what it does is done to the allies around it, so that a group of its own kind says little. */
        boolean supports() {
            EnemyDefinition definition = this.definition();
            return definition.supportAura().isPresent() || definition.abilities().stream()
                    .anyMatch(ability -> switch (ability.action()) {
                        case ShoveAlliesAction ignored -> true;
                        case ApplyEffectAction ignored -> false;
                        case SpawnEnemiesAction ignored -> false;
                        case LeaveZoneAction ignored -> false;
                        case RewindAction ignored -> false;
                    });
        }

        /**
         * What it takes of the mix as a multiple of the Walker: a group of its own kind, or for an enemy that
         * {@link #supports} the Walkers it walks among, counted as if it alone made the whole difference to them.
         */
        double blind(Baseline baseline) {
            if (this.supports()) {
                return ESCORT_SLOTS * this.company(baseline) - (ESCORT_SLOTS - 1);
            }
            LevelDefinition lane = PowerBench.lane(this.content, group(this.kind, this.rank));
            return PowerBench.threshold(lane, baseline.mixAt(), 1, DamageMix.none()) / baseline.mix();
        }

        /** What five Walkers and it take of the mix, against six Walkers. */
        double company(Baseline baseline) {
            return PowerBench.threshold(PowerBench.lane(this.content, escorted(this.kind, this.rank)),
                    baseline.mixAt(), 1, DamageMix.none()) / baseline.company();
        }

        /** The health at which its blind power is {@code target}, and what it has now. */
        String fitted(double target, Baseline baseline) {
            double low = FIT_LEAST;
            double high = FIT_MOST;
            for (int step = 0; step < FIT_STEPS; step++) {
                double middle = Math.sqrt(low * high);
                if (this.scaled(middle).blind(baseline) < target) {
                    low = middle;
                } else {
                    high = middle;
                }
            }
            double factor = Math.sqrt(low * high);
            return String.format(Locale.ROOT, "%d (%s %.2f, has %d)", Math.round(this.definition().baseHealth() * factor),
                    this.rank.name().toLowerCase(Locale.ROOT), target, this.definition().baseHealth());
        }
    }

    /**
     * What the Walker takes at a rank: the measure every other enemy of that rank is divided by.
     *
     * @param pure    each probe alone, in damage a second
     * @param mix     the scale of {@link #mixAt} it takes
     * @param company what six Walkers a slot apart take of the mix
     * @param held    how many times as long it walks the lane held back as free
     */
    record Baseline(Rank rank, Map<PowerProbe, Double> pure, double mix, double company, double held) {

        static Baseline of(Rank rank) {
            LevelDefinition lane = PowerBench.lane(NO_CONTENT, group(BASELINE, rank));
            Map<PowerProbe, Double> pure = new EnumMap<>(PowerProbe.class);
            for (PowerProbe probe : PowerProbe.values()) {
                pure.put(probe, PowerBench.threshold(lane, alone(probe, rank), PURE_START,
                        DamageMix.none()));
            }
            Baseline unmixed = new Baseline(rank, pure, 1, 1, 1);
            double mix = PowerBench.threshold(lane, unmixed.mixAt(), 1, DamageMix.none());
            double company = PowerBench.threshold(PowerBench.lane(NO_CONTENT, WaveScript.underRank(rank, ESCORT_SLOTS + " " + BASELINE)),
                    unmixed.mixAt(), 1, DamageMix.none());
            return new Baseline(rank, pure, mix, company, heldFactor(NO_CONTENT, BASELINE, rank));
        }

        /**
         * A quarter of what the Walker takes of each probe, with a chill on everything, times the scale: at a scale
         * near one it just holds the Walkers.
         */
        DoubleFunction<ProbeRig.Loadout> mixAt() {
            ProbeRig.Loadout unit = ProbeRig.Loadout.none().holding(ProbeRig.Hold.CHILL)
                    .hitting(hitScaleAt(this.rank));
            for (PowerProbe probe : PowerProbe.values()) {
                unit = unit.with(probe, this.pure.get(probe) / PowerProbe.values().length);
            }
            ProbeRig.Loadout mix = unit;
            return mix::scaledBy;
        }
    }

    /** How many times as long one {@code kind} walks the lane under a chill and a freeze now and then as free. */
    private static double heldFactor(LevelDefinition content, String kind, Rank rank) {
        LevelDefinition lane = PowerBench.lane(content, WaveScript.underRank(rank, kind));
        PowerBench.Outcome free = PowerBench.run(lane, ProbeRig.Loadout.none(), DamageMix.none(), PAY_SEED);
        PowerBench.Outcome held = PowerBench.run(lane,
                ProbeRig.Loadout.none().holding(ProbeRig.Hold.CHILL_AND_FREEZE), DamageMix.none(), PAY_SEED);
        return free.leaked() && held.leaked() ? (double) held.ticks() / free.ticks() : Double.NaN;
    }

    /**
     * One enemy at one rank, as multiples of the Walker of that rank.
     *
     * @param axes      what it takes of each probe alone
     * @param seen      what it takes of the shot while something keeps it revealed
     * @param blind     what it takes of the mix, as {@link Subject#blind} counts it
     * @param countered the least of its axes and {@code seen}: what its best answer takes
     * @param company   what five Walkers and it take of the mix, against six Walkers
     * @param unheld    how much less a chill and a freeze hold it back: above 1 it shrugs them off
     * @param oneType   how many times as much a defence of one damage type takes once the level has dealt only that
     * @param spawnPay  what its spawns paid per enemy when the mix killed everything
     */
    record EnemyPower(Subject subject, Map<PowerProbe, Double> axes, double seen, double blind, double countered, double company,
                      double unheld, double oneType, double spawnPay, int walkerBounty) {

        static EnemyPower of(Subject subject, Baseline baseline) {
            Rank rank = subject.rank();
            String kind = subject.kind();
            LevelDefinition lane = PowerBench.lane(subject.content(), group(kind, rank));
            Map<PowerProbe, Double> axes = new EnumMap<>(PowerProbe.class);
            Map<PowerProbe, Double> raw = new EnumMap<>(PowerProbe.class);
            for (PowerProbe probe : PowerProbe.values()) {
                raw.put(probe, PowerBench.threshold(lane, alone(probe, rank), PURE_START,
                        DamageMix.none()));
                axes.put(probe, raw.get(probe) / baseline.pure().get(probe));
            }
            double seen = PowerBench.threshold(lane,
                    scale -> alone(PowerProbe.SHOT, rank).apply(scale).revealing(), PURE_START, DamageMix.none())
                    / baseline.pure().get(PowerProbe.SHOT);
            double mix = PowerBench.threshold(lane, baseline.mixAt(), 1, DamageMix.none());
            double company = subject.company(baseline);
            double blind = subject.supports() ? ESCORT_SLOTS * company - (ESCORT_SLOTS - 1) : mix / baseline.mix();
            double oneType = 1;
            EnemyDefinition definition = subject.definition();
            if (!definition.traitsFor(ALL_PHYSICAL).equals(definition.traitsFor(DamageMix.none()))
                    || !definition.traitsFor(ALL_MAGIC).equals(definition.traitsFor(DamageMix.none()))) {
                double physical = PowerBench.threshold(lane, alone(PowerProbe.SHOT, rank),
                        PURE_START, ALL_PHYSICAL) / raw.get(PowerProbe.SHOT);
                double magic = PowerBench.threshold(lane, alone(PowerProbe.BOLT, rank),
                        PURE_START, ALL_MAGIC) / raw.get(PowerProbe.BOLT);
                oneType = Math.max(physical, magic);
            }
            int count = groupAt(rank);
            double paid = Double.isInfinite(mix) ? Double.NaN : PowerBench.run(lane,
                    baseline.mixAt().apply(mix * MIX_HEADROOM), DamageMix.none(), PAY_SEED).credits() / (double) count;
            int walkerBounty = EnemyCatalog.builtIn().get(BASELINE, rank).price();
            return new EnemyPower(subject, axes, seen, blind,
                    Math.min(seen, axes.values().stream().mapToDouble(Double::doubleValue).min().orElseThrow()),
                    company, baseline.held() / heldFactor(subject.content(), kind, rank), oneType,
                    paid - definition.price(), walkerBounty);
        }

        /** The bounty its blind power asks for, its spawns' pay taken off. */
        double fairBounty() {
            double spawns = Double.isNaN(this.spawnPay) ? 0 : Math.max(0, this.spawnPay);
            return Math.max(0, this.walkerBounty * this.blind - spawns);
        }

        /**
         * Its blind power over what its health and pace alone would make it: what its defences, abilities and spawns
         * multiply it by.
         */
        double hardness() {
            EnemyDefinition walker = EnemyCatalog.builtIn().get(BASELINE, this.subject.rank());
            EnemyDefinition own = this.subject.definition();
            double bulk = (own.baseHealth() / (double) walker.baseHealth()) * (walker.baseSpeed() / own.baseSpeed());
            return this.blind / bulk;
        }

        String verdict() {
            if (this.subject.unique() || this.subject.rank() == Rank.BOSS) {
                return "estimate";
            }
            if (this.blind >= BLIND_FLOOR) {
                return "ok";
            }
            return UNDER_THE_FLOOR.contains(this.subject.kind()) ? "ok: under the floor by design" : "BREACH: under the Walker";
        }

        private String notes() {
            List<String> notes = new ArrayList<>();
            EnemyDefinition definition = this.subject.definition();
            if (this.subject.supports()) {
                notes.add("supports: weighed among Walkers");
            }
            if (definition.disruption().isPresent()) {
                notes.add("weakens towers");
            }
            Set<String> does = new LinkedHashSet<>(notes);
            for (Ability ability : definition.abilities()) {
                switch (ability.action()) {
                    case LeaveZoneAction ignored -> does.add("leaves ground");
                    case SpawnEnemiesAction ignored -> does.add("spawns");
                    case ApplyEffectAction ignored -> {
                    }
                    case ShoveAlliesAction ignored -> {
                    }
                    case RewindAction ignored -> {
                    }
                }
            }
            return String.join(", ", does);
        }

        static final List<String> HEADER = List.of("rank", "kind", "health", "speed", "shot", "bolt", "blast", "burn",
                "seen", "blind", "hardness", "countered", "company", "unheld", "oneType", "bounty", "fair", "verdict",
                "notes");

        List<String> cells() {
            EnemyDefinition definition = this.subject.definition();
            return List.of(
                    this.subject.rank().name().toLowerCase(Locale.ROOT),
                    this.subject.kind(),
                    String.valueOf(definition.baseHealth()),
                    number(definition.baseSpeed()),
                    number(this.axes.get(PowerProbe.SHOT)),
                    number(this.axes.get(PowerProbe.BOLT)),
                    number(this.axes.get(PowerProbe.BLAST)),
                    number(this.axes.get(PowerProbe.BURN)),
                    number(this.seen),
                    number(this.blind),
                    number(this.hardness()),
                    number(this.countered),
                    number(this.company),
                    number(this.unheld),
                    number(this.oneType),
                    String.valueOf(definition.price()),
                    number(this.fairBounty()),
                    this.verdict(),
                    this.notes());
        }

        private static String number(double value) {
            if (Double.isNaN(value)) {
                return "-";
            }
            return Double.isInfinite(value) ? "immune" : String.format(Locale.ROOT, "%.2f", value);
        }
    }
}
