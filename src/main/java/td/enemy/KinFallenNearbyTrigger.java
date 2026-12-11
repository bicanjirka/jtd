package td.enemy;

/**
 * Fires on each tick a {@code kinId} is killed within {@code radiusCells} of this mob; kin that fall together fire it
 * once.
 */
public record KinFallenNearbyTrigger(String kinId, float radiusCells) implements AbilityTrigger {

    public KinFallenNearbyTrigger {
        if (radiusCells <= 0f) {
            throw new IllegalArgumentException("A kin's fall must be heard from some way off, was " + radiusCells);
        }
    }

    @Override
    public Occasion occasion() {
        return Occasion.EVENT;
    }
}
