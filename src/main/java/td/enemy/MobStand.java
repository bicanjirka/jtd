package td.enemy;

import td.effect.Cleanse;
import td.enemy.MobMoments.Moment;
import td.path.Point;
import td.util.ThreadConfined;
import td.world.GameWorld;

import java.util.List;
import java.util.OptionalDouble;
import java.util.OptionalInt;

/** Where one mob is in its {@link StandRule}: walking, standing at a place, or past it. */
@ThreadConfined(value = ThreadConfined.Owner.GAME_LOOP)
public final class MobStand implements MobMechanic {

    private final StandRule rule;
    private final List<Place> places;
    private final List<Point> cells;

    private Stand stand = new Stand.Walking();
    private boolean floored;

    MobStand(StandRule rule, List<Place> places) {
        this.rule = rule;
        this.places = places;
        this.cells = places.stream().map(Place::cell).toList();
    }

    /** A place it may stand, and how far along its lane that is, in board pixels. */
    record Place(Point cell, double distance) {
    }

    /** Where it is in its stand: one value, moved on by pure steps. */
    public sealed interface Stand {

        /** Its phase has yet to come. */
        record Walking() implements Stand {
        }

        /**
         * Standing since tick {@code since} at place {@code place}, by its number in {@link #places()}; empty where none was
         * ahead and it stood where it was. {@code wound} is how far it wound itself forward along its lane to the place,
         * in board pixels.
         */
        record Standing(OptionalInt place, int since, OptionalDouble wound) implements Stand {
        }

        /** A later phase set it walking again from place {@code stood}, or it was born past its stand and stood at none. */
        record Done(OptionalInt stood) implements Stand {
        }
    }

    @Override
    public void follow(DefinedEnemyMob mob, GameWorld world, int gameTime) {
        int phase = mob.stats().phase();
        double at = mob.motion().distance();
        this.stand = switch (this.stand) {
            case Stand.Walking walking when phase < this.rule.inPhase() -> this.floored(mob, walking);
            case Stand.Walking _ when phase == this.rule.inPhase() -> this.windForward(mob, at, gameTime);
            case Stand.Standing standing when phase == this.rule.inPhase() -> standing;
            case Stand.Walking _, Stand.Standing _ -> this.done(mob);
            case Stand.Done done -> done;
        };
    }

    /** Whether it stands at its place now. */
    public boolean isStanding() {
        return switch (this.stand) {
            case Stand.Standing _ -> true;
            case Stand.Walking _, Stand.Done _ -> false;
        };
    }

    /** How its fight is fed while it stands. */
    @Override
    public boolean letsOthersRestore() {
        return this.isStanding();
    }

    /** The cells it may stand at, the nearest its lane's start first. */
    public List<Point> places() {
        return this.cells;
    }

    public Stand stand() {
        return this.stand;
    }

    private Stand floored(DefinedEnemyMob mob, Stand walking) {
        if (!this.floored) {
            MobHealth health = mob.life().health();
            health.holdAbove((int) Math.floor(health.max() * this.rule.floorShare()) + 1);
            this.floored = true;
        }
        return walking;
    }

    /** Moves it at once to the first place still ahead of it and stands there; with none, stands where it is. */
    private Stand windForward(DefinedEnemyMob mob, double at, int gameTime) {
        this.floored(mob, new Stand.Walking());
        for (int place = 0; place < this.places.size(); place++) {
            if (this.places.get(place).distance() > at) {
                mob.jumpToDistance(this.places.get(place).distance());
                return this.standAt(mob, new Stand.Standing(OptionalInt.of(place), gameTime,
                        OptionalDouble.of(this.places.get(place).distance() - at)), gameTime);
            }
        }
        return this.standAt(mob, new Stand.Standing(OptionalInt.empty(), gameTime, OptionalDouble.empty()), gameTime);
    }

    /** It stands free of whatever stopped it, so what answers its stand need not wait. */
    private Stand standAt(DefinedEnemyMob mob, Stand.Standing standing, int gameTime) {
        this.letGo(mob);
        mob.lift(Cleanse.stoppers());
        mob.stats().held(true);
        mob.moments().record(Moment.STOOD, gameTime);
        return standing;
    }

    private Stand done(DefinedEnemyMob mob) {
        this.letGo(mob);
        OptionalInt stood = switch (this.stand) {
            case Stand.Standing standing -> standing.place();
            case Stand.Walking _, Stand.Done _ -> OptionalInt.empty();
        };
        if (this.isStanding()) {
            mob.stats().held(false);
        }
        return new Stand.Done(stood);
    }

    private void letGo(DefinedEnemyMob mob) {
        if (this.floored) {
            mob.life().health().holdAbove(0);
        }
    }
}
