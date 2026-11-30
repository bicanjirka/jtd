package td.damage;

/**
 * The attacker's side of a hit: crit chance and multiplier, and penetration against armor, magic
 * resist, plating and insulation. It travels with the hit, so whoever lands it (a projectile, a burn tick) never
 * reads it back from the tower.
 * <p>
 * Penetration only lowers positive mitigation, percentage first, then flat, and never below zero.
 *
 * @param critChance              chance in {@code [0, 1]} that the hit is critical
 * @param critMultiplier          a critical hit's damage multiplier
 * @param armorPenetration        fraction of positive armor ignored
 * @param armorPenetrationFlat    armor points ignored after the fraction
 * @param magicPenetration        fraction of positive magic resist ignored
 * @param magicPenetrationFlat    magic resist points ignored after the fraction
 * @param flatPenetration         fraction of plating and insulation ignored
 * @param delivery                whether this is a hit, which can crit, or periodic damage, which never does
 * @param guaranteedCrit          a hit that crits whenever the target's resilience is below 100
 * @param shieldPiercing          which of its hits go through a shield to health
 * @param origin                  who attacks; the tower that lands the hit stamps it
 * @param accuracy                agility points of the target the hit ignores
 * @param aimed                   whether the hit is aimed at one enemy, so that enemy's agility may dodge it
 * @param interrupts              whether a hit that lands breaks what the enemy is casting
 */
public record AttackProfile(float critChance, float critMultiplier, float armorPenetration,
                            float armorPenetrationFlat, float magicPenetration, float magicPenetrationFlat,
                            float flatPenetration, Delivery delivery, boolean guaranteedCrit,
                            ShieldPiercing shieldPiercing, AttackOrigin origin,
                            float accuracy, boolean aimed, boolean interrupts) {

    public static final float DEFAULT_CRIT_MULTIPLIER = 2f;

    private static final AttackProfile NONE = new AttackProfile(0f, DEFAULT_CRIT_MULTIPLIER, 0f, 0f, 0f, 0f, 0f, Delivery.HIT, false, ShieldPiercing.NONE, AttackOrigin.none(), 0f, false, false);

    /** Never crits and penetrates nothing. */
    public static AttackProfile none() {
        return NONE;
    }

    public static AttackProfile critChance(float critChance) {
        return NONE.withCritChance(critChance);
    }

    public AttackProfile withCritChance(float critChance) {
        return new AttackProfile(critChance, this.critMultiplier, this.armorPenetration, this.armorPenetrationFlat,
                this.magicPenetration, this.magicPenetrationFlat, this.flatPenetration, this.delivery, this.guaranteedCrit,
                this.shieldPiercing, this.origin,
                this.accuracy, this.aimed, this.interrupts);
    }

    public AttackProfile withCritMultiplier(float critMultiplier) {
        return new AttackProfile(this.critChance, critMultiplier, this.armorPenetration, this.armorPenetrationFlat,
                this.magicPenetration, this.magicPenetrationFlat, this.flatPenetration, this.delivery, this.guaranteedCrit,
                this.shieldPiercing, this.origin,
                this.accuracy, this.aimed, this.interrupts);
    }

    public AttackProfile withArmorPenetration(float fraction, float flat) {
        return new AttackProfile(this.critChance, this.critMultiplier, fraction, flat, this.magicPenetration,
                this.magicPenetrationFlat, this.flatPenetration, this.delivery, this.guaranteedCrit,
                this.shieldPiercing, this.origin,
                this.accuracy, this.aimed, this.interrupts);
    }

    public AttackProfile withMagicPenetration(float fraction, float flat) {
        return new AttackProfile(this.critChance, this.critMultiplier, this.armorPenetration,
                this.armorPenetrationFlat, fraction, flat, this.flatPenetration, this.delivery, this.guaranteedCrit,
                this.shieldPiercing, this.origin,
                this.accuracy, this.aimed, this.interrupts);
    }

    public AttackProfile withFlatPenetration(float fraction) {
        return new AttackProfile(this.critChance, this.critMultiplier, this.armorPenetration,
                this.armorPenetrationFlat, this.magicPenetration, this.magicPenetrationFlat, fraction, this.delivery, this.guaranteedCrit,
                this.shieldPiercing, this.origin,
                this.accuracy, this.aimed, this.interrupts);
    }

    /** The same attack, ignoring all of the target's armor and plating. */
    public AttackProfile pastArmorAndPlating() {
        return this.withArmorPenetration(1f, 0f).withFlatPenetration(1f);
    }

    /** The same attack as periodic damage: it never crits. */
    public AttackProfile asPeriodic() {
        return new AttackProfile(this.critChance, this.critMultiplier, this.armorPenetration,
                this.armorPenetrationFlat, this.magicPenetration, this.magicPenetrationFlat, this.flatPenetration,
                Delivery.PERIODIC, this.guaranteedCrit, this.shieldPiercing, this.origin,
                this.accuracy, this.aimed, this.interrupts);
    }

    /** A hit that crits whenever the target is not crit-immune; its size still shrinks with resilience. */
    public AttackProfile withGuaranteedCrit() {
        return new AttackProfile(this.critChance, this.critMultiplier, this.armorPenetration,
                this.armorPenetrationFlat, this.magicPenetration, this.magicPenetrationFlat, this.flatPenetration,
                this.delivery, true, this.shieldPiercing, this.origin,
                this.accuracy, this.aimed, this.interrupts);
    }

    /** The same attack, unable to crit however it was primed. */
    public AttackProfile withoutCrits() {
        return new AttackProfile(0f, this.critMultiplier, this.armorPenetration,
                this.armorPenetrationFlat, this.magicPenetration, this.magicPenetrationFlat, this.flatPenetration,
                this.delivery, false, this.shieldPiercing, this.origin, this.accuracy, this.aimed, this.interrupts);
    }

    /** Adds {@code bonus} to the crit multiplier, so several sources stack instead of overwriting. */
    public AttackProfile withCritDamageBonus(float bonus) {
        return this.withCritMultiplier(this.critMultiplier + bonus);
    }

    /** The same attack, from {@code origin}. */
    public AttackProfile withOrigin(AttackOrigin origin) {
        return new AttackProfile(this.critChance, this.critMultiplier, this.armorPenetration,
                this.armorPenetrationFlat, this.magicPenetration, this.magicPenetrationFlat, this.flatPenetration,
                this.delivery, this.guaranteedCrit, this.shieldPiercing, origin, this.accuracy, this.aimed, this.interrupts);
    }

    /**
     * The same attack as Shadow damage: every hit goes through a shield to health and ignores all plating and
     * insulation; armor and magic resist still hold.
     */
    public AttackProfile asShadow() {
        return new AttackProfile(this.critChance, this.critMultiplier, this.armorPenetration,
                this.armorPenetrationFlat, this.magicPenetration, this.magicPenetrationFlat, 1f,
                this.delivery, this.guaranteedCrit, ShieldPiercing.ALL, this.origin,
                this.accuracy, this.aimed, this.interrupts);
    }

    /** Whether a hit from this attack goes through a shield to health. */
    public boolean piercesShields() {
        return this.shieldPiercing == ShieldPiercing.ALL;
    }

    public AttackProfile withAccuracy(float accuracy) {
        return new AttackProfile(this.critChance, this.critMultiplier, this.armorPenetration,
                this.armorPenetrationFlat, this.magicPenetration, this.magicPenetrationFlat, this.flatPenetration,
                this.delivery, this.guaranteedCrit, this.shieldPiercing, this.origin, accuracy,
                this.aimed, this.interrupts);
    }

    /** The same hit aimed at one enemy, which that enemy's agility may dodge. */
    public AttackProfile asAimed() {
        return new AttackProfile(this.critChance, this.critMultiplier, this.armorPenetration,
                this.armorPenetrationFlat, this.magicPenetration, this.magicPenetrationFlat, this.flatPenetration,
                this.delivery, this.guaranteedCrit, this.shieldPiercing, this.origin,
                this.accuracy, true, this.interrupts);
    }

    /** The same attack, whose hits break what the enemy they land on is casting. */
    public AttackProfile interrupting() {
        return new AttackProfile(this.critChance, this.critMultiplier, this.armorPenetration,
                this.armorPenetrationFlat, this.magicPenetration, this.magicPenetrationFlat, this.flatPenetration,
                this.delivery, this.guaranteedCrit, this.shieldPiercing, this.origin, this.accuracy, this.aimed, true);
    }

    /** {@code mitigation} after this attacker's penetration for {@code type}. */
    public float penetrate(DamageType type, float mitigation) {
        if (mitigation <= 0f) {
            return mitigation;
        }
        float fraction = type == DamageType.PHYSICAL ? this.armorPenetration : this.magicPenetration;
        float flat = type == DamageType.PHYSICAL ? this.armorPenetrationFlat : this.magicPenetrationFlat;
        return Math.max(0f, mitigation * (1f - fraction) - flat);
    }

    /** {@code reduction}, a plating or insulation, after this attacker's flat penetration. */
    public float penetrateFlatReduction(float reduction) {
        return reduction * Math.max(0f, 1f - this.flatPenetration);
    }
}
