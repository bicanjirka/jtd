package td.spell;

import td.board.Landmark;
import td.board.LandmarkKind;
import td.effect.Cleanse;
import td.effect.DamageSink;
import td.effect.Effect;
import td.enemy.EnemyMob;
import td.enemy.EnemyRegistry;
import td.enemy.UndertowErrands;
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
 * Splash: the pond leaps over its banks and every enemy round it is wet for a while, hidden or not and whatever keeps
 * other effects out, and dazed at first; as the water runs back it drags them into the pond, from where they walk back to
 * where they stood. Its cast is the level's {@link RoundCast}.
 */
@ThreadConfined(value = ThreadConfined.Owner.GAME_LOOP)
final class SplashSpell implements LevelSpellCaster {

    static final float RADIUS_CELLS = 5f;
    static final int WET_TICKS = Math.round(10 * TickRate.TICKS_PER_SECOND);
    /** How long the splash stuns, from the cast on. */
    static final int DAZE_TICKS = Math.round(2 * TickRate.TICKS_PER_SECOND);
    /** When the water starts to run back, and how long it takes to be in the pond again with whom it has. */
    static final int EBB_TICKS = Math.round(0.4f * TickRate.TICKS_PER_SECOND);
    static final int SWEEP_TICKS = Math.round(0.8f * TickRate.TICKS_PER_SECOND);
    /** How near the middle of the pond they are left, as a share of how far from it they stood: a heap, not one spot. */
    private static final double HEAP = 0.15;
    /** How long a splash stays on the board's record: until its water is home, and a while. */
    private static final int LINGER_TICKS = EBB_TICKS + SWEEP_TICKS + Math.round(1.8f * TickRate.TICKS_PER_SECOND);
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
        this.middle().ifPresent(middle -> reached.forEach(enemy -> this.soak(enemy, middle)));
        int from = this.now.getAsInt();
        this.splash = this.pond().map(pond -> SplashMark.burst(pond, this.ground.get().middleOf(pond), this.radius(), from));
        return true;
    }

    /** The water washes off the heals it keeps out from then on. Wet first, so that one Airborne is in the water too when that runs back. */
    private void soak(EnemyMob enemy, Vec2 middle) {
        enemy.impose(Effect.wet(WET_TICKS, DamageSink.none()));
        enemy.lift(Cleanse.heals());
        Vec2 at = enemy.position();
        Vec2 left = new Vec2(middle.x() + (at.x() - middle.x()) * HEAP, middle.y() + (at.y() - middle.y()) * HEAP);
        UndertowErrands.take(enemy, left, EBB_TICKS, SWEEP_TICKS);
        enemy.applyEffect(Effect.dazed(DAZE_TICKS, DamageSink.none()));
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
