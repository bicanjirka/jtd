package td.enemy;

/**
 * A shot's hold on the one cast it will break, which keeps every other shot that breaks casts off it. The shot lets go
 * once it arrives: had it broken the cast, the break it set off keeps the others off, and had it not, another may try.
 */
@FunctionalInterface
public interface CastClaim {

    /** Lets go of the cast it held; nothing once that cast has ended. */
    void release();

    /** The hold of a shot that claimed no cast. */
    static CastClaim none() {
        return () -> {
        };
    }
}
