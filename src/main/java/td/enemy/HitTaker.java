package td.enemy;

import td.damage.AttackProfile;
import td.damage.Damage;
import td.effect.EffectKind;

/** An enemy as a hit lands on it: the hit itself, and what its defences would make of one. */
public interface HitTaker {

    /**
     * Applies a hit from {@code attacker}: what reached health, which may be less, more (a crit) or
     * nothing, and what a shield absorbed of it. Credit {@link HitResult#credited()}, not the argument.
     */
    HitResult takeHit(Damage damage, AttackProfile attacker);

    /** {@link #takeHit} for a caller that only needs what reached health. */
    default Damage doDamage(Damage damage, AttackProfile attacker) {
        return this.takeHit(damage, attacker).landed();
    }

    /** A hit from an attacker with no crit or penetration. */
    default Damage doDamage(Damage damage) {
        return this.doDamage(damage, AttackProfile.none());
    }

    /** Its armor and its plating now, together, in points. */
    float armorAndPlating();

    /**
     * The share of the fuel {@code attacker} pours into its {@code pool} that comes to burn it: none of a pool its traits
     * keep out, else what its tenacity lets in and its resistances let land now; shields and insulation stay out.
     */
    float burningShare(EffectKind pool, AttackProfile attacker);
}
