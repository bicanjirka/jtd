package td.effect;

import td.damage.DamageType;
import td.damage.DamageUnits;

import java.util.List;
import java.util.Optional;

/**
 * A shield's pool as the inspector shows it, in points.
 *
 * @param remaining what is left to absorb
 * @param max       the pool it started with
 * @param only      the one damage type every share of it takes; empty where one takes both, and with no shield
 */
public record ShieldGauge(float remaining, float max, Optional<DamageType> only) {

    private static final ShieldGauge NONE = new ShieldGauge(0f, 0f);

    /** A pool that takes both damage types. */
    public ShieldGauge(float remaining, float max) {
        this(remaining, max, Optional.empty());
    }

    public static ShieldGauge none() {
        return NONE;
    }

    /** The pool of {@code shield}, an active shield. */
    static ShieldGauge of(Effect shield) {
        return new ShieldGauge(DamageUnits.inPoints(shield.shieldRemaining()), DamageUnits.inPoints(shield.shieldMax()),
                onlyTaken(shield.shieldShares()));
    }

    /** The one damage type all of {@code shares} take, if they agree on one. */
    static Optional<DamageType> onlyTaken(List<ShieldShare> shares) {
        Optional<DamageType> only = Optional.empty();
        for (ShieldShare share : shares) {
            if (share.restrictedTo().isEmpty() || only.isPresent() && only.get() != share.restrictedTo().get()) {
                return Optional.empty();
            }
            only = share.restrictedTo();
        }
        return only;
    }
}
