package td.tower.sniper;

import td.enemy.EnemyMob;

import java.util.ArrayList;
import java.util.List;

/**
 * One shot and the hops it led to. Every leg is its share of the leg before it, as the shot was fired: what the owned
 * mechanics shaped into the shot goes with every hop, whatever they hold by the time it hops.
 *
 * @param leg    the leg about to fly
 * @param struck the enemies its legs have landed on so far, in order
 */
record ShotChain(SniperShot leg, List<EnemyMob> struck) {

    public ShotChain {
        struck = List.copyOf(struck);
    }

    /** A shot about to be fired, as the owned mechanics shaped it, which has struck no one yet. */
    public static ShotChain of(SniperShot fired) {
        return new ShotChain(fired, List.of());
    }

    /** The same chain once a leg has landed on {@code target}. */
    public ShotChain landedOn(EnemyMob target) {
        List<EnemyMob> after = new ArrayList<>(this.struck);
        after.add(target);
        return new ShotChain(this.leg, after);
    }

    /** The chain of the next hop, which deals {@code share} of the leg before it. */
    public ShotChain hoppedOn(float share) {
        return new ShotChain(this.leg.scaledBy(share), this.struck);
    }

    /** Whether the leg about to land is a hop: one that follows a leg that struck someone. */
    public boolean isHopping() {
        return !this.struck.isEmpty();
    }

    /** How many times it has hopped on from the enemy it was fired at. */
    public int hops() {
        return Math.max(0, this.struck.size() - 1);
    }

    /** Of {@code near}, the enemies a further hop may fly to: none it already struck, and none once it has hopped {@code maxHops} times. */
    public List<EnemyMob> hopTargets(List<EnemyMob> near, int maxHops) {
        if (this.hops() >= maxHops) {
            return List.of();
        }
        return near.stream().filter(enemy -> !this.struck.contains(enemy)).toList();
    }
}
