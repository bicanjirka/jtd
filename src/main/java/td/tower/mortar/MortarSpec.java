package td.tower.mortar;

import td.tower.targeting.Reach;
import td.tower.targeting.Viewpoint;

/**
 * Whom the Mortar may shell and how its magazine draws, what a Heavy and a payload add, how many shells one firing
 * loads, whether it leads its target and what a shell's landing does past its hit: the base rules reshaped by each
 * mechanic it owns. Each {@code withX} is a copy.
 *
 * @param reach       the enemies it may fire at
 * @param magazine    how a new shell is drawn
 * @param heavy       what a Heavy shell adds
 * @param payload     how far a payload's blast and ground grow
 * @param volley      how many shells a firing loads
 * @param leadsTarget whether it aims where the enemy will be when the shell lands
 * @param landing     the Crack a landing leaves, its aftershock and the shells a Flare calls
 */
public record MortarSpec(Reach reach, MagazineSpec magazine, HeavyRider heavy, PayloadSpec payload, VolleySpec volley,
                         boolean leadsTarget, LandingSpec landing) {

    /** The stacks a Deep Crack shell's share of Crack is worth. */
    public static final int DEEP_CRACK_STACKS = 2;

    /** The visible enemies in range, a magazine of Normals and Heavies, one shell a firing, no Crack. */
    public static MortarSpec from(Viewpoint view) {
        return new MortarSpec(Reach.visible(view), MagazineSpec.standard(), HeavyRider.NONE, PayloadSpec.none(),
                VolleySpec.single(), false, LandingSpec.none());
    }

    public MortarSpec withReach(Reach reach) {
        return new MortarSpec(reach, this.magazine, this.heavy, this.payload, this.volley, this.leadsTarget,
                this.landing);
    }

    public MortarSpec withMagazine(MagazineSpec magazine) {
        return new MortarSpec(this.reach, magazine, this.heavy, this.payload, this.volley, this.leadsTarget,
                this.landing);
    }

    public MortarSpec withHeavy(HeavyRider heavy) {
        return new MortarSpec(this.reach, this.magazine, heavy, this.payload, this.volley, this.leadsTarget,
                this.landing);
    }

    public MortarSpec withPayload(PayloadSpec payload) {
        return new MortarSpec(this.reach, this.magazine, this.heavy, payload, this.volley, this.leadsTarget,
                this.landing);
    }

    public MortarSpec withVolley(VolleySpec volley) {
        return new MortarSpec(this.reach, this.magazine, this.heavy, this.payload, volley, this.leadsTarget,
                this.landing);
    }

    public MortarSpec withLeadingTheTarget() {
        return new MortarSpec(this.reach, this.magazine, this.heavy, this.payload, this.volley, true, this.landing);
    }

    MortarSpec withLanding(LandingSpec landing) {
        return new MortarSpec(this.reach, this.magazine, this.heavy, this.payload, this.volley, this.leadsTarget,
                landing);
    }

    /** Each shell's share of Crack worth at least {@code stacks}, before anything multiplies it. */
    public MortarSpec withCrackStacks(int stacks) {
        return this.withLanding(this.landing.withCrackStacks(stacks));
    }

    /** The stacks each shell's share of Crack is worth; none for a Mortar that doesn't crack. */
    public int crackStacks() {
        return this.landing.cracks();
    }
}
