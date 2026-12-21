package td.tower.burst;

/** A fork's spell the player casts, with what it is made of: the Stormcaller's Storm Cloud or the Hexer's Effigy. */
sealed interface BurstSpell {

    /** A Storm Cloud {@code radiusCells} wide for {@code seconds}, a bolt of {@code boltPoints} every {@code paceSeconds}. */
    record Cloud(float boltPoints, float seconds, float paceSeconds, float radiusCells) implements BurstSpell {
    }

    /** An Effigy for {@code seconds}: its enemy loses {@code share} of what those within {@code radiusCells} lose. */
    record Effigy(float seconds, float share, float radiusCells) implements BurstSpell {
    }
}
