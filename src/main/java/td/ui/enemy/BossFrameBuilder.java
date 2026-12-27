package td.ui.enemy;

import td.enemy.BodyArchetype;
import td.enemy.DefinedEnemyMob;
import td.enemy.EnemyInspection;
import td.enemy.MobMoments.Moment;
import td.path.ArcLengthPath;
import td.path.Vec2;
import td.ui.paint.MomentLength;
import td.ui.render.BossDraw;
import td.ui.render.BossLightDraw;
import td.ui.render.BossWaveDraw;
import td.ui.render.EnemyBodyDraw;
import td.ui.render.EnemyLook;

import java.util.ArrayList;
import java.util.EnumMap;
import java.util.EnumSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;

/**
 * Describes what a boss's fight shows round it, which an enemy that fights in no phases has none of: its light on the
 * ground, stronger the darker its board and whole in its last phase; the light it draws in and bursts with as it turns into a later phase; a wave
 * of it as it enters, as it turns, as its shield breaks and as it falls; and what its {@link BossBody} alone has.
 */
final class BossFrameBuilder {

    /** The bosses with something of their own round them. */
    private static final Map<EnemyLook, BossBody> BODIES = Map.ofEntries(
            Map.entry(EnemyLook.CALDERA, new CalderaFrameBuilder()),
            Map.entry(EnemyLook.LAST_LAP, new LastLapFrameBuilder()),
            Map.entry(EnemyLook.HAUNTING, new HauntingFrameBuilder()),
            Map.entry(EnemyLook.BLACKOUT, new BlackoutFrameBuilder()),
            Map.entry(EnemyLook.IMMACULATE, new ImmaculateFrameBuilder()),
            Map.entry(EnemyLook.CITADEL, new CitadelFrameBuilder()),
            Map.entry(EnemyLook.GRANDMASTER, new GrandmasterFrameBuilder()),
            Map.entry(EnemyLook.LANDSLIDE, new LandslideFrameBuilder()),
            Map.entry(EnemyLook.LONG_WINTER, new LongWinterFrameBuilder()),
            Map.entry(EnemyLook.MINOTAUR, new MinotaurFrameBuilder()),
            Map.entry(EnemyLook.MONOLITH, MonolithFrameBuilder.STONES),
            Map.entry(EnemyLook.TALOS, TalosFrameBuilder.FALL),
            Map.entry(EnemyLook.PILGRIMAGE, new PilgrimageFrameBuilder()),
            Map.entry(EnemyLook.REGROWTH, new RegrowthFrameBuilder()),
            Map.entry(EnemyLook.VIGIL, new VigilFrameBuilder()),
            Map.entry(EnemyLook.UNTOUCHABLE, new UntouchableFrameBuilder()),
            Map.entry(EnemyLook.KEEPER, new KeeperFrameBuilder()),
            Map.entry(EnemyLook.THUNDER, StormTwinsFrameBuilder.BOND),
            Map.entry(EnemyLook.LIGHTNING, StormTwinsFrameBuilder.BOND),
            Map.entry(EnemyLook.WARDEN, new WardenFrameBuilder()),
            Map.entry(EnemyLook.COLOSSUS, new ColossusFrameBuilder()),
            Map.entry(EnemyLook.MOLTEN_CORE, new MoltenCoreFrameBuilder()));

    /** Whose bodies a fight keeps unseen a while after they came. */
    private static final Map<BodyArchetype, HeldBack> HELD_BACK = new EnumMap<>(Map.of(
            BodyArchetype.REGROWTH_TAIL, ThrownTails::isHeld,
            BodyArchetype.SHADE, HauntingFrameBuilder::hasYetToRise));

    /** Whose bodies are drawn on their way to where they stand. */
    private static final Map<BodyArchetype, BossFlight> FLIGHTS = new EnumMap<>(Map.of(
            BodyArchetype.REGROWTH_TAIL, ThrownTails::flight,
            BodyArchetype.KEEPER, (mob, x, y, _, _) -> KeeperFrameBuilder.flight(mob, x, y),
            BodyArchetype.HAUNTING, (mob, x, y, _, into) -> HauntingFrameBuilder.flight(mob, x, y, into)));

    /** The bosses of whose own things some stand before them, over the shock on their bodies. */
    private static final Set<EnemyLook> STAND_OVER_SHOCK = EnumSet.of(EnemyLook.VIGIL, EnemyLook.IMMACULATE);

    static {
        if (!BODIES.keySet().equals(EnemyBodyLooks.bosses())) {
            throw new IllegalStateException("The bosses with a body of their own are not those EnemyBodyLooks lists: " + BODIES.keySet());
        }
    }

    private static final int WAVE_TICKS = MomentLength.SLOW.ticks();
    /** A moment's second wave leaves this much later. */
    private static final int SECOND_WAVE_TICKS = MomentLength.BLINK.ticks();
    /** How long the waves of light that any boss falls in run. */
    static final int WAVES_TICKS = WAVE_TICKS + SECOND_WAVE_TICKS;
    /** How far each wave runs, in cells: a first phase's is a footfall, a later one's crosses the board. */
    private static final float ENTERS_CELLS = 3.5f;
    private static final float PHASE_CELLS = 13f;
    private static final float BREAK_CELLS = 3f;
    private static final float LIGHT_CELLS = 2.8f;
    private static final float LIGHT_LEAST = 0.32f;
    private static final float LIGHT_IN_DARK = 0.38f;
    /** How much wider and stronger the light lies on black ground than on a level's own. */
    private static final float NIGHT_WIDENS = 0.45f;
    private static final float NIGHT_STRENGTHENS = 0.1f;
    /** The light breathes: how fast, on the wall clock, and by how much. */
    private static final float BREATH_RATE = 1.4f;
    private static final float BREATH_SHARE = 0.16f;
    /** Turning into a phase: what it draws in, its shaking and the flare it breaks out with. */
    private static final float GATHER_CELLS = 4.5f;
    private static final float SHAKE_RATE = 52f;
    private static final float SHAKE_SHARE = 0.14f;

    /** Whether a body that came is not to be seen yet. */
    private interface HeldBack {
        boolean isHeldBack(DefinedEnemyMob mob, int gameTime);
    }

    /** How far aside of where it stands at ({@code x}, {@code y}) a body is drawn; none once it is there. */
    private interface BossFlight {
        Optional<Vec2> flight(DefinedEnemyMob mob, float x, float y, int gameTime, float into);
    }

    private final DefinedEnemyMob mob;
    private final EnemyLook look;
    private final BossFight fight;

    /** {@code lanes} is where every lane of its level runs now. */
    BossFrameBuilder(DefinedEnemyMob mob, EnemyLook look, int gameTime, double interpolationAlpha, List<ArcLengthPath> lanes) {
        this.mob = mob;
        this.look = look;
        this.fight = new BossFight(mob, look, gameTime, (float) interpolationAlpha, lanes);
    }

    /** Whether {@code mob} is not to be seen yet: born of a turn that has yet to break, held by the boss that throws it, or last to rise of many. */
    static boolean isUnseen(DefinedEnemyMob mob, int gameTime) {
        HeldBack held = HELD_BACK.get(mob.definition().archetype());
        return mob.appearance().phase().isUnborn() || held != null && held.isHeldBack(mob, gameTime);
    }

    /**
     * How far aside of where it stands {@code mob} is, as it flies there off another body, or as a boss is drawn on its way
     * somewhere through a standstill; none once it has landed.
     */
    static Optional<Vec2> flight(DefinedEnemyMob mob, float x, float y, int gameTime, float into) {
        Optional<Vec2> split = SplitBodies.flight(mob, x, y, gameTime, into);
        BossFlight own = FLIGHTS.get(mob.definition().archetype());
        return split.isPresent() || own == null ? split : own.flight(mob, x, y, gameTime, into);
    }

    /** How far aside a boss {@code scale} big shakes at {@code seconds}, harder and harder until it breaks into its phase. */
    static float shake(DefinedEnemyMob mob, float scale, float seconds) {
        float gathered = BossFight.gathered(mob);
        return gathered >= 1f ? 0f : scale * SHAKE_SHARE * gathered * gathered * (float) Math.sin(seconds * SHAKE_RATE);
    }

    /** What lies under the boss: its light, its waves, and what its own body puts there. */
    List<BossDraw> under(EnemyStatusSpot at, float footY) {
        if (!this.mob.appearance().phase().isFight()) {
            return List.of();
        }
        List<BossDraw> draws = new ArrayList<>();
        // A last phase shows its light whole, on a board its boss lets the light back into as well.
        float night = this.fight.night();
        float dark = this.fight.isLast() ? 1f : night;
        float breath = 1f - BREATH_SHARE * (0.5f + 0.5f * (float) Math.sin(at.seconds() * BREATH_RATE));
        float radius = LIGHT_CELLS * (1f + NIGHT_WIDENS * night) * this.mob.cellSize() * this.lightShare();
        float strength = (LIGHT_LEAST + LIGHT_IN_DARK * dark + NIGHT_STRENGTHENS * night) * breath * at.signAlpha();
        // As it breaks into a phase, its light turns from the phase before's into this one's.
        float changed = this.fight.lightChanged();
        if (changed < 1f) {
            draws.add(new BossLightDraw(this.look, at.x(), footY, radius, false, this.fight.stageBefore(), strength * (1f - changed), at.seconds()));
        }
        if (changed > 0f) {
            draws.add(new BossLightDraw(this.look, at.x(), footY, radius, this.fight.isLast(), this.fight.stage(), strength * changed, at.seconds()));
        }
        // A body that broke off another came with that one's turn, and takes none of its own while it lives.
        if (this.mob.appearance().fight().brokeOffAt().isEmpty() || this.mob.isDead()) {
            this.addTurn(draws, at.x(), footY, BossWaveDraw.Moment.BURSTS);
        }
        if (this.mob.appearance().phase().shown() == 0) {
            this.addWave(draws, BossWaveDraw.Moment.ENTERS, at.x(), footY, ENTERS_CELLS, this.fight.since(Moment.PHASE_BEGAN, WAVES_TICKS) / WAVES_TICKS);
        }
        if (!this.fight.turnsAtBrokenShield()) {
            this.addWave(draws, BossWaveDraw.Moment.SHIELD_BREAKS, at.x(), footY, BREAK_CELLS, this.fight.shieldBroken());
        }
        draws.addAll(this.body().under(this.fight, at, footY));
        return draws;
    }

    /** Its turn into a later phase: what it draws in to it, then what bursts out over the board as {@code bursts}. */
    private void addTurn(List<BossDraw> draws, float x, float footY, BossWaveDraw.Moment bursts) {
        float gathered = BossFight.gathered(this.mob);
        float broken = this.fight.broken();
        if (gathered < 1f) {
            this.addWave(draws, BossWaveDraw.Moment.GATHERS, x, footY, GATHER_CELLS, gathered);
        } else if (broken < 1f) {
            Vec2 from = this.fight.brokeAt(x, footY);
            this.addWave(draws, bursts, (float) from.x(), (float) from.y(), PHASE_CELLS, broken);
        }
    }

    /** How far its light reaches beside that of a whole boss: all it can break into light as much ground as it did. */
    private float lightShare() {
        return this.mob.appearance().fight().brokeOffAt().isEmpty() ? 1f : (float) Math.pow(2, -this.mob.appearance().phase().shown() / 2.0);
    }

    /** Where the badge row over the boss drawn as {@code drawn} stands, as {@link BossBody#badgeRow} says. */
    Vec2 badgeRow(EnemyBodyDraw drawn, float above) {
        return this.body().badgeRow(drawn, above, this.mob.cellSize());
    }

    /** What stands before the boss. */
    List<BossDraw> before(EnemyStatusSpot at, float footY) {
        if (!this.mob.appearance().phase().isFight()) {
            return List.of();
        }
        return this.body().before(this.fight, at, footY);
    }

    /** What shows of a boss that is off the board until those it sent in its place have ended. */
    List<BossDraw> away(float seconds) {
        return this.mob.appearance().phase().isFight() ? this.body().before(this.fight,
                EnemyStatusSpot.of((float) this.mob.getX(), (float) this.mob.getY(), 0f, 1f).seenAt(seconds, 1f), (float) this.mob.getY())
                : List.of();
    }

    /** Which of its bodies an enemy of {@code look} wears. */
    static int wears(DefinedEnemyMob mob, EnemyLook look) {
        return bodyOf(look).wears(mob);
    }

    /** Whether a boss's own body shows the shield on {@code mob}, in place of the egg any enemy's is. */
    static boolean showsShield(DefinedEnemyMob mob) {
        return mob.appearance().phase().isFight()
                && bodyOf(EnemyBodyLooks.lookFor(mob.definition().archetype())).showsShield(mob);
    }

    /** How many ticks after it was killed the collapse of a boss of {@code look} still moves. */
    static int collapseTicks(EnemyLook look) {
        return bodyOf(look).collapseTicks();
    }

    private BossBody body() {
        return bodyOf(this.look);
    }

    /** Whether what a boss of {@code look} has before it stands over the shock on its body. */
    static boolean standsOverShock(EnemyLook look) {
        return STAND_OVER_SHOCK.contains(look);
    }

    private static BossBody bodyOf(EnemyLook look) {
        return BODIES.getOrDefault(look, BossBody.BARE);
    }

    /** What a boss that was killed leaves where it fell: its fall over the whole board. {@code seconds} is the wall clock. */
    List<BossDraw> fallen(float seconds) {
        if (!this.mob.appearance().phase().isFight() || this.mob.fate() != EnemyInspection.Fate.KILLED) {
            return List.of();
        }
        List<BossDraw> draws = new ArrayList<>();
        float x = (float) this.mob.getX();
        float y = (float) this.mob.getY();
        if (this.mob.appearance().fight().goesOn()) {
            if (SplitBodies.breaksApart(this.mob)) {
                this.addTurn(draws, x, y, BossWaveDraw.Moment.BURSTS);
            }
            draws.addAll(this.body().fallen(this.fight, x, y, seconds));
            return draws;
        }
        if (this.mob.appearance().phase().fellStill()) {
            // The turn its fall stands the game still for bursts out as its fall.
            this.addTurn(draws, x, y, BossWaveDraw.Moment.FALLS);
            draws.addAll(this.body().fallen(this.fight, x, y, seconds));
            return draws;
        }
        // What an event of its fall holds the game still for comes first, and its light runs out as play goes on.
        if (this.mob.appearance().phase().stillFor(this.fight.gameTime()).orElse(1f) >= 1f) {
            this.addWave(draws, BossWaveDraw.Moment.FALLS, x, y, PHASE_CELLS, this.fight.since(Moment.DEATH, WAVES_TICKS) / WAVES_TICKS);
        }
        draws.addAll(this.body().fallen(this.fight, x, y, seconds));
        return draws;
    }

    /** The wave of {@code moment}, {@code share} of it over; none before it begins or once it is over. */
    private void addWave(List<BossDraw> draws, BossWaveDraw.Moment moment, float x, float y, float cells, float share) {
        if (share >= 0f && share < 1f) {
            draws.add(new BossWaveDraw(moment, this.look, x, y, cells * this.mob.cellSize(), this.fight.isLast(), share));
        }
    }
}
