package td.balance;

import td.balance.BossArena.Trial;
import td.balance.BossDefence.Loadout;
import td.balance.BossDefence.Post;
import td.enemy.BossPower;
import td.path.Point;
import td.tower.TowerFactory;
import td.util.RandomSource;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.EnumMap;
import java.util.EnumSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.stream.IntStream;

/**
 * The best defence of the boss benchmark a search finds, as a player who knows the boss builds it: which kinds of tower,
 * on which cells, owning which nodes. It starts from teams placed where each kind covers most of the lane, then tries one
 * change at a time (a tower's nodes, its kind, its cell, one tower fewer or one more) and keeps what helps. Moves are
 * tried in an order drawn from a fixed seed, a batch at a time, so a run gives the same answer however many cores it has.
 */
final class DefenceSearch {

    /** The cells each kind may stand on: those that put the most lane in its reach. */
    private static final int CELLS_PER_KIND = 12;
    /** How far up or down a tower's loadouts, by price, one change goes. */
    private static final int LOADOUT_STEPS = 2;
    private static final int BATCH = 8;
    private static final long ORDER_SEED = 17L;

    private final BossArena arena;
    private final Set<TowerFactory.Type> kinds;
    private final Map<TowerFactory.Type, List<Loadout>> loadouts;
    private final Map<TowerFactory.Type, List<Point>> cells;

    /** @param loadouts each kind's whole loadouts, the cheapest first */
    DefenceSearch(BossArena arena, Set<TowerFactory.Type> kinds, Map<TowerFactory.Type, List<Loadout>> loadouts) {
        this.arena = arena;
        this.kinds = EnumSet.copyOf(kinds);
        this.loadouts = loadouts;
        BoardSurvey survey = arena.survey(BossPower.standard().percent());
        Map<TowerFactory.Type, List<Point>> best = new EnumMap<>(TowerFactory.Type.class);
        for (TowerFactory.Type kind : kinds) {
            best.put(kind, survey.buildable().stream()
                    .sorted(Comparator.comparingDouble((Point cell) -> survey.coverage(kind, cell)).reversed())
                    .limit(CELLS_PER_KIND).toList());
        }
        this.cells = best;
    }

    /** A defence and how it did. */
    record Found(BossDefence defence, Trial trial) {
    }

    /**
     * Every whole loadout of {@code type}, read off the bench's builds: the bare tower, every tier bought whole and every
     * named strategy, the cheapest first.
     */
    static List<Loadout> loadoutsOf(TowerFactory.Type type) {
        return BenchBuilds.of(type).stream()
                .filter(build -> Set.of(BenchBuilds.BARE, BenchBuilds.FULL, BenchBuilds.STRATEGY).contains(build.role()))
                .map(build -> new Loadout(build.owned(), build.cost())).distinct()
                .sorted(Comparator.comparingInt(Loadout::cost)).toList();
    }

    /** The best of {@code teams}, each placed by {@link #placed}, against the boss at {@code power}. */
    Found start(List<List<TowerFactory.Type>> teams, int power) {
        return teams.stream().map(this::placed).map(defence -> new Found(defence, this.arena.trial(defence, power)))
                .reduce((a, b) -> b.trial().beats(a.trial()) ? b : a).orElseThrow();
    }

    /**
     * {@code team} with the purse shared out: each member on the free cell that puts most lane in its reach, with the
     * dearest loadout its share buys; then what is left goes to dearer loadouts, then to more towers of the team.
     */
    BossDefence placed(List<TowerFactory.Type> team) {
        int share = this.arena.credits() / team.size();
        BossDefence defence = BossDefence.none();
        for (TowerFactory.Type kind : team) {
            BossDefence before = defence;
            defence = this.freeCell(kind, before).flatMap(cell -> this.dearestThatFits(before, kind, cell, share))
                    .orElse(before);
        }
        for (int i = 0; i < defence.posts().size(); i++) {
            Post post = defence.posts().get(i);
            int index = i;
            BossDefence before = defence;
            defence = this.dearestThatFits(before.without(index), post.type(), post.cell(), Integer.MAX_VALUE)
                    .map(fitted -> before.replacing(index, fitted.posts().getLast())).orElse(before);
        }
        BossDefence filled = defence;
        BossDefence grown = this.withOneMoreOfEach(team, filled);
        while (grown.posts().size() > filled.posts().size()) {
            filled = grown;
            grown = this.withOneMoreOfEach(team, filled);
        }
        return filled;
    }

    /** {@code defence} with one more tower of each kind of {@code team} the purse and the cells still take. */
    private BossDefence withOneMoreOfEach(List<TowerFactory.Type> team, BossDefence defence) {
        BossDefence grown = defence;
        for (TowerFactory.Type kind : team) {
            BossDefence before = grown;
            grown = this.freeCell(kind, before).flatMap(cell -> this.dearestThatFits(before, kind, cell, Integer.MAX_VALUE))
                    .orElse(before);
        }
        return grown;
    }

    /** {@code defence} with {@code kind} on {@code cell}, owning the dearest loadout under {@code most} the purse covers. */
    private Optional<BossDefence> dearestThatFits(BossDefence defence, TowerFactory.Type kind, Point cell, int most) {
        return this.loadouts.get(kind).reversed().stream().filter(loadout -> loadout.cost() <= most)
                .map(loadout -> defence.plus(new Post(kind, cell, loadout)))
                .filter(more -> this.arena.left(more).isPresent()).findFirst();
    }

    private Optional<Point> freeCell(TowerFactory.Type kind, BossDefence defence) {
        return this.cells.get(kind).stream().filter(cell -> !defence.occupies(cell)).findFirst();
    }

    /**
     * Climbs from {@code from} against the boss at {@code power}: tries every change in a drawn order, a batch at a time,
     * takes the best of a batch that beats where it stands, and stops once no change helps or {@code trials} defences
     * have been played.
     */
    Found climb(Found from, int power, int trials) {
        RandomSource order = RandomSource.seeded(ORDER_SEED);
        Found at = from;
        int played = 0;
        boolean better = true;
        while (better && played < trials) {
            better = false;
            List<BossDefence> moves = this.shuffled(this.changesOf(at.defence()), order);
            for (int start = 0; start < moves.size() && played < trials && !better; start += BATCH) {
                List<BossDefence> batch = moves.subList(start, Math.min(moves.size(), start + BATCH)).stream()
                        .filter(move -> this.arena.left(move).isPresent()).toList();
                played += batch.size();
                Found current = at;
                at = batch.stream().map(move -> new Found(move, this.arena.trial(move, power)))
                        .filter(found -> found.trial().beats(current.trial()))
                        .reduce((a, b) -> b.trial().beats(a.trial()) ? b : a).orElse(current);
                better = at != current;
                if (better) {
                    ReportPage.say("  " + power + "%: " + at.trial() + " with " + at.defence().kinds());
                }
            }
        }
        return at;
    }

    /** Every defence one change away from {@code defence}. */
    private List<BossDefence> changesOf(BossDefence defence) {
        List<BossDefence> changes = new ArrayList<>();
        for (int i = 0; i < defence.posts().size(); i++) {
            Post post = defence.posts().get(i);
            int index = i;
            List<Loadout> own = this.loadouts.get(post.type());
            int at = own.indexOf(post.loadout());
            IntStream.rangeClosed(-LOADOUT_STEPS, LOADOUT_STEPS).filter(step -> step != 0).map(step -> at + step)
                    .filter(other -> other >= 0 && other < own.size())
                    .forEach(other -> changes.add(defence.replacing(index, new Post(post.type(), post.cell(), own.get(other)))));
            for (TowerFactory.Type kind : this.kinds) {
                if (kind != post.type()) {
                    Loadout like = this.nearestInPrice(kind, post.loadout().cost());
                    changes.add(defence.replacing(index, new Post(kind, post.cell(), like)));
                }
            }
            this.cells.get(post.type()).stream().filter(cell -> !defence.occupies(cell))
                    .forEach(cell -> changes.add(defence.replacing(index, new Post(post.type(), cell, post.loadout()))));
            changes.add(defence.without(index));
        }
        for (TowerFactory.Type kind : this.kinds) {
            this.freeCell(kind, defence).ifPresent(cell -> changes.add(defence.plus(
                    new Post(kind, cell, this.loadouts.get(kind).getFirst()))));
        }
        return changes;
    }

    private Loadout nearestInPrice(TowerFactory.Type kind, int cost) {
        return this.loadouts.get(kind).stream()
                .min(Comparator.comparingInt((Loadout loadout) -> Math.abs(loadout.cost() - cost))).orElseThrow();
    }

    private List<BossDefence> shuffled(List<BossDefence> moves, RandomSource order) {
        List<BossDefence> left = new ArrayList<>(moves);
        List<BossDefence> drawn = new ArrayList<>();
        while (!left.isEmpty()) {
            drawn.add(left.remove(order.nextIndex(left.size())));
        }
        return drawn;
    }

    /** {@code types}' loadouts, each read once. */
    static Map<TowerFactory.Type, List<Loadout>> loadoutsOf(Set<TowerFactory.Type> types) {
        Map<TowerFactory.Type, List<Loadout>> all = new EnumMap<>(TowerFactory.Type.class);
        types.forEach(type -> all.put(type, loadoutsOf(type)));
        return all;
    }
}
