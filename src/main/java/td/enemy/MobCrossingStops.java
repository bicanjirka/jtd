package td.enemy;

import td.damage.AttackOrigin;
import td.damage.DamageUnits;
import td.effect.ShieldTemplate;
import td.enemy.MobMoments.Moment;
import td.util.ThreadConfined;
import td.world.GameWorld;

import java.util.HashSet;
import java.util.List;
import java.util.OptionalInt;
import java.util.Set;

/**
 * How one mob's {@link CrossingStopRule stops} go: where it stands among the crossings of its lane, what it carried into
 * the body that takes its place, and who passed its open stop.
 */
@ThreadConfined(value = ThreadConfined.Owner.GAME_LOOP)
public final class MobCrossingStops implements HeirHealth, SquadLane {

    /** How far past a crossing, in cells, a mob kept from opening there still may. */
    private static final double LATE_CELLS = 0.5;
    /** How far before the crossing, in cells, its squad steps onto the crossing lane: soon enough to run through it open. */
    private static final double SQUAD_LEAD_CELLS = 2;

    private final CrossingStopRule rule;
    private final List<CrossingStation> stations;
    /** Who the shields of one stop come from. */
    private final AttackOrigin source = AttackOrigin.fresh();
    /** The ids of those its open stop shielded: membership only. */
    private final Set<Long> plated = new HashSet<>();

    private Stand stand = new Stand.Walking(0);
    private float carried;
    private int squadLane;
    private double squadFrom;
    private OptionalInt lastOpened = OptionalInt.empty();
    /** The tick it last stood open until. */
    private int shutAt = Integer.MIN_VALUE;
    /** The tick it last followed its mob on: a cast is called for later in that same tick. */
    private int followedAt;

    MobCrossingStops(CrossingStopRule rule, List<CrossingStation> stations, int pathIndex) {
        this.rule = rule;
        this.stations = stations;
        this.squadLane = pathIndex;
    }

    /** Where it stands among the crossings of its lane: one value, moved on by pure steps. */
    public sealed interface Stand {

        /** On its way to crossing {@code next}, which may be past the last. */
        record Walking(int next) implements Stand {
        }

        /** At crossing {@code station}, where it stops, not yet open: kept from it, it walks on. */
        record Waiting(int station) implements Stand {
        }

        /** Standing open at crossing {@code station} since tick {@code since}. */
        record Open(int station, int since) implements Stand {
        }

        /** Emptied, on its way to crossing {@code next}, where it gives way; at once past the last. */
        record Emptied(int next) implements Stand {
        }

        /** It gave way at tick {@code tick}. */
        record GaveWay(int tick) implements Stand {
        }
    }

    @Override
    public void follow(DefinedEnemyMob mob, GameWorld world, int gameTime) {
        this.followedAt = gameTime;
        double at = mob.motion().distance();
        boolean emptied = mob.stats().phase() > 0;
        this.stand = switch (this.stand) {
            case Stand.Walking(int next) when emptied -> new Stand.Emptied(next);
            case Stand.Walking(int next) -> this.walkOn(next, at);
            case Stand.Waiting(int station) when emptied -> new Stand.Emptied(station);
            case Stand.Waiting(int station) -> at > this.stations.get(station).distance() + LATE_CELLS * mob.cellSize()
                    ? new Stand.Walking(station + 1) : this.stand;
            case Stand.Open(int station, int _) when emptied -> this.shutThen(gameTime, new Stand.Emptied(station));
            case Stand.Open(int station, int since) when since < gameTime && !mob.abilities().isFocused() ->
                    this.shutThen(gameTime, new Stand.Walking(station + 1));
            case Stand.Open open -> this.plate(mob, world, open);
            case Stand.Emptied(int next) when next >= this.stations.size() || at >= this.stations.get(next).distance() ->
                    this.giveWay(mob, gameTime);
            case Stand.Emptied emptiedStand -> emptiedStand;
            case Stand.GaveWay gaveWay -> gaveWay;
        };
    }

    @Override
    public void hurtBy(DefinedEnemyMob mob, AttackOrigin attacker, int units) {
        if (this.isOpen()) {
            this.carried += DamageUnits.inPoints(units) / mob.getMaxHealthPoints();
        }
    }

    /** Its heir keeps the share of its health this one had left of what it carried, and never less than the floor. */
    @Override
    public int heirHealth(int health) {
        return Math.round(health * this.heirShare());
    }

    /** The share of its health the body taking its place would start with now. */
    public float heirShare() {
        return Math.max(this.rule.floorShare(), 1f - this.carried);
    }

    /** The least share of its health its heir keeps. */
    public float floorShare() {
        return this.rule.floorShare();
    }

    /** The lane of the crossing it last opened at, its own before it has. */
    @Override
    public int squadLane() {
        return this.squadLane;
    }

    /** Just before the crossing it last opened at, along the lane that crosses there. */
    @Override
    public double squadFrom() {
        return this.squadFrom;
    }

    /** Every crossing of its lane, the nearest its start first. */
    public List<CrossingStation> stations() {
        return this.stations;
    }

    public Stand stand() {
        return this.stand;
    }

    /** The tick it last stood open until; {@link Integer#MIN_VALUE} while it never stood open. */
    public int shutAt() {
        return this.shutAt;
    }

    /** It is called to open where it waits: the crossing is spent, and what answers the opening comes on its next tick. */
    void open(DefinedEnemyMob mob) {
        this.waitingAt().ifPresent(station -> {
            this.stand = new Stand.Open(station, this.followedAt);
            this.plated.clear();
            this.lastOpened = OptionalInt.of(station);
            CrossingStation at = this.stations.get(station);
            this.squadLane = at.lane();
            this.squadFrom = Math.max(0, at.laneDistance() - SQUAD_LEAD_CELLS * mob.cellSize());
            mob.moments().markPending(Moment.STOP_OPENED);
        });
    }

    /** Its cast ran out: it walks on. */
    void shut() {
        this.stand = switch (this.stand) {
            case Stand.Open(int station, int _) -> this.shutThen(this.followedAt, new Stand.Walking(station + 1));
            case Stand.Walking _, Stand.Waiting _, Stand.Emptied _, Stand.GaveWay _ -> this.stand;
        };
    }

    /** Whether it waits, at a crossing it stops at, to open. */
    boolean waitsToOpen() {
        return this.waitingAt().isPresent();
    }

    /** Whether it stands open. */
    public boolean isOpen() {
        return switch (this.stand) {
            case Stand.Open _ -> true;
            case Stand.Walking _, Stand.Waiting _, Stand.Emptied _, Stand.GaveWay _ -> false;
        };
    }

    private OptionalInt waitingAt() {
        return switch (this.stand) {
            case Stand.Waiting(int station) -> OptionalInt.of(station);
            case Stand.Walking _, Stand.Open _, Stand.Emptied _, Stand.GaveWay _ -> OptionalInt.empty();
        };
    }

    /** The crossing it would give way at now, if emptied; empty once it has, or past the last. */
    public OptionalInt ahead() {
        int next = switch (this.stand) {
            case Stand.Walking(int station) -> station;
            case Stand.Waiting(int station) -> station;
            case Stand.Open(int station, int _) -> station;
            case Stand.Emptied(int station) -> station;
            case Stand.GaveWay _ -> this.stations.size();
        };
        return next < this.stations.size() ? OptionalInt.of(next) : OptionalInt.empty();
    }

    /** The crossing it last stood open at; empty while it never has. */
    public OptionalInt lastOpened() {
        return this.lastOpened;
    }

    private Stand walkOn(int next, double at) {
        if (next >= this.stations.size() || at < this.stations.get(next).distance()) {
            return new Stand.Walking(next);
        }
        return next >= this.rule.firstStop() ? new Stand.Waiting(next) : new Stand.Walking(next + 1);
    }

    private Stand shutThen(int gameTime, Stand then) {
        this.shutAt = gameTime;
        return then;
    }

    private Stand giveWay(DefinedEnemyMob mob, int gameTime) {
        mob.moments().record(Moment.GIVES_WAY, gameTime);
        return new Stand.GaveWay(gameTime);
    }

    /** Shields once each enemy within reach of the crossing it stands open at. */
    private Stand plate(DefinedEnemyMob mob, GameWorld world, Stand.Open open) {
        CrossingStation station = this.stations.get(open.station());
        double reach = this.rule.reachCells() * mob.cellSize();
        for (EnemyMob enemy : world.enemies().getEnemies()) {
            DefinedEnemyMob other = enemy.accept(EnemyMobVisitor.AS_DEFINED);
            if (other != mob && other.validTarget()
                    && Math.hypot(other.getX() - station.at().position().x(), other.getY() - station.at().position().y()) <= reach
                    && this.plated.add(other.id())) {
                other.applyEffect(ShieldTemplate.ofHealthUntilBroken(this.rule.shieldShare())
                        .sizedFor(other.getMaxHealthPoints(), 0f).toEffect(_ -> {
                        }).from(this.source));
            }
        }
        return open;
    }
}
