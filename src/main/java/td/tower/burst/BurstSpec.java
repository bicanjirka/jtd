package td.tower.burst;

import td.damage.Damage;
import td.damage.DamageUnits;
import td.tower.targeting.Reach;
import td.tower.targeting.Viewpoint;

/**
 * Whom the Burst may aim at, what its passive is, how its Arc runs, how its hexes bite and how fast its stones earn its
 * currency: the base rules reshaped by each mechanic it owns. Each {@code withX} is a copy.
 *
 * @param reach         the enemies it may aim at
 * @param passive       what its stones leave on the enemies they damage
 * @param stackPoints   the magic damage one of the passive's stacks deals as it settles, in points
 * @param arc           how a charged stone's Arc runs
 * @param hexes         how its hexes bite
 * @param damagePerUnit the damage its stones and its passive deal for one unit of its currency, in points
 * @param spellsMark    whether what a spell hits or hexes is left Vulnerable
 * @param mostStacks    the most of its passive's stacks one enemy carries
 * @param barsStartFull whether its spell bars start a wave full
 */
record BurstSpec(Reach reach, Passive passive, float stackPoints, ArcSpec arc, HexSpec hexes, float damagePerUnit,
                 boolean spellsMark, int mostStacks, boolean barsStartFull) {

    /** The visible enemies in range, no passive, the bare Arc and hexes, one stack an enemy and bars that start low. */
    public static BurstSpec from(Viewpoint view) {
        return new BurstSpec(Reach.visible(view), Passive.NONE, 0f, ArcSpec.bare(), HexSpec.bare(),
                ChargeRate.DAMAGE_PER_UNIT, false, 1, false);
    }

    /** Its stones leave {@code passive}, each stack of which deals {@code points} points as it settles. */
    public BurstSpec withPassive(Passive passive, float points) {
        return new BurstSpec(this.reach, passive, points, this.arc, this.hexes, this.damagePerUnit, this.spellsMark,
                this.mostStacks, this.barsStartFull);
    }

    public BurstSpec withArc(ArcSpec arc) {
        return new BurstSpec(this.reach, this.passive, this.stackPoints, arc, this.hexes, this.damagePerUnit, this.spellsMark,
                this.mostStacks, this.barsStartFull);
    }

    public BurstSpec withHexes(HexSpec hexes) {
        return new BurstSpec(this.reach, this.passive, this.stackPoints, this.arc, hexes, this.damagePerUnit, this.spellsMark,
                this.mostStacks, this.barsStartFull);
    }

    /** What a spell hits or hexes is left Vulnerable. */
    public BurstSpec withSpellsMarking() {
        return new BurstSpec(this.reach, this.passive, this.stackPoints, this.arc, this.hexes, this.damagePerUnit, true,
                this.mostStacks, this.barsStartFull);
    }

    /** Earns a unit for {@code points} of damage, if that is faster than it earns now. */
    public BurstSpec withDamagePerUnitAtMost(float points) {
        return new BurstSpec(this.reach, this.passive, this.stackPoints, this.arc, this.hexes, Math.min(this.damagePerUnit, points),
                this.spellsMark, this.mostStacks, this.barsStartFull);
    }

    /** One enemy carries up to {@code most} of its passive's stacks, if that is more than it carries now. */
    public BurstSpec withMostStacksAtLeast(int most) {
        return new BurstSpec(this.reach, this.passive, this.stackPoints, this.arc, this.hexes, this.damagePerUnit, this.spellsMark,
                Math.max(this.mostStacks, most), this.barsStartFull);
    }

    /** Its spell bars start a wave full. */
    public BurstSpec withBarsStartingFull() {
        return new BurstSpec(this.reach, this.passive, this.stackPoints, this.arc, this.hexes, this.damagePerUnit, this.spellsMark,
                this.mostStacks, true);
    }

    /** What {@code stacks} of its passive deal as they settle, in one hit. */
    Damage settling(int stacks) {
        return Damage.magic(DamageUnits.ofPoints(this.stackPoints * stacks));
    }
}
