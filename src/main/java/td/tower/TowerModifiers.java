package td.tower;

import td.damage.DamageUnits;
import td.stat.StatModifier;
import td.stat.StatModifiers;

/** Tower content's stat changes, one factory per stat; combine them with {@link StatModifiers#plus}. */
public final class TowerModifiers {

    private TowerModifiers() {
    }

    public static StatModifiers<TowerStat> damagePercent(float fraction) {
        return StatModifiers.of(TowerStat.DAMAGE, StatModifier.percent(fraction));
    }

    /** The damage {@code factor} times as big, after every flat and percent bonus. */
    public static StatModifiers<TowerStat> damageTimes(float factor) {
        return StatModifiers.of(TowerStat.DAMAGE, StatModifier.times(factor));
    }

    public static StatModifiers<TowerStat> range(float cells) {
        return flat(TowerStat.RANGE, cells);
    }

    public static StatModifiers<TowerStat> attackSpeed(float fraction) {
        return flat(TowerStat.ATTACK_SPEED, fraction);
    }

    /** What Frenzy adds, whoever grants it and for however long. */
    public static StatModifiers<TowerStat> frenzy() {
        return attackSpeed(0.30f);
    }

    public static StatModifiers<TowerStat> critChance(float fraction) {
        return flat(TowerStat.CRIT_CHANCE, fraction);
    }

    public static StatModifiers<TowerStat> accuracy(float points) {
        return flat(TowerStat.ACCURACY, points);
    }

    public static StatModifiers<TowerStat> critMultiplier(float bonus) {
        return flat(TowerStat.CRIT_MULTIPLIER, bonus);
    }

    public static StatModifiers<TowerStat> armorPenetrationFlat(float points) {
        return flat(TowerStat.ARMOR_PENETRATION_FLAT, points);
    }

    public static StatModifiers<TowerStat> magicPenetration(float fraction) {
        return flat(TowerStat.MAGIC_PENETRATION, fraction);
    }

    public static StatModifiers<TowerStat> bounty(float fraction) {
        return flat(TowerStat.BOUNTY, fraction);
    }

    public static StatModifiers<TowerStat> disruptionTaken(float factor) {
        return StatModifiers.of(TowerStat.DISRUPTION_TAKEN, StatModifier.times(factor));
    }

    public static StatModifiers<TowerStat> damage(float points) {
        return flat(TowerStat.DAMAGE, DamageUnits.ofPoints(points));
    }

    public static StatModifiers<TowerStat> areaRadius(float cells) {
        return flat(TowerStat.AREA_RADIUS, cells);
    }

    public static StatModifiers<TowerStat> blastEdge(float cells) {
        return flat(TowerStat.BLAST_EDGE, cells);
    }

    public static StatModifiers<TowerStat> projectileSpeed(float cellsPerSecond) {
        return flat(TowerStat.PROJECTILE_SPEED, cellsPerSecond);
    }

    /** A Normal shell's and a Flare's load time {@code fraction} of the reload longer; negative for shorter. */
    public static StatModifiers<TowerStat> normalLoad(float fraction) {
        return flat(TowerStat.NORMAL_LOAD, fraction);
    }

    public static StatModifiers<TowerStat> normalDamage(float points) {
        return flat(TowerStat.NORMAL_DAMAGE, DamageUnits.ofPoints(points));
    }

    public static StatModifiers<TowerStat> heavyBlast(float cells) {
        return flat(TowerStat.HEAVY_BLAST, cells);
    }

    public static StatModifiers<TowerStat> heavyDamage(float points) {
        return flat(TowerStat.HEAVY_DAMAGE, DamageUnits.ofPoints(points));
    }

    public static StatModifiers<TowerStat> secondMissileDamage(float points) {
        return flat(TowerStat.SECOND_MISSILE_DAMAGE, DamageUnits.ofPoints(points));
    }

    public static StatModifiers<TowerStat> shatterDamage(float points) {
        return flat(TowerStat.SHATTER_DAMAGE, DamageUnits.ofPoints(points));
    }

    /** The cone {@code degrees} wider, or narrower when negative. */
    public static StatModifiers<TowerStat> coneWidth(float degrees) {
        return flat(TowerStat.CONE_WIDTH, (float) Math.toRadians(degrees));
    }

    public static StatModifiers<TowerStat> tank(float held) {
        return flat(TowerStat.TANK, held);
    }

    public static StatModifiers<TowerStat> flow(float perSecond) {
        return flat(TowerStat.FLOW, perSecond);
    }

    public static StatModifiers<TowerStat> refill(float perSecond) {
        return flat(TowerStat.REFILL, perSecond);
    }

    public static StatModifiers<TowerStat> revealTime(int ticks) {
        return flat(TowerStat.REVEAL_TIME, ticks);
    }

    public static StatModifiers<TowerStat> tollPace(int ticks) {
        return flat(TowerStat.TOLL_PACE, ticks);
    }

    public static StatModifiers<TowerStat> drag(float share) {
        return flat(TowerStat.DRAG, share);
    }

    public static StatModifiers<TowerStat> dragPerToll(float share) {
        return flat(TowerStat.DRAG_PER_TOLL, share);
    }

    public static StatModifiers<TowerStat> freezeDuration(int ticks) {
        return flat(TowerStat.FREEZE_DURATION, ticks);
    }

    public static StatModifiers<TowerStat> nestCapacity(int missiles) {
        return flat(TowerStat.NEST_CAPACITY, missiles);
    }

    public static StatModifiers<TowerStat> huntRadius(float cells) {
        return flat(TowerStat.HUNT_RADIUS, cells);
    }

    public static StatModifiers<TowerStat> aimStacks(int stacks) {
        return flat(TowerStat.AIM_STACKS, stacks);
    }

    public static StatModifiers<TowerStat> aimStacksPerShot(int stacks) {
        return flat(TowerStat.AIM_STACKS_PER_SHOT, stacks);
    }

    private static StatModifiers<TowerStat> flat(TowerStat stat, float amount) {
        return StatModifiers.of(stat, StatModifier.flat(amount));
    }
}
