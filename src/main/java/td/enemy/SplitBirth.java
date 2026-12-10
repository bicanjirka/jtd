package td.enemy;

/**
 * What a body born as another broke apart takes on from it: the fight the two belong to, a phase further on, and a
 * share of its full health.
 */
public record SplitBirth(DefinedEnemyMob parent, float healthShare) {

    /** Its full health in points. */
    int health() {
        return Math.round(this.parent.getMaxHealthPoints() * this.healthShare);
    }

    /** The phase of the fight it is born into. */
    int phase() {
        return this.parent.appearance().phase().reached() + 1;
    }
}
