package td.damage;

/**
 * How much damage has landed, in units: of each type, and how much of each type was true damage, which is part of its
 * type's sum. Combines by adding; {@link #none()} is the identity.
 */
public record DamageCount(long physical, long magic, long truePhysical, long trueMagic) {

    private static final DamageCount NONE = new DamageCount(0L, 0L, 0L, 0L);

    public static DamageCount none() {
        return NONE;
    }

    /** {@code all} the damage by type, {@code pure} being the part of it that was true. */
    public static DamageCount of(DamageMix all, DamageMix pure) {
        return new DamageCount(all.physical(), all.magic(), pure.physical(), pure.magic());
    }

    /** This count and {@code amount} more of {@code type}, true damage if it was {@code pure}. */
    DamageCount plus(DamageType type, int amount, boolean pure) {
        int pureAmount = pure ? amount : 0;
        return switch (type) {
            case PHYSICAL -> new DamageCount(this.physical + amount, this.magic, this.truePhysical + pureAmount, this.trueMagic);
            case MAGIC -> new DamageCount(this.physical, this.magic + amount, this.truePhysical, this.trueMagic + pureAmount);
        };
    }

    /** All of it by type, true damage under its own. */
    public DamageMix mix() {
        return new DamageMix(this.physical, this.magic);
    }

    /** The true damage of it by type. */
    public DamageMix pure() {
        return new DamageMix(this.truePhysical, this.trueMagic);
    }
}
