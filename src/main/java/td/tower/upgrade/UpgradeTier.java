package td.tower.upgrade;

import td.stat.StatModifiers;
import td.tower.TowerStat;
import td.tower.proc.HitBonus;
import td.tower.proc.Proc;

import java.util.ArrayList;
import java.util.List;

/**
 * One tier of a tree, a row of upgrades that opens from the bottom up: once the tier below is open, it opens by itself
 * when its tower has {@code xp} XP.
 * <p>
 * Its {@code bonus}, any number of stats, its {@code perks}, procs, its {@code hitBonuses}, and, when it
 * {@code bringsMechanics}, what the tower's mechanic catalogue lists under its node, are the tower's own: the tier's own node carries them, and the tower
 * holds them from the moment its XP opens the tier, whatever it buys there, and keeps them. Selling pays nothing back
 * for them. Tier 0's are the tower's from the moment it is built.
 */
public record UpgradeTier(int xp, StatModifiers<TowerStat> bonus, List<Proc> perks, List<HitBonus> hitBonuses,
                          boolean bringsMechanics) {

    /** The XP that opens Tier IV in every tree. */
    public static final int TIER_FOUR_XP = 350;

    private static final UpgradeTier OPEN = new UpgradeTier(0, StatModifiers.none(), List.of(), List.of(), false);
    private static final List<UpgradeTier> STANDARD = List.of(OPEN, gated(60), gated(120), gated(200),
            gated(TIER_FOUR_XP));

    public UpgradeTier {
        if (xp < 0) {
            throw new IllegalArgumentException("A tier's gate is never negative: XP " + xp);
        }
        perks = List.copyOf(perks);
        hitBonuses = List.copyOf(hitBonuses);
    }

    /** Tier 0: open from the moment the tower is built. */
    public static UpgradeTier open() {
        return OPEN;
    }

    /** A tier that opens at {@code xp} XP. */
    public static UpgradeTier gated(int xp) {
        return new UpgradeTier(xp, StatModifiers.none(), List.of(), List.of(), false);
    }

    /** The same gate, with {@code bonus} for the tower once its XP opens the tier. */
    public UpgradeTier withBonus(StatModifiers<TowerStat> bonus) {
        return new UpgradeTier(this.xp, bonus, this.perks, this.hitBonuses, this.bringsMechanics);
    }

    /** The same gate, with {@code perk}, called {@code name}, among what the tower holds once its XP opens the tier. */
    public UpgradeTier withPerk(String name, Proc perk) {
        List<Proc> next = new ArrayList<>(this.perks);
        next.add(perk.named(name));
        return new UpgradeTier(this.xp, this.bonus, next, this.hitBonuses, this.bringsMechanics);
    }

    /** The same gate, with {@code bonus} among the hit bonuses the tower holds once its XP opens the tier. */
    public UpgradeTier withHitBonus(HitBonus bonus) {
        List<HitBonus> next = new ArrayList<>(this.hitBonuses);
        next.add(bonus);
        return new UpgradeTier(this.xp, this.bonus, this.perks, next, this.bringsMechanics);
    }

    /**
     * The same gate, whose own node brings what the tower's mechanic catalogue lists under it
     * ({@link UpgradeTree#tierNodeId(int)}), as a bought node brings its own.
     */
    public UpgradeTier withMechanics() {
        return new UpgradeTier(this.xp, this.bonus, this.perks, this.hitBonuses, true);
    }

    /** Whether it gives the tower anything of its own: a bonus, a perk, a hit bonus or mechanics. */
    public boolean gives() {
        return !this.bonus.equals(StatModifiers.none()) || !this.perks.isEmpty() || !this.hitBonuses.isEmpty()
                || this.bringsMechanics;
    }

    /** The tiers every tower climbs: 0, then I to IV. */
    public static List<UpgradeTier> standard() {
        return STANDARD;
    }

    /** {@code tier}'s name as the panel and its hovers say it: "Tier 0", "Tier I", "Tier II". */
    public static String nameOf(int tier) {
        return "Tier " + numeralOf(tier);
    }

    /** {@code tier}'s numeral alone: "0", "I", "II". */
    public static String numeralOf(int tier) {
        if (tier == 0) {
            return "0";
        }
        String[] ones = {"", "I", "II", "III", "IV", "V", "VI", "VII", "VIII", "IX"};
        return "X".repeat(tier / 10) + ones[tier % 10];
    }
}
