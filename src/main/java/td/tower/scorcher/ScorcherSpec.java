package td.tower.scorcher;

import td.effect.EffectKind;
import td.tower.targeting.Reach;
import td.tower.targeting.Viewpoint;

/**
 * Whom the Scorcher may aim at, which fire it pours and what it pours more of: the base rules reshaped by each
 * mechanic it owns. Each {@code withX} is a copy.
 *
 * @param reach         the visible enemies it may aim at
 * @param fire          the pool its stream feeds
 * @param core          the band its Core pours more in, if it has one
 * @param middle        the band its middle pours more in, if it has one
 * @param singe         whether its stream Singes what it touches
 * @param dragonsBreath whether its stream is Dragon's Breath, for the look
 * @param heatstroke     whether a hot burn in the stream dazes its enemy
 * @param meltdown      what each point of an enemy's armor and plating adds to the fuel it takes, 0 for nothing
 * @param meltdownMost  the most its armor and plating may add together
 * @param thermalShock  how much more it pours into a held enemy, 1 for no more
 */
record ScorcherSpec(Reach reach, EffectKind fire, FlameBand core, FlameBand middle, boolean singe,
                    boolean dragonsBreath, boolean heatstroke, float meltdown, float meltdownMost, float thermalShock) {

    /** The nearest visible enemy in range, a plain burn, no bands and no Singe. */
    public static ScorcherSpec from(Viewpoint view) {
        return new ScorcherSpec(Reach.visible(view), EffectKind.BURN, FlameBand.none(), FlameBand.none(), false,
                false, false, 0f, 0f, 1f);
    }

    public ScorcherSpec withFire(EffectKind fire) {
        return new ScorcherSpec(this.reach, fire, this.core, this.middle, this.singe, this.dragonsBreath,
                this.heatstroke, this.meltdown, this.meltdownMost, this.thermalShock);
    }

    public ScorcherSpec withCore(FlameBand core) {
        return new ScorcherSpec(this.reach, this.fire, core, this.middle, this.singe, this.dragonsBreath,
                this.heatstroke, this.meltdown, this.meltdownMost, this.thermalShock);
    }

    public ScorcherSpec withSinge() {
        return new ScorcherSpec(this.reach, this.fire, this.core, this.middle, true, this.dragonsBreath,
                this.heatstroke, this.meltdown, this.meltdownMost, this.thermalShock);
    }

    public ScorcherSpec withMiddle(FlameBand middle) {
        return new ScorcherSpec(this.reach, this.fire, this.core, middle, this.singe, this.dragonsBreath,
                this.heatstroke, this.meltdown, this.meltdownMost, this.thermalShock);
    }

    public ScorcherSpec withDragonsBreath() {
        return new ScorcherSpec(this.reach, this.fire, this.core, this.middle, this.singe, true, this.heatstroke,
                this.meltdown, this.meltdownMost, this.thermalShock);
    }

    public ScorcherSpec withHeatstroke() {
        return new ScorcherSpec(this.reach, this.fire, this.core, this.middle, this.singe, this.dragonsBreath, true,
                this.meltdown, this.meltdownMost, this.thermalShock);
    }

    public ScorcherSpec withMeltdown(float perPoint, float most) {
        return new ScorcherSpec(this.reach, this.fire, this.core, this.middle, this.singe, this.dragonsBreath,
                this.heatstroke, perPoint, most, this.thermalShock);
    }

    public ScorcherSpec withThermalShock(float factor) {
        return new ScorcherSpec(this.reach, this.fire, this.core, this.middle, this.singe, this.dragonsBreath,
                this.heatstroke, this.meltdown, this.meltdownMost, factor);
    }

    /**
     * How many times the cone's Flame it pours into an enemy {@code offAxis} radians off its heading, in a cone
     * {@code halfWidth} radians wide either side: once, and the more of every band that holds it.
     */
    public float flameAt(double offAxis, double halfWidth) {
        return 1f + this.core.moreAt(offAxis, halfWidth) + this.middle.moreAt(offAxis, halfWidth);
    }

    /** How many times the fuel it pours into an enemy with {@code armorAndPlating}. */
    public float meltdownAt(float armorAndPlating) {
        return 1f + Math.min(this.meltdownMost, this.meltdown * armorAndPlating);
    }

    /** The Burning pick its rules carry: the first of them it holds, as only one is ever owned. */
    public BurningPick burningPick() {
        if (this.heatstroke) {
            return BurningPick.HEATSTROKE;
        }
        if (this.meltdown != 0f) {
            return BurningPick.MELTDOWN;
        }
        return this.thermalShock != 1f ? BurningPick.THERMAL_SHOCK : BurningPick.NONE;
    }

    /** Whether its fire is Soulfire. */
    public boolean soulfire() {
        return this.fire == EffectKind.SOULFIRE;
    }
}
