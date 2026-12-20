package td.tower.mortar;

import td.tower.KeptAnswer;
import td.tower.TowerStat;
import td.tower.TowerStats;
import td.util.RandomSource;

import java.util.Arrays;
import java.util.List;
import java.util.Map;
import java.util.function.Function;

/**
 * A Mortar's magazine: the shells it holds front first, drawn by lot behind as they leave, how long loading them takes,
 * and the share of each kind it fires. It is build state, not fight state: a wave starts from the magazine the last one
 * left, and the save keeps it.
 */
final class MortarMagazine {

    private final MortarRules rules;
    private final RandomSource random;
    /** The chances last worked out, kept for the draw they were worked out for. */
    private final KeptAnswer<MagazineSpec, ShellOdds> odds = KeptAnswer.byEquality();
    /** The frame reads the kinds every frame and they change only with the mechanics, so they are kept until then. */
    private final KeptAnswer<List<MortarMechanic>, List<ShellKind>> loadable = KeptAnswer.byEquality();
    private final Function<List<MortarMechanic>, List<ShellKind>> loadableWith = this::kindsLoadedWith;
    private volatile Sent sent = new Sent(Magazine.opener(), 0);
    private volatile VolleySpec volley = VolleySpec.single();

    MortarMagazine(MortarRules rules, RandomSource random) {
        this.rules = rules;
        this.random = random;
    }

    /** Drops the kinds {@code spec} no longer draws and draws behind; one firing now loads its volley's shells. */
    void keepTo(MortarSpec spec) {
        Sent now = this.sent;
        this.sent = new Sent(now.magazine().keptTo(spec.magazine(), capacityOf(spec), this.random), now.count());
        this.volley = spec.volley();
    }

    /**
     * Takes the front shells off, as many as a firing under {@code spec} loads, and draws behind them; answers how many
     * periods the reload then takes at {@code stats}: the volley's factor times the load time of what it loads next.
     */
    double take(List<HeldShell> front, MortarSpec spec, TowerStats stats) {
        VolleySpec volley = spec.volley();
        Sent now = this.sent;
        Magazine left = now.magazine().fired(front.size(), spec.magazine(), capacityOf(spec), this.random);
        this.sent = new Sent(left, now.count() + front.size());
        return volley.reloadFactor() * loadTime(front.getLast().kind(), left.front(volley.shells()), stats);
    }

    /**
     * Takes the {@code count} front shells off, as many as it holds, for a call that needs no reload, and draws behind
     * them; answers the shells taken, front first.
     */
    List<HeldShell> call(int count, MortarSpec spec) {
        Sent now = this.sent;
        List<HeldShell> held = now.magazine().held();
        List<HeldShell> called = List.copyOf(held.subList(0, Math.min(count, held.size())));
        Magazine left = now.magazine().fired(called.size(), spec.magazine(), capacityOf(spec), this.random);
        this.sent = new Sent(left, now.count() + called.size());
        return called;
    }

    /** The shells it has ready, front first. Any thread. */
    Magazine magazine() {
        return this.sent.magazine();
    }

    /** The shells it has ready and how many it has fired so far. Any thread. */
    Sent sent() {
        return this.sent;
    }

    /** Loads {@code magazine} as a save kept it, kept to what {@code spec} owns and holds: only while no tick runs. */
    void load(Magazine magazine, MortarSpec spec) {
        this.sent = new Sent(magazine, this.sent.count());
        this.keepTo(spec);
    }

    /** Draws it full from what {@code spec} draws, the shells it held before let go. Only while no tick runs. */
    void drawAfresh(MortarSpec spec) {
        this.sent = new Sent(Magazine.drawn(spec.magazine(), capacityOf(spec), this.random), this.sent.count());
    }

    private static int capacityOf(MortarSpec spec) {
        return Magazine.capacityFor(spec.volley().shells());
    }

    /** How many front shells one firing loads: one, or a volley's. Any thread. */
    int loadingCount() {
        return this.volley.shells();
    }

    /** Whether a volley is laid along the path rather than at one target. Any thread. */
    boolean laysAlongPath() {
        return this.volley.alongPath();
    }

    /** Every kind of shell it can load, in the kinds' order: each kind it draws, and the Nuke while Heavies fuse. */
    List<ShellKind> loadableKinds(List<MortarMechanic> owned) {
        return this.loadable.get(owned, this.loadableWith);
    }

    private List<ShellKind> kindsLoadedWith(List<MortarMechanic> owned) {
        MagazineSpec spec = this.rules.of(owned).magazine();
        return Arrays.stream(ShellKind.values()).filter(spec::owns).toList();
    }

    /** What share of the shells it fires are each kind, over a long run of draws; worked out again only as it changes. */
    Map<ShellKind, Float> chances() {
        return this.shellOdds().chances();
    }

    private ShellOdds shellOdds() {
        return this.odds.get(this.rules.now().magazine(), ShellOdds::of);
    }

    /**
     * The load time of a shell it fires at {@code stats}, over a long run of draws: each kind's by its share of the
     * shells, and a chained light one's by the share of chained shells.
     */
    double averageLoadTime(TowerStats stats) {
        ShellOdds odds = this.shellOdds();
        double unchained = odds.chances().entrySet().stream()
                .mapToDouble(entry -> entry.getValue() * stats.value(entry.getKey().loadStat())).sum();
        return unchained + odds.chained() * stats.value(TowerStat.NORMAL_LOAD) * (stats.value(TowerStat.CHAIN_LOAD) - 1f);
    }

    /**
     * How long loading {@code next} takes after {@code fired}, as a share of the reload: the mean of each shell's load
     * time, a light one's chained when the shell in front of it is light too.
     */
    private static double loadTime(ShellKind fired, List<ShellKind> next, TowerStats stats) {
        double total = 0.0;
        ShellKind before = fired;
        for (ShellKind kind : next) {
            total += loadTimeOf(before, kind, stats);
            before = kind;
        }
        return next.isEmpty() ? 1.0 : total / next.size();
    }

    private static double loadTimeOf(ShellKind before, ShellKind kind, TowerStats stats) {
        float own = stats.value(kind.loadStat());
        return before.isLight() && kind.isLight() ? own * stats.value(TowerStat.CHAIN_LOAD) : own;
    }

    /**
     * The shells it has ready and how many shells it has fired since it was built, as one: the pane tells a firing
     * from any other change of the magazine by the count. No save keeps it.
     */
    record Sent(Magazine magazine, long count) {
    }

    private record ShellOdds(Map<ShellKind, Float> chances, float chained) {

        static ShellOdds of(MagazineSpec spec) {
            return new ShellOdds(spec.chances(), spec.chainedShare());
        }
    }
}
