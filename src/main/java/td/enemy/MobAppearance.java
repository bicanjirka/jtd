package td.enemy;

import td.board.BoardGeometry;
import td.damage.DamageMix;
import td.effect.ActiveEffects;
import td.effect.EffectKind;
import td.effect.IceKind;
import td.effect.ShieldGauge;
import td.path.ArcLengthPath;
import td.path.Lane;
import td.path.Vec2;
import td.util.ThreadConfined;
import td.world.LoadedLevel;
import td.world.PathRuntime;

import java.util.List;
import java.util.Optional;
import java.util.OptionalDouble;
import java.util.OptionalInt;
import java.util.Set;
import java.util.function.Supplier;

/**
 * How one mob appears between the last tick and this one: where it stood a tick ago, its heading and stride, and the
 * levels drawn on it.
 * <p>
 * The mob hands this part out for the frame build, which reads it for every enemy: each query answers from what the
 * mob's parts already hold.
 */
@ThreadConfined(value = ThreadConfined.Owner.GAME_LOOP)
public final class MobAppearance {

    private final PathMotion motion;
    private final MobLife life;
    private final MobEffects effects;
    private final MobRecovery recovery;
    private final MobMoments moments;
    private final MobAbilities abilities;
    private final MobMechanics mechanics;
    private final Supplier<LoadedLevel> level;

    MobAppearance(PathMotion motion, MobLife life, MobEffects effects, MobRecovery recovery, MobMoments moments,
                  MobAbilities abilities, MobMechanics mechanics, Supplier<LoadedLevel> level) {
        this.motion = motion;
        this.life = life;
        this.effects = effects;
        this.recovery = recovery;
        this.moments = moments;
        this.abilities = abilities;
        this.mechanics = mechanics;
        this.level = level;
    }

    /** What it keeps as {@code type} of its fight, if it keeps any. */
    public <T extends MobMechanic> Optional<T> mechanic(Class<T> type) {
        return this.mechanics.find(type);
    }

    /** Those it sends in its place, and whether it is away. */
    public MobErrand errand() {
        return this.life.errand();
    }

    /** The damage that has reached its health. */
    public DamageMix taken() {
        return this.life.taken();
    }

    /** How near its ability told as {@code term} is to firing, 0 to 1 as it does; 0 for a mob that has none. */
    public float waited(AbilityTerm term) {
        return this.abilities.waited(term, this.phase().reached());
    }

    /** What became of the bodies it called. */
    public CalledTally called() {
        return this.life.called();
    }

    /** The bodies it called that are still listed, dead ones too, in the order they came. */
    public List<DefinedEnemyMob> calledBodies() {
        return this.life.calledBodies();
    }

    /** Which phase of its fight it shows, if it is a boss. */
    public MobPhase phase() {
        return this.life.phase();
    }

    /** The fight it is a body of, if it is a boss, which may go on in others. */
    public MobFight fight() {
        return this.life.fight();
    }

    /**
     * The kinds of effect it shows: while it gathers itself for a later phase those it had as the turn began, so what
     * the phase did to them shows as it breaks into it.
     */
    public Set<EffectKind> effects() {
        return this.phase().isGathering() ? this.moments.lastObserved() : this.effects.live().activeKinds();
    }

    /**
     * Whether it had {@code kind} {@code ticks} live ticks before the last, in the phase it shows: a later one begins
     * with none behind it. Told only of a mob whose fight has phases.
     */
    public boolean hadEffect(EffectKind kind, int ticks) {
        return this.moments.past().had(kind, ticks) && (this.phase().isGathering() || ticks < this.moments.ticksInPhase());
    }

    /** The board it walks on. */
    public BoardGeometry board() {
        return this.motion.board();
    }

    /** Where it stood as of the previous tick, the interpolation source; where it stands now at spawn. */
    public double prevX() {
        return this.motion.prevX();
    }

    public double prevY() {
        return this.motion.prevY();
    }

    /** Where it took off, in board pixels, while it flies a cut of its lane; empty while it walks. */
    public Optional<Vec2> tookOffAt() {
        return this.motion.tookOffAt();
    }

    /** The way its path runs where it stands. */
    public double headingRadians() {
        return this.motion.facingRadians();
    }

    /** How far it has walked along its path, {@code interpolationAlpha} of the way from the previous tick to now. */
    public double walked(double interpolationAlpha) {
        return this.motion.walked(interpolationAlpha);
    }

    /** How far it had walked as of {@code ticks} ticks before this one; told only of a mob whose fight has phases. */
    public double walkedBefore(int ticks) {
        return this.moments.past().walkedBefore(ticks);
    }

    /** Where it stood {@code distance} back along its path, or where the piece of it that it is on begins if that is nearer. */
    public Vec2 stoodBack(double distance) {
        return this.motion.positionAfter(-distance);
    }

    /** How far a turn of time {@code ticks} back would take it back now. */
    public double stepsBack(int ticks) {
        return this.motion.stepsBack(ticks);
    }

    /**
     * The share of its full health the turn of time it winds up will leave it with, as {@link MobRecovery#turnsBackTo}
     * says; empty while it winds up none.
     */
    public OptionalDouble turnsBackTo() {
        return this.life.isDead() ? OptionalDouble.empty() : this.recovery.turnsBackTo(this.moments.casting(), this.life);
    }

    /** How far it was taken back the last time time was turned back for it. */
    public double turnedBackBy() {
        return this.motion.turnedBackBy();
    }

    /** Every enemy alive and on the board, itself among them if it is: what a turn of time it casts reaches. */
    public List<DefinedEnemyMob> allOnBoard() {
        return this.life.board();
    }

    /** How far along its course it appeared. */
    public double bornAt() {
        return this.motion.startDistance();
    }

    /** What it walks, in as many pieces as it crosses between; empty for one that holds where it stands. */
    public Optional<ArcLengthPath> course() {
        return this.motion.course();
    }

    /** Where every lane of its level runs now, its own among them, but those too short to have a course. */
    public List<ArcLengthPath> laneCourses() {
        return this.level.get().paths().stream().map(PathRuntime::lane).map(Lane::course).flatMap(Optional::stream).toList();
    }

    /** Its lane as it walks it, which the level's may differ from once a wall has come down behind it. */
    public Lane lane() {
        return this.motion.lane();
    }

    /** The piece of its course it is on, the first being 0; while it crosses, the one it will be back on. */
    public int piece() {
        return this.motion.piece();
    }

    /** Whether it is more than half way along that piece. */
    public boolean isPastHalfOfPiece() {
        return this.motion.isPastHalfOfPiece();
    }

    /** How far into that piece it is, which is as far back as an overlay along its road may reach. */
    public double walkedInPiece() {
        return this.motion.walkedInPiece();
    }

    /** How full a fading level or pool is, from 0 to 1; empty for any other kind, or when it isn't active. */
    public OptionalDouble fullness(EffectKind kind) {
        return this.effects.live().fullness(kind);
    }

    /** The active shield's pool, in points. */
    public ShieldGauge shield() {
        return this.effects.live().shieldGauge();
    }

    /**
     * The share of its clock the active {@code kind} has left, from 0 to 1: how near it is to ending, or to losing its
     * next stack. {@code 1} for a kind that runs down on no clock, and for one that isn't active.
     */
    public float timeLeftShare(EffectKind kind) {
        ActiveEffects live = this.effects.live();
        OptionalInt left = live.remainingTicks(kind);
        OptionalInt clock = live.clockTicks(kind);
        if (left.isEmpty() || clock.isEmpty() || clock.getAsInt() <= 0) {
            return 1f;
        }
        return Math.clamp((float) left.getAsInt() / clock.getAsInt(), 0f, 1f);
    }

    /** The last hit a shield of its took, also once that shield is gone. */
    public ShieldHit lastShieldHit() {
        return this.moments.lastShieldHit();
    }

    /** What its freeze is made of, or the last one's once it thawed. */
    public IceKind lastIce() {
        return this.effects.lastIce();
    }

    /**
     * The share of its full health coming back each second, whatever the source; {@code 0} once dead, and whenever
     * {@link MobRecovery#healingPerSecond} says nothing comes back.
     */
    public float healingPerSecond() {
        return this.life.isDead() ? 0f : this.recovery.healingPerSecond();
    }
}
