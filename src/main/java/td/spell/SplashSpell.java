package td.spell;

import td.board.Landmark;
import td.board.LandmarkKind;
import td.effect.DamageSink;
import td.effect.Effect;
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
import java.util.List;
import java.util.Optional;
import java.util.function.IntSupplier;
import java.util.function.Supplier;

/**
 * Splash: the pond leaps over its banks and every enemy round it is wet for a while and chilled at first, hidden or not
 * and whatever keeps other effects out. Its cast is the level's {@link RoundCast}.
 */
@ThreadConfined(value = ThreadConfined.Owner.GAME_LOOP)
final class SplashSpell implements LevelSpellCaster {

    static final float RADIUS_CELLS = 5f;
    static final int WET_TICKS = Math.round(10 * TickRate.TICKS_PER_SECOND);
    /** The share of speed the cold water takes. */
    static final float CHILL = 0.4f;
    static final int CHILL_TICKS = Math.round(5 * TickRate.TICKS_PER_SECOND);
    /** How long a splash stays on the board's record. */
    private static final int LINGER_TICKS = Math.round(3 * TickRate.TICKS_PER_SECOND);
    /** The enemies round the pond from which on the house caster holds a splash worth the round's cast. */
    private static final int WORTH_ENEMIES = 5;

    private final EnemyRegistry enemies;
    private final Supplier<? extends SpellGround> ground;
    private final IntSupplier now;
    private final RoundCast casts;
    private Optional<SplashMark> splash = Optional.empty();

    /** A splash from the pond of {@code ground} over {@code enemies}, on the tick {@code now} tells, cast from {@code casts}. */
    SplashSpell(EnemyRegistry enemies, Supplier<? extends SpellGround> ground, IntSupplier now, RoundCast casts) {
        this.enemies = enemies;
        this.ground = ground;
        this.now = now;
        this.casts = casts;
    }

    @Override
    public SpellOffer offer() {
        return SpellOffer.ofLevel(LevelSpell.SPLASH, LevelSpell.SPLASH.shape(), this.ready());
    }

    @Override
    public boolean ready() {
        return this.casts.ready();
    }

    @Override
    public AimPreview preview(SpellAim aim) {
        List<AimMark> marks = new ArrayList<>();
        List<EnemyMob> reached = this.reached();
        this.middle().ifPresent(at -> marks.add(new AimMark.Ring(at, this.radius(), AimMark.Role.REACH)));
        reached.forEach(enemy -> marks.add(new AimMark.Unit(enemy)));
        return AimPreview.of(this.ready() && !reached.isEmpty(), marks);
    }

    @Override
    public boolean cast(SpellAim aim) {
        List<EnemyMob> reached = this.reached();
        if (!this.ready() || reached.isEmpty()) {
            return false;
        }
        this.casts.spend();
        reached.forEach(enemy -> {
            enemy.impose(Effect.wet(WET_TICKS, DamageSink.none()));
            enemy.impose(Effect.chill(CHILL, CHILL_TICKS, DamageSink.none()));
        });
        this.splash = this.pond().map(pond -> new SplashMark(pond, this.ground.get().middleOf(pond), this.radius(), this.now.getAsInt()));
        return true;
    }

    @Override
    public Optional<SpellAim> ownAim() {
        return this.middle().filter(_ -> this.reached().size() >= WORTH_ENEMIES).map(SpellAim::at);
    }

    @Override
    public void settle(int gameTime, boolean enemiesOut) {
        this.splash = this.splash.filter(mark -> gameTime < mark.from() + LINGER_TICKS);
    }

    /** Every enemy whose centre is within reach of the pond; none on ground without one. */
    private List<EnemyMob> reached() {
        float radius = this.radius();
        return this.middle().map(at -> Arrays.stream(this.enemies.getEnemies()).filter(enemy -> enemy.validTarget()
                && Math.hypot(enemy.getX() - at.x(), enemy.getY() - at.y()) <= radius).toList()).orElse(List.of());
    }

    private Optional<Landmark> pond() {
        return this.ground.get().landmarks().stream().filter(at -> at.kind() == LandmarkKind.POND).findFirst();
    }

    /** The middle of the pond's cells. */
    private Optional<Vec2> middle() {
        return this.pond().map(this.ground.get()::middleOf);
    }

    private float radius() {
        return RADIUS_CELLS * this.ground.get().board().scale();
    }

    @Override
    public List<SplashMark> marks() {
        return this.splash.stream().toList();
    }

    /** Whom it wet stays wet: only the water is seen out. */
    @Override
    public void roundOver(int gameTime) {
        // Left to be seen out.
    }

    @Override
    public void letGo() {
        this.splash = Optional.empty();
    }
}
