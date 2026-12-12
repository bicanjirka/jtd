package td.enemy;

import td.damage.AttackOrigin;
import td.damage.DamageUnits;
import td.effect.EffectKind;
import td.effect.ShieldTemplate;
import td.path.ArcLengthPath;
import td.util.ThreadConfined;
import td.world.GameWorld;

import java.util.HashSet;
import java.util.List;
import java.util.Optional;
import java.util.OptionalInt;
import java.util.Set;

/**
 * How one mob's {@link CrossingStopRule stops} go: where it stands among the crossings of its lane, what it carried into
 * the body that takes its place, and who passed its open stop.
 */
@ThreadConfined(value = ThreadConfined.Owner.GAME_LOOP)
public final class MobCrossingStops implements HeirHealth {

    private final CrossingStopRule rule;
    private final List<CrossingStation> stations;
    /** The course of the lane that crosses at each station, in the stations' order. */
    private final List<ArcLengthPath> crossing;
    /** Who the shields of one stop come from. */
    private final AttackOrigin source = AttackOrigin.fresh();
    /** The ids of those its open stop shielded: membership only. */
    private final Set<Long> plated = new HashSet<>();

    private Stand stand = new Stand.Walking(0);
    private float carried;
    private OptionalInt lastOpened = OptionalInt.empty();
    /** The tick it last stood open until. */
    private int shutAt = Integer.MIN_VALUE;

    MobCrossingStops(CrossingStopRule rule, List<CrossingStation> stations, List<ArcLengthPath> crossing) {
        this.rule = rule;
        this.stations = stations;
        this.crossing = crossing;
    }

    /** Where it stands among the crossings of its lane: one value, moved on by pure steps. */
    public sealed interface Stand {

        /** On its way to crossing {@code next}, which may be past the last. */
        record Walking(int next) implements Stand {
        }

        /** At crossing {@code station}, where it stops, opening on its next tick. */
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
        double at = mob.motion().distance();
        boolean emptied = mob.stats().phase() >= this.rule.emptiedIn();
        this.stand = switch (this.stand) {
            case Stand.Walking(int next) when emptied -> new Stand.Emptied(next);
            case Stand.Walking(int next) -> this.walkOn(next, at);
            case Stand.Waiting(int station) when emptied -> new Stand.Emptied(station);
            case Stand.Waiting(int station) -> this.open(mob, world, station, gameTime);
            case Stand.Open(int station, int _) when emptied -> this.shutThen(gameTime, new Stand.Emptied(station));
            case Stand.Open(int station, int since) when gameTime - since >= this.rule.stops().standTicks() ->
                    this.shutThen(gameTime, new Stand.Walking(station + 1));
            case Stand.Open open -> this.plate(mob, world, open);
            case Stand.Emptied(int next) when next >= this.stations.size() || at >= this.stations.get(next).distance() ->
                    this.giveWay(mob, gameTime);
            case Stand.Emptied emptiedStand -> emptiedStand;
            case Stand.GaveWay gaveWay -> gaveWay;
        };
        mob.stats().held(this.isOpen());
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

    /** What the stop at crossing {@code station} brings; empty where it brings nothing. */
    public Optional<CrossingStopRule.StopSquad> planAt(int station) {
        return this.rule.stops().planAt(station);
    }

    /** The course of the lane that crosses at {@code station}, as it runs forward. */
    public ArcLengthPath crossingCourse(int station) {
        return this.crossing.get(station);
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

    /** Whether it stands open. */
    public boolean isOpen() {
        return switch (this.stand) {
            case Stand.Open _ -> true;
            case Stand.Walking _, Stand.Waiting _, Stand.Emptied _, Stand.GaveWay _ -> false;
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
        return next >= this.rule.stops().first() ? new Stand.Waiting(next) : new Stand.Walking(next + 1);
    }

    /**
     * It opens at {@code station}, whatever holds or silences it: the crossing is spent and its squad comes, those out of
     * the door near enough to be plated as the stand goes on.
     */
    private Stand open(DefinedEnemyMob mob, GameWorld world, int station, int gameTime) {
        this.plated.clear();
        this.lastOpened = OptionalInt.of(station);
        CrossingStation at = this.stations.get(station);
        this.planAt(station).ifPresent(plan -> callSquad(mob, world, plan, at));
        return new Stand.Open(station, gameTime);
    }

    /** {@code plan}'s squad on the lane crossing at {@code at}: from its start, from its end, or out of the door both ways. */
    private static void callSquad(DefinedEnemyMob mob, GameWorld world, CrossingStopRule.StopSquad plan, CrossingStation at) {
        SquadAction squad = plan.squad();
        switch (plan.from()) {
            case START -> MobBirths.squad(mob, squad, SquadPlace.along(at.lane(), 0), world);
            case END -> MobBirths.squad(mob, squad, SquadPlace.against(at.lane(), laneLength(world, at.lane())), world);
            case DOOR -> {
                int down = (squad.members() + 1) / 2;
                MobBirths.squad(mob, squad.withMembers(down), SquadPlace.along(at.lane(), at.laneDistance()), world);
                if (squad.members() > down) {
                    MobBirths.squad(mob, squad.withMembers(squad.members() - down), SquadPlace.against(at.lane(), at.laneDistance()), world);
                }
            }
        }
    }

    private static double laneLength(GameWorld world, int lane) {
        return world.level().laneAt(lane).course().map(ArcLengthPath::totalLength).orElse(0.0);
    }

    private Stand shutThen(int gameTime, Stand then) {
        this.shutAt = gameTime;
        return then;
    }

    /** The towers emptied it, so giving way is its kill. */
    private Stand giveWay(DefinedEnemyMob mob, int gameTime) {
        mob.fallUnhit();
        return new Stand.GaveWay(gameTime);
    }

    /** Shields once each enemy within reach of the crossing it stands open at, but none while a Silence is on it. */
    private Stand plate(DefinedEnemyMob mob, GameWorld world, Stand.Open open) {
        if (mob.hasEffect(EffectKind.SILENCED)) {
            return open;
        }
        CrossingStation station = this.stations.get(open.station());
        double reach = this.rule.plating().reachCells() * mob.cellSize();
        for (EnemyMob enemy : world.enemies().getEnemies()) {
            DefinedEnemyMob other = enemy.accept(EnemyMobVisitor.AS_DEFINED);
            if (other != mob && other.validTarget()
                    && Math.hypot(other.getX() - station.at().position().x(), other.getY() - station.at().position().y()) <= reach
                    && this.plated.add(other.id())) {
                other.applyEffect(ShieldTemplate.ofHealthUntilBroken(this.rule.plating().shieldShare())
                        .sizedFor(other.getMaxHealthPoints(), 0f).toEffect(_ -> {
                        }).from(this.source));
            }
        }
        return open;
    }
}
