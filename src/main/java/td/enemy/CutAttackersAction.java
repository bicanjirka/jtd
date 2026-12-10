package td.enemy;

/**
 * Cuts off the towers that hurt its caster most: one for each {@code agilityPerTower} of agility the caster has, at most
 * {@code most}.
 */
public record CutAttackersAction(float agilityPerTower, int most, int ticks) implements FreezeTowersAction {

    @Override
    public boolean answersAttackers() {
        return true;
    }

    /** How many it cuts off at {@code agility}. */
    int towersAt(float agility) {
        return Math.clamp((long) (agility / this.agilityPerTower), 0, this.most);
    }
}
