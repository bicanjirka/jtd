package td.spell;

import td.enemy.ArrowWounds;
import td.enemy.EnemyMob;
import td.enemy.EnemyRegistry;
import td.path.Vec2;
import td.tower.spell.AimMark;
import td.tower.spell.AimPreview;
import td.tower.spell.SpellAim;
import td.tower.spell.SpellOffer;
import td.util.ThreadConfined;
import td.util.TickRate;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Comparator;
import java.util.List;
import java.util.Optional;
import java.util.function.IntSupplier;
import java.util.function.Supplier;
import java.util.stream.Stream;

/**
 * Archers: they stand on one building for a while and shoot at the two enemies in range furthest along, an arrow at each,
 * where it will be as the arrow comes down. Its casts are the level's {@link CastStock}.
 */
@ThreadConfined(value = ThreadConfined.Owner.GAME_LOOP)
final class ArcherSpell implements LevelSpellCaster {

    static final int STAY_TICKS = Math.round(20 * TickRate.TICKS_PER_SECOND);
    static final float RANGE_CELLS = 5f;
    static final int TARGETS = 2;
    static final int VOLLEYS_PER_SECOND = 3;
    static final float DAMAGE_POINTS = 60f;
    private static final float ARROW_CELLS_PER_SECOND = 12f;
    /** How far from where an arrow comes down an enemy's middle may be and still be struck. */
    private static final float STRIKE_CELLS = 0.5f;
    /** How far from a building's cells it may be aimed and still mean it. */
    private static final float SNAP_CELLS = 1f;
    /** How long those who left stay on the board's record. */
    private static final int LINGER_TICKS = Math.round(TickRate.TICKS_PER_SECOND);
    /** The enemies in range from which on the house caster holds a building worth a cast. */
    private static final int WORTH_ENEMIES = 3;

    private final EnemyRegistry enemies;
    private final Supplier<? extends SpellGround> ground;
    private final ArrowFlights arrows;
    private final IntSupplier now;
    private final CastStock stock;
    private final List<ArcherMark> posts = new ArrayList<>();

    /** Archers on the buildings of {@code ground}, their arrows flying by {@code arrows}, on the tick {@code now} tells, cast from {@code stock}. */
    ArcherSpell(EnemyRegistry enemies, Supplier<? extends SpellGround> ground, ArrowFlights arrows, IntSupplier now, CastStock stock) {
        this.enemies = enemies;
        this.ground = ground;
        this.arrows = arrows;
        this.now = now;
        this.stock = stock;
    }

    @Override
    public SpellOffer offer() {
        return SpellOffer.ofLevel(LevelSpell.ARCHERS, LevelSpell.ARCHERS.shape(), this.ready());
    }

    @Override
    public boolean ready() {
        return this.stock.ready();
    }

    @Override
    public AimPreview preview(SpellAim aim) {
        Optional<Vec2> building = this.buildingNear(aim.at());
        List<AimMark> marks = new ArrayList<>();
        building.ifPresent(at -> {
            marks.add(new AimMark.Ring(at, this.scaled(RANGE_CELLS), AimMark.Role.REACH));
            marks.add(new AimMark.Lit(at));
        });
        return AimPreview.of(this.ready() && building.isPresent(), marks);
    }

    @Override
    public boolean cast(SpellAim aim) {
        Optional<Vec2> building = this.buildingNear(aim.at());
        if (!this.ready() || building.isEmpty()) {
            return false;
        }
        int gameTime = this.now.getAsInt();
        this.stock.spend();
        this.posts.add(ArcherMark.posted(building.get(), gameTime, gameTime + STAY_TICKS));
        return true;
    }

    /** Where the house caster posts them: once the stock is full, on the building with the most enemies in range. */
    @Override
    public Optional<SpellAim> ownAim() {
        if (!this.stock.isFull()) {
            return Optional.empty();
        }
        return this.buildings().filter(this::isFree)
                .filter(at -> this.inRange(at).count() >= WORTH_ENEMIES)
                .max(Comparator.comparingLong(at -> this.inRange(at).count())).map(SpellAim::at);
    }

    @Override
    public void settle(int gameTime, boolean enemiesOut) {
        if (this.posts.isEmpty()) {
            return;
        }
        this.posts.removeIf(post -> gameTime >= post.until() + LINGER_TICKS);
        this.posts.replaceAll(post -> enemiesOut && gameTime < post.until() && isVolleyDue(gameTime - post.from())
                ? this.shoot(post, gameTime) : post);
    }

    /** Whether a volley falls on the {@code age}th tick of a post: evenly spread, a whole count of them each second. */
    private static boolean isVolleyDue(int age) {
        int perSecond = Math.round(TickRate.TICKS_PER_SECOND);
        return age * VOLLEYS_PER_SECOND / perSecond != (age - 1) * VOLLEYS_PER_SECOND / perSecond;
    }

    private ArcherMark shoot(ArcherMark post, int gameTime) {
        float speed = this.scaled(ARROW_CELLS_PER_SECOND) / TickRate.TICKS_PER_SECOND;
        double reach = this.scaled(STRIKE_CELLS);
        List<Vec2> aims = this.inRange(post.at()).sorted(Comparator.comparingDouble(EnemyMob::distanceToExit)).limit(TARGETS)
                .map(enemy -> enemy.positionAfter((int) Math.ceil(distance(enemy.position(), post.at()) / speed))).toList();
        for (int archer = 0; archer < aims.size(); archer++) {
            this.arrows.loose(archer, post.at(), aims.get(archer), speed,
                    landed -> ArrowWounds.land(this.enemies, landed, reach, DAMAGE_POINTS));
        }
        return aims.isEmpty() ? post : post.shotAt(aims, gameTime);
    }

    private Stream<EnemyMob> inRange(Vec2 at) {
        double range = this.scaled(RANGE_CELLS);
        return Arrays.stream(this.enemies.getEnemies()).filter(enemy -> enemy.canBeTargeted() && distance(enemy.position(), at) <= range);
    }

    /** The middle of the building nearest {@code at}, if one is near enough and no archers stand on it. */
    private Optional<Vec2> buildingNear(Vec2 at) {
        return this.buildings().filter(middle -> distance(middle, at) <= this.scaled(SNAP_CELLS))
                .min(Comparator.comparingDouble(middle -> distance(middle, at))).filter(this::isFree);
    }

    private boolean isFree(Vec2 building) {
        return this.posts.stream().noneMatch(post -> this.now.getAsInt() < post.until() && post.at().equals(building));
    }

    /** The middle of every building on the board. */
    private Stream<Vec2> buildings() {
        SpellGround on = this.ground.get();
        return on.landmarks().stream().filter(at -> at.kind().isBuilding()).map(on::middleOf)
                .filter(at -> on.board().containsPoint(at.x(), at.y()));
    }

    private float scaled(float cells) {
        return cells * this.ground.get().board().scale();
    }

    private static double distance(Vec2 one, Vec2 other) {
        return Math.hypot(one.x() - other.x(), one.y() - other.y());
    }

    @Override
    public List<ArcherMark> marks() {
        return List.copyOf(this.posts);
    }

    @Override
    public void roundOver(int gameTime) {
        this.posts.replaceAll(post -> post.leavingBy(gameTime));
    }

    @Override
    public void letGo() {
        this.posts.clear();
    }
}
