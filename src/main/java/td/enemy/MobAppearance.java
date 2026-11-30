package td.enemy;

import td.effect.EffectKind;
import td.effect.IceKind;
import td.effect.ShieldGauge;
import td.util.ThreadConfined;

import java.util.OptionalDouble;

/**
 * How one mob appears between the last tick and this one: where it stood a tick ago, how its body is posed, and the
 * levels drawn on it.
 * <p>
 * The mob hands this part out for the frame build, which reads it for every enemy: each query answers from what the
 * mob's parts already hold.
 */
@ThreadConfined(value = ThreadConfined.Owner.GAME_LOOP)
public final class MobAppearance {

    private final BodyPose pose;
    private final float bodyScale;
    private final PathMotion motion;
    private final MobLife life;
    private final MobEffects effects;
    private final MobRecovery recovery;

    MobAppearance(MovementBehavior movement, float bodyScale, PathMotion motion, MobLife life, MobEffects effects,
                  MobRecovery recovery) {
        this.pose = new BodyPose(movement);
        this.bodyScale = bodyScale;
        this.motion = motion;
        this.life = life;
        this.effects = effects;
        this.recovery = recovery;
    }

    /** Where it stood as of the previous tick, the interpolation source; where it stands now at spawn. */
    public double prevX() {
        return this.motion.prevX();
    }

    public double prevY() {
        return this.motion.prevY();
    }

    /** The way its movement turns it: a spin, a swing, or along its path. */
    public double facingRadians() {
        return this.pose.facingRadians(this.life.ticksLived(), this.motion.facingRadians());
    }

    /** The way its path runs where it stands, whatever its movement does to its facing. */
    public double headingRadians() {
        return this.motion.facingRadians();
    }

    /** How far it has walked along its path, {@code interpolationAlpha} of the way from the previous tick to now. */
    public double walked(double interpolationAlpha) {
        return this.motion.walked(interpolationAlpha);
    }

    /** The size it is drawn at: its body scale, swollen if its movement pulses. */
    public float drawScale() {
        return this.pose.drawScale(this.bodyScale, this.life.ticksLived());
    }

    /** How full a fading level or pool is, from 0 to 1; empty for any other kind, or when it isn't active. */
    public OptionalDouble fullness(EffectKind kind) {
        return this.effects.live().fullness(kind);
    }

    /** The active shield's pool, in points. */
    public ShieldGauge shield() {
        return this.effects.live().shieldGauge();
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
