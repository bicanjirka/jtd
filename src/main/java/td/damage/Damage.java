package td.damage;

/**
 * An amount of damage, its {@link DamageType}, whether it is critical, and its {@link Measure}: what its target's
 * reductions make of it. Clamped at zero, so no calculation can produce a healing hit. The amount is in
 * {@link DamageUnits}, not points. True and lethal are one measure, not a flag each: both pass the target's reductions,
 * true damage all but a boss's guard that holds it too, and no damage is both. True damage is no {@link DamageType}: it keeps its type, so whatever answers
 * to the type (a shield, what an enemy counts as taken) treats it as its type.
 * <p>
 * A lethal damage has no amount of its own: it takes whatever its target has left, so no figure stands in for "enough
 * to kill". Lethal survives {@link #plus}, {@link #scaledBy} and {@link #cappedAt}; so does true damage.
 * <p>
 * A zero amount is the identity for {@link #plus} whatever either side's type; adding two non-zero
 * damages of different types, or one true and one not, throws.
 * <p>
 * {@link #critical()} survives {@link #scaledBy} and {@link #cappedAt}, so a resisted critical hit
 * still counts as one.
 */
public record Damage(int amount, DamageType type, boolean critical, Measure measure) {

    private static final Damage NONE = new Damage(0, DamageType.PHYSICAL);

    public Damage {
        amount = Math.max(0, amount);
    }

    /** What its target's reductions make of a damage. */
    public enum Measure {
        /** The crit roll, armor or magic resist, plating or insulation and damage taken all change it. */
        REDUCED,
        /** True damage: nothing rolls on it, and nothing changes it but a boss's guard that holds it too. */
        TRUE,
        /** It takes whatever its target has left, past everything but a shield and a floor. */
        LETHAL
    }

    /** A damage of {@code amount} that its target's reductions change. */
    public Damage(int amount, DamageType type, boolean critical) {
        this(amount, type, critical, Measure.REDUCED);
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
        return new Damage(0, type, false, Measure.LETHAL);
    }

    /** True damage: past its target's reductions but a boss's guard that holds it too; a shield and a floor still hold. */
    public static Damage trueDamage(DamageType type, int amount) {
        return new Damage(amount, type, false, Measure.TRUE);
    }

    public boolean lethal() {
        return this.measure == Measure.LETHAL;
    }

    /** Whether its target's reductions change it: neither true nor lethal. */
    public boolean reducible() {
        return this.measure == Measure.REDUCED;
    }

    /**
     * @throws IllegalArgumentException if both sides are non-zero and their types or measures differ
     */
    public Damage plus(Damage other) {
        if (this.lethal() || other.lethal()) {
            return this.lethal() ? this : other;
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
        if (this.measure != other.measure) {
            throw new IllegalArgumentException("Cannot combine " + this.measure + " and " + other.measure + " damage");
        }
        return new Damage(this.amount + other.amount, this.type, this.critical || other.critical, this.measure);
    }

    public Damage scaledBy(float factor) {
        return new Damage(Math.round(this.amount * factor), this.type, this.critical, this.measure);
    }

    /** Type, critical flag and measure are preserved. */
    public Damage cappedAt(int max) {
        return new Damage(Math.min(this.amount, max), this.type, this.critical, this.measure);
    }
}
