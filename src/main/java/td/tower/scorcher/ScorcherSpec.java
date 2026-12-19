package td.tower.scorcher;

import td.tower.targeting.Reach;
import td.tower.targeting.Viewpoint;

/**
 * Whom the Scorcher may aim at, which fuel it pours and what it pours more of: the base rules reshaped by each
 * mechanic it owns. Each {@code withX} is a copy.
 *
 * @param reach     the visible enemies it may aim at
 * @param fuel      what its tank holds and its stream puts on an enemy
 * @param hold      how its breath holds the enemy it streams at once that walks out of reach
 * @param followUp  what its captive's follow-up adds to the stream
 * @param aftermath what its captive's fire does once it is over
 * @param core      the band its Core pours more in, if it has one
 * @param middle    the band its middle pours more in, if it has one
 * @param singe     how many stacks its stream's share of Singe is worth; 0 for none
 */
record ScorcherSpec(Reach reach, ScorcherFuel fuel, PreyHold hold, CaptiveFollowUp followUp, Aftermath aftermath, FlameBand core,
                    FlameBand middle, int singe) {

    /** The nearest visible enemy in range, on Oil, no follow-up, no bands and no Singe. */
    public static ScorcherSpec from(Viewpoint view) {
        return new ScorcherSpec(Reach.visible(view), ScorcherFuel.OIL, PreyHold.none(), CaptiveFollowUp.none(), Aftermath.none(),
                FlameBand.none(), FlameBand.none(), 0);
    }

    public ScorcherSpec withFuel(ScorcherFuel fuel, PreyHold hold) {
        return new ScorcherSpec(this.reach, fuel, hold, this.followUp, this.aftermath, this.core, this.middle, this.singe);
    }

    public ScorcherSpec withFollowUp(CaptiveFollowUp followUp) {
        return new ScorcherSpec(this.reach, this.fuel, this.hold, followUp, this.aftermath, this.core, this.middle, this.singe);
    }

    public ScorcherSpec withAftermath(Aftermath aftermath) {
        return new ScorcherSpec(this.reach, this.fuel, this.hold, this.followUp, aftermath, this.core, this.middle, this.singe);
    }

    public ScorcherSpec withCore(FlameBand core) {
        return new ScorcherSpec(this.reach, this.fuel, this.hold, this.followUp, this.aftermath, core, this.middle, this.singe);
    }

    public ScorcherSpec withMiddle(FlameBand middle) {
        return new ScorcherSpec(this.reach, this.fuel, this.hold, this.followUp, this.aftermath, this.core, middle, this.singe);
    }

    /** Its stream's share of Singe worth {@code stacks}, or what it was worth if that is more. */
    public ScorcherSpec withSinge(int stacks) {
        return new ScorcherSpec(this.reach, this.fuel, this.hold, this.followUp, this.aftermath, this.core, this.middle,
                Math.max(this.singe, stacks));
    }

    /** Whether its stream Singes what it touches. */
    public boolean singes() {
        return this.singe > 0;
    }

    /**
     * How many times the cone's Flame it pours into an enemy {@code offAxis} radians off its heading, in a cone
     * {@code halfWidth} radians wide either side: once, and the more of every band that holds it.
     */
    public float flameAt(double offAxis, double halfWidth) {
        return 1f + this.core.moreAt(offAxis, halfWidth) + this.middle.moreAt(offAxis, halfWidth);
    }
}
