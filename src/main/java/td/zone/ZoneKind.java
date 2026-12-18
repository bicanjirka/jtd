package td.zone;

import td.effect.EffectKind;

import java.util.Optional;

/** What a patch of ground does to the enemies, or the towers, within it. */
public enum ZoneKind {
    /** Feeds the burn of whatever stands on it. */
    BURNING_GROUND(Optional.of(FedPool.BURN), Optional.empty(), false, Optional.empty()),
    /** Feeds the poison of what stands on it, holds it tarred and withers it. */
    TAR(Optional.of(FedPool.POISON), Optional.of(HeldSlow.TARRED), false, Optional.of(HeldMark.WITHER)),
    /** Hits what stands on it with magic and holds it chilled. */
    FROST_GROUND(Optional.empty(), Optional.of(HeldSlow.CHILL), true, Optional.empty()),
    /** Drains the spirit of what stands on it and keeps heals and shields from taking hold. */
    FALLOUT(Optional.empty(), Optional.empty(), false, Optional.of(HeldMark.DEAD_ZONE)),
    /** A flare: reveals what walks into it. */
    FLARE,
    /** Heals what stands on it. */
    HEALING_GROUND,
    /** Speeds up what stands on it and keeps slows off it. */
    HASTE_GROUND,
    /** Goes off as a shield on the first enemy to step on it, once it is armed. */
    WARD_MINE,
    /** Makes the towers inside it miss; it works on towers, not on enemies. */
    BLINDING_FIELD,
    /** Heals what stands on it and hardens it against magic. */
    HARDENING_GROUND,
    /** Heals what stands on it and puts out its burns. */
    RAIN,
    /** Goes off as a sprint for the first enemy to step on it, once it is armed. */
    PARCEL,
    /** Slows the fire and shortens the reach of the towers inside it; it works on towers, not on enemies. */
    JAMMING_FIELD;

    private final Optional<FedPool> pool;
    private final Optional<HeldSlow> slow;
    private final boolean hitsDirectly;
    private final Optional<HeldMark> mark;
    private final Optional<EffectKind> fuels;
    private final Optional<EffectKind> slows;
    private final Optional<EffectKind> marks;

    /** Ground whose pulse feeds no pool, hits nothing, slows nothing and holds no mark. */
    ZoneKind() {
        this(Optional.empty(), Optional.empty(), false, Optional.empty());
    }

    ZoneKind(Optional<FedPool> pool, Optional<HeldSlow> slow, boolean hitsDirectly, Optional<HeldMark> mark) {
        this.pool = pool;
        this.slow = slow;
        this.hitsDirectly = hitsDirectly;
        this.mark = mark;
        this.fuels = pool.map(FedPool::kind);
        this.slows = slow.map(HeldSlow::kind);
        this.marks = mark.map(HeldMark::kind);
    }

    /** Whether it goes off once, for the first enemy to step on it after it is armed, rather than pulsing. */
    public boolean isMine() {
        return this == WARD_MINE || this == PARCEL;
    }

    /** Whether it works on the towers inside it rather than on the enemies. */
    public boolean facesTowers() {
        return this == BLINDING_FIELD || this == JAMMING_FIELD;
    }

    /** Whether each pulse deals its strength at once as magic damage, rather than into a pool. */
    public boolean hitsDirectly() {
        return this.hitsDirectly;
    }

    /** The slow each pulse holds on, at the strength its pulse gives; empty for ground that slows nothing. */
    public Optional<EffectKind> slows() {
        return this.slows;
    }

    /** The pool each pulse adds its strength to: a burn or a poison; empty for ground that feeds none. */
    public Optional<EffectKind> fuels() {
        return this.fuels;
    }

    /** The mark it holds on whatever stands on it, gone soon after it steps off; empty for ground that holds none. */
    public Optional<EffectKind> marks() {
        return this.marks;
    }

    Optional<FedPool> pool() {
        return this.pool;
    }

    Optional<HeldSlow> slow() {
        return this.slow;
    }

    Optional<HeldMark> mark() {
        return this.mark;
    }
}
