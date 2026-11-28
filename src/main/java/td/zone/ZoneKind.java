package td.zone;

import td.effect.EffectKind;

import java.util.Optional;

/** What a patch of ground does to the enemies, or the towers, within it. */
public enum ZoneKind {
    /** Feeds the burn of whatever stands on it. */
    BURNING_GROUND(Optional.of(FedPool.BURN), Optional.empty()),
    /** Feeds the poison of what stands on it and holds it tarred. */
    TAR(Optional.of(FedPool.POISON), Optional.of(HeldSlow.TARRED)),
    /** Hits what stands on it with magic and holds it chilled. */
    FROST_GROUND(Optional.empty(), Optional.of(HeldSlow.CHILL)),
    /** Drains the spirit of what stands on it and keeps heals and shields from taking hold. */
    FALLOUT(Optional.empty(), Optional.empty()),
    /** A flare: reveals what walks into it. */
    FLARE(Optional.empty(), Optional.empty()),
    /** Heals what stands on it. */
    HEALING_GROUND(Optional.empty(), Optional.empty()),
    /** Speeds up what stands on it and keeps slows off it. */
    HASTE_GROUND(Optional.empty(), Optional.empty()),
    /** Goes off as a shield on the first enemy to step on it, once it is armed. */
    WARD_MINE(Optional.empty(), Optional.empty()),
    /** Makes the towers inside it miss; it works on towers, not on enemies. */
    BLINDING_FIELD(Optional.empty(), Optional.empty());

    private final Optional<FedPool> pool;
    private final Optional<HeldSlow> slow;
    private final Optional<EffectKind> fuels;
    private final Optional<EffectKind> slows;

    ZoneKind(Optional<FedPool> pool, Optional<HeldSlow> slow) {
        this.pool = pool;
        this.slow = slow;
        this.fuels = pool.map(FedPool::kind);
        this.slows = slow.map(HeldSlow::kind);
    }

    /** Whether each pulse deals its strength at once as magic damage, rather than into a pool. */
    public boolean hitsDirectly() {
        return this == FROST_GROUND;
    }

    /** The slow each pulse holds on, at the strength its pulse gives; empty for ground that slows nothing. */
    public Optional<EffectKind> slows() {
        return this.slows;
    }

    /** The pool each pulse adds its strength to: a burn or a poison; empty for ground that feeds none. */
    public Optional<EffectKind> fuels() {
        return this.fuels;
    }

    Optional<FedPool> pool() {
        return this.pool;
    }

    Optional<HeldSlow> slow() {
        return this.slow;
    }
}
