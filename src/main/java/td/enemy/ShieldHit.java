package td.enemy;

import td.damage.DamageType;

import java.util.Optional;

/**
 * The last hit a shield took, which outlasts the shield it broke.
 *
 * @param share the share of the shield's full amount it took, from 0 to 1
 * @param only  the one damage type the shield took; empty for one that took both
 */
public record ShieldHit(float share, Optional<DamageType> only) {

    private static final ShieldHit NONE = new ShieldHit(0f, Optional.empty());

    /** No shield of its was hit yet. */
    public static ShieldHit none() {
        return NONE;
    }
}
