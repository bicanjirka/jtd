package td.balance;

import td.damage.DamageMix;
import td.enemy.ApplyEffectAction;
import td.enemy.BirthAction;
import td.enemy.BoundTarget;
import td.enemy.CleanseAction;
import td.enemy.EnemyCatalog;
import td.enemy.EnemyDefinition;
import td.enemy.FellCalledAction;
import td.enemy.FreezeNearAction;
import td.enemy.LeaveZoneAction;
import td.enemy.MechanicAction;
import td.enemy.RadiusTarget;
import td.enemy.Rank;
import td.enemy.RankedEnemy;
import td.enemy.RewindAction;
import td.enemy.SelfTarget;
import td.enemy.ShoveAlliesAction;
import td.enemy.TurnBackTimeAction;
import td.level.BuiltInLevelCatalog;
import td.level.LevelDefinition;
import td.path.Point;
import td.wave.PathDefinition;
import td.wave.RoundDefinition;
import td.wave.WaveScript;

import java.util.ArrayList;
import java.util.EnumMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.function.DoubleFunction;

/**
 * Weighs an enemy at a rank against the Walker of that rank, with no tower involved: how much of each kind of answer
 * ({@link PowerProbe}) it takes to let none of a group through a straight lane, as a multiple of what the same group
 * of Walkers takes.
 */
final class EnemyMeter {

    static final String BASELINE = LevelKinds.PLAIN;
    static final LevelDefinition NO_CONTENT = PowerBench.lane(
            LevelDefinition.of("None", 1, 1, List.of(PathDefinition.of(
                    List.of(new Point(0, 0), new Point(1, 0)))), List.of(RoundDefinition.of("e"))), "e");
    private static final double MIX_HEADROOM = 1.15;
    private static final long PAY_SEED = 1L;
    private static final DamageMix ALL_PHYSICAL = new DamageMix(1_000_000, 0);
    private static final DamageMix ALL_MAGIC = new DamageMix(0, 1_000_000);
    private static final double PURE_START = 32;
    private static final int ESCORT_SLOTS = 6;
    private static final double FIT_LEAST = 0.1;
    private static final double FIT_MOST = 10;
    private static final int FIT_STEPS = 9;

    private EnemyMeter() {
    }

    /**
     * Every enemy of the built-in levels' content at each of {@code ranks} its ladder has, a unique one at Boss only,
     * each kind once:
     * those of {@code kinds}, or every kind when it is empty.
     */
    static List<Subject> subjects(Set<String> kinds, List<Rank> ranks) {
        List<Subject> subjects = new ArrayList<>();
        Set<String> seen = new LinkedHashSet<>();
        List<LevelDefinition> contents = new ArrayList<>(List.of(NO_CONTENT));
        contents.addAll(new BuiltInLevelCatalog().levels());
        for (LevelDefinition content : contents) {
            EnemyCatalog catalog = catalogOf(content);
            for (String kind : LevelKinds.probedKinds(content)) {
                if (!seen.add(kind) || !kinds.isEmpty() && !kinds.contains(kind)) {
                    continue;
                }
                RankedEnemy enemy = catalog.ranked(kind);
                for (Rank rank : ranks) {
                    if (enemy.effectiveRank(rank) == rank) {
                        subjects.add(new Subject(content, kind, rank, enemy.isUnique()));
                    }
                }
            }
        }
        return subjects;
    }

    /** The Walker's measure at each of {@code ranks}, measured in parallel. */
    static Map<Rank, Baseline> baselines(List<Rank> ranks) {
        Map<Rank, Baseline> baselines = new EnumMap<>(Rank.class);
        ranks.parallelStream().map(Baseline::of).toList().forEach(baseline -> baselines.put(baseline.rank(), baseline));
        return baselines;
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
            case CHAMPION, BOSS -> 1;
        };
    }

    /** How many times their first size a defence's hits have grown by the time {@code rank} walks in. */
    static float hitScaleAt(Rank rank) {
        return switch (rank) {
            case GRUNT -> 1f;
            case SOLDIER -> 1.1f;
            case VETERAN -> 1.25f;
            case ELITE -> 1.4f;
            case CHAMPION, BOSS -> 1.5f;
        };
    }

    /**
     * How many times its weight at the low ranks {@code --fit} aims an enemy at {@code rank}: what makes it special
     * comes in from Elite, and a Champion's strengths are stronger still.
     */
    static double weightGrowthAt(Rank rank) {
        return switch (rank) {
            case GRUNT, SOLDIER, VETERAN -> 1.0;
            case ELITE -> 1.25;
            case CHAMPION, BOSS -> 1.5;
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
        return walkers(3, rank) + " " + WaveScript.underRank(rank, kind) + " " + walkers(ESCORT_SLOTS - 4, rank);
    }

    private static String walkers(int count, Rank rank) {
        return WaveScript.underRank(walkerRank(rank), count + " " + BASELINE);
    }

    /** The rank of the Walker that measures enemies of {@code rank}: a Champion for a Boss too, as its Boss is an event of its own. */
    private static Rank walkerRank(Rank rank) {
        return rank == Rank.BOSS ? Rank.CHAMPION : rank;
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

        /** Whether any of what it does is done to the allies around it, so that a group of its own kind may say little. */
        boolean supports() {
            EnemyDefinition definition = this.definition();
            return definition.supportAura().isPresent() || definition.abilities().stream()
                    .anyMatch(ability -> switch (ability.action()) {
                        case ShoveAlliesAction ignored -> true;
                        case FreezeNearAction ignored -> false;
                        case ApplyEffectAction ignored -> false;
                        case BirthAction _, FellCalledAction _, MechanicAction _ -> false;
                        case LeaveZoneAction ignored -> false;
                        case RewindAction _, TurnBackTimeAction _ -> false;
                        case CleanseAction cleanse -> switch (cleanse.target()) {
                            case RadiusTarget ignored -> true;
                            case SelfTarget _, BoundTarget _ -> false;
                        };
                    });
        }

        /**
         * What it takes of the mix as a multiple of the Walker: a group of its own kind, or for an enemy that
         * {@link #supports} the Walkers it walks among, counted as if it alone made the whole difference to them, when
         * that is more: one that also stands for itself is weighed by what it does best.
         */
        double blind(Baseline baseline) {
            LevelDefinition lane = PowerBench.lane(this.content, group(this.kind, this.rank));
            double group = PowerBench.threshold(lane, baseline.mixAt(), 1, DamageMix.none()) / baseline.mix();
            return this.blind(group, this.company(baseline));
        }

        /** {@link #blind(Baseline)} of one whose own group takes {@code group}, and that in company makes {@code company}. */
        private double blind(double group, double company) {
            return this.supports() ? Math.max(group, ESCORT_SLOTS * company - (ESCORT_SLOTS - 1)) : group;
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
            LevelDefinition lane = PowerBench.lane(NO_CONTENT, group(BASELINE, walkerRank(rank)));
            Map<PowerProbe, Double> pure = new EnumMap<>(PowerProbe.class);
            for (PowerProbe probe : PowerProbe.values()) {
                pure.put(probe, PowerBench.threshold(lane, alone(probe, rank), PURE_START,
                        DamageMix.none()));
            }
            Baseline unmixed = new Baseline(rank, pure, 1, 1, 1);
            double mix = PowerBench.threshold(lane, unmixed.mixAt(), 1, DamageMix.none());
            double company = PowerBench.threshold(PowerBench.lane(NO_CONTENT, walkers(ESCORT_SLOTS, rank)),
                    unmixed.mixAt(), 1, DamageMix.none());
            return new Baseline(rank, pure, mix, company, heldFactor(NO_CONTENT, BASELINE, walkerRank(rank)));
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
            double blind = subject.blind(mix / baseline.mix(), company);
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
            int walkerBounty = EnemyCatalog.builtIn().get(BASELINE, walkerRank(rank)).price();
            return new EnemyPower(subject, axes, seen, blind,
                    Math.min(seen, axes.values().stream().mapToDouble(Double::doubleValue).min().orElseThrow()),
                    company, baseline.held() / heldFactor(subject.content(), kind, rank), oneType,
                    paid - definition.price(), walkerBounty);
        }

        /**
         * Its blind power over what its health and pace alone would make it: what its defences, abilities and spawns
         * multiply it by.
         */
        double hardness() {
            EnemyDefinition walker = EnemyCatalog.builtIn().get(BASELINE, walkerRank(this.subject.rank()));
            EnemyDefinition own = this.subject.definition();
            double bulk = (own.baseHealth() / (double) walker.baseHealth()) * (walker.baseSpeed() / own.baseSpeed());
            return this.blind / bulk;
        }
    }
}
