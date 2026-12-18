package td.damage;

/**
 * An amount of damage, its {@link DamageType}, whether it is critical, and whether it is lethal. Clamped at zero, so no
 * calculation can produce a healing hit. The amount is in {@link DamageUnits}, not points.
 * <p>
 * A lethal damage has no amount of its own: it takes whatever its target has left, so no figure stands in for "enough
 * to kill". Lethal survives {@link #plus}, {@link #scaledBy} and {@link #cappedAt}.
 * <p>
 * A zero amount is the identity for {@link #plus} whatever either side's type; adding two non-zero
 * damages of different types throws.
 * <p>
 * {@link #critical()} survives {@link #scaledBy} and {@link #cappedAt}, so a resisted critical hit
 * still counts as one.
 */
public record Damage(int amount, DamageType type, boolean critical, boolean lethal) {

    private static final Damage NONE = new Damage(0, DamageType.PHYSICAL);

    public Damage {
        amount = Math.max(0, amount);
    }

    /** A damage of {@code amount}, not lethal. */
    public Damage(int amount, DamageType type, boolean critical) {
        this(amount, type, critical, false);
    }

    /** A non-critical hit. */
    public Damage(int amount, DamageType type) {
        this(amount, type, false);
    }

    public static Damage none() {
        return NONE;
    }

    public static Damage physical(int amount) {
        return new Damage(amount, DamageType.PHYSICAL);
    }

    public static Damage magic(int amount) {
        return new Damage(amount, DamageType.MAGIC);
    }

    public static Damage of(DamageType type, int amount) {
        return new Damage(amount, type);
    }

    /** Damage that kills whatever is left of its target, past armor and everything else but a shield and a floor. */
    public static Damage lethal(DamageType type) {
        return new Damage(0, type, false, true);
    }

    /**
     * @throws IllegalArgumentException if both sides are non-zero and their types differ
     */
    public Damage plus(Damage other) {
        if (this.lethal || other.lethal) {
            return this.lethal ? this : other;
        }
        if (this.amount == 0) {
            return other;
        }
        if (other.amount == 0) {
            return this;
        }
        if (this.type != other.type) {
            throw new IllegalArgumentException("Cannot combine " + this.type + " and " + other.type + " damage");
        }
        return new Damage(this.amount + other.amount, this.type, this.critical || other.critical);
    }

    public Damage scaledBy(float factor) {
        return new Damage(Math.round(this.amount * factor), this.type, this.critical, this.lethal);
    }

    /** Type, critical flag and lethal flag are preserved. */
    public Damage cappedAt(int max) {
        return new Damage(Math.min(this.amount, max), this.type, this.critical, this.lethal);
    }
}
