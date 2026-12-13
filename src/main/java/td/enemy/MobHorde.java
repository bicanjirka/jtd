package td.enemy;

import td.path.ArcLengthPath;
import td.path.Point;
import td.path.Vec2;
import td.util.ThreadConfined;
import td.world.GameWorld;
import td.world.LoadedLevel;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.OptionalInt;

/**
 * How far one mob's {@link HordeRule} has got: the waves it brought, the next one's count down, where they come in, and
 * whether the wave due as its stand ended has poured out.
 */
@ThreadConfined(value = ThreadConfined.Owner.GAME_LOOP)
public final class MobHorde implements MobMechanic {

    /** How near a place a lane must pass, in cells, to run through it. */
    private static final double THROUGH_CELLS = 0.75;

    private final HordeRule rule;

    private int brought;
    private int broughtAt;
    // The first wave comes the tick after it stood, never on the tick its stand turns time back.
    private int untilNext = 1;
    private List<SquadPlace> comeIn = List.of();
    private List<Vec2> mouths = List.of();
    private boolean parting;
    private boolean parted;

    MobHorde(HordeRule rule) {
        this.rule = rule;
    }

    @Override
    public void follow(DefinedEnemyMob mob, GameWorld world, int gameTime) {
        mob.mechanics().find(MobStand.class).ifPresent(stand -> {
            switch (stand.stand()) {
                case MobStand.Stand.Standing standing -> this.pour(mob, standing.place(), stand, world, gameTime);
                case MobStand.Stand.Done done when this.brought > 0 && !this.parted -> this.part(mob, done.stood(), stand, world, gameTime);
                case MobStand.Stand.Walking _, MobStand.Stand.Done _ -> {
                }
            }
        });
    }

    /** While it stands: the next wave once its count is down, which does not run while it winds up a turn of time. */
    private void pour(DefinedEnemyMob mob, OptionalInt place, MobStand stand, GameWorld world, int gameTime) {
        if (this.comeIn.isEmpty()) {
            this.comeInAt(mob, place, stand, world.level());
        }
        if (mob.moments().casting().windUp().filter(cast -> cast.family() == CastFamily.REWIND).isPresent()) {
            return;
        }
        if (this.untilNext == 0) {
            this.bring(mob, world);
            this.broughtAt = gameTime;
            this.untilNext = this.rule.everyTicks();
        }
        this.untilNext--;
    }

    /**
     * As its stand ends, a tick on, the wave then due once more, on the lanes as they run by then, so a later phase that
     * turned them sends it the other way.
     */
    private void part(DefinedEnemyMob mob, OptionalInt stood, MobStand stand, GameWorld world, int gameTime) {
        if (!this.parting) {
            this.parting = true;
            return;
        }
        this.comeInAt(mob, stood, stand, world.level());
        this.bring(mob, world);
        this.broughtAt = gameTime;
        this.parted = true;
    }

    private void comeInAt(DefinedEnemyMob mob, OptionalInt place, MobStand stand, LoadedLevel level) {
        this.comeIn = comingIn(mob, place, stand.places(), level);
        this.mouths = mouths(this.comeIn, mob, level);
    }

    /** How many waves it has brought forth. */
    public int brought() {
        return this.brought;
    }

    /** The tick the last wave came on; meaningless before the first. */
    public int broughtAt() {
        return this.broughtAt;
    }

    /** Where on the board its waves come in, in board pixels; none before it stands. */
    public List<Vec2> mouths() {
        return this.mouths;
    }

    /** How far the next wave is from coming, 0 just after one came to 1 as the next does; 0 before it stands. */
    public float towardNext() {
        return this.brought == 0 ? 0f : 1f - (float) this.untilNext / this.rule.everyTicks();
    }

    private void bring(DefinedEnemyMob mob, GameWorld world) {
        List<SquadAction> wave = this.rule.waves().get(Math.min(this.brought, this.rule.waves().size() - 1));
        int lanes = this.comeIn.size();
        for (SquadAction squad : wave) {
            for (int lane = 0; lane < lanes; lane++) {
                int members = squad.members() / lanes + ((lane + this.brought) % lanes < squad.members() % lanes ? 1 : 0);
                if (members > 0) {
                    MobBirths.squad(mob, squad.withMembers(members), this.comeIn.get(lane), world);
                }
            }
        }
        this.brought++;
    }

    private static List<Vec2> mouths(List<SquadPlace> comeIn, DefinedEnemyMob mob, LoadedLevel level) {
        List<Vec2> mouths = new ArrayList<>();
        for (SquadPlace place : comeIn) {
            mouths.add(level.laneAt(place.lane()).course().map(course -> course.poseAt(place.from()).position())
                    .orElse(new Vec2(mob.getX(), mob.getY())));
        }
        return List.copyOf(mouths);
    }

    /**
     * Where each lane that runs through place {@code place} of {@code places} passes it, in lane order; its own lane
     * where it is if it stood at no place.
     */
    private static List<SquadPlace> comingIn(DefinedEnemyMob mob, OptionalInt place, List<Point> places, LoadedLevel level) {
        if (place.isEmpty()) {
            return List.of(SquadPlace.along(mob.pathIndex(), mob.motion().distance()));
        }
        int scale = level.board().scale();
        Point cell = places.get(place.getAsInt());
        Vec2 centre = cell.centre(scale);
        List<SquadPlace> through = new ArrayList<>();
        for (int lane = 0; lane < level.pathCount(); lane++) {
            Optional<ArcLengthPath> course = level.laneAt(lane).course();
            if (course.isPresent()) {
                ArcLengthPath.Nearest nearest = course.get().nearest(centre.x(), centre.y());
                if (nearest.distance() <= THROUGH_CELLS * scale) {
                    through.add(SquadPlace.along(lane, nearest.along()));
                }
            }
        }
        return through.isEmpty() ? List.of(SquadPlace.along(mob.pathIndex(), mob.motion().distance())) : List.copyOf(through);
    }
}
