package td.enemy;

/**
 * What a mechanic says of the body that takes its mob's place, the mob going as that comes: the health it starts with,
 * fed or spent by how the fight went.
 */
public interface HeirHealth extends MobMechanic {

    /** The points of health the body taking its mob's place starts with, where by its kind and its birth it has {@code health}. */
    int heirHealth(int health);
}
