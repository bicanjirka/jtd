package td.tower.aerie;

import td.effect.StackingDebuff;
import td.tower.TowerModifiers;
import td.tower.proc.Proc;
import td.tower.proc.ProcPayload;
import td.tower.upgrade.MechanicCatalogue;
import td.tower.upgrade.RangeNodes;
import td.tower.upgrade.UpgradeCluster;
import td.tower.upgrade.UpgradeCondition;
import td.tower.upgrade.UpgradeNode;
import td.tower.upgrade.UpgradeTier;
import td.tower.upgrade.UpgradeTree;

import java.util.List;

import static td.tower.upgrade.MechanicCatalogue.entry;

/** The Aerie's upgrade tree and the mechanics its nodes bring: content the tower reads. */
public final class AerieUpgrades {

    private static final UpgradeNode DEEP_FREEZE = UpgradeNode.of("aerie.deep_freeze", "Deep Freeze", 5)
            .withModifiers(TowerModifiers.freezeDuration(20));
    private static final UpgradeNode WIDE_COMB = UpgradeNode.of("aerie.wide_comb", "Wide Comb", 5)
            .withModifiers(TowerModifiers.nestCapacity(2));

    private static final UpgradeNode RELEASE = UpgradeNode.of("aerie.release", "Release", 15)
            .inTier(1);
    private static final UpgradeNode SHARP_STING = UpgradeNode.of("aerie.sharp_sting", "Sharp Sting", 10)
            .withModifiers(TowerModifiers.damage(5f))
            .inTier(1);
    private static final UpgradeNode WIDE_COMB_2 = UpgradeNode.of("aerie.wide_comb_2", "Wide Comb II", 5)
            .withModifiers(TowerModifiers.nestCapacity(2))
            .inTier(1);

    private static final UpgradeNode RUBY = UpgradeNode.of("aerie.ruby", "Ruby", 10)
            .withModifiers(TowerModifiers.secondMissileDamage(20f))
            .inTier(2);
    private static final UpgradeNode SHADE = UpgradeNode.of("aerie.shade", "Shade", 10)
            .withModifiers(TowerModifiers.secondMissileDamage(20f))
            .inTier(2);
    private static final UpgradeNode FEEDING = UpgradeNode.of("aerie.feeding", "Feeding", 10)
            .inTier(2);
    private static final Proc RIME = Proc.onHit(new ProcPayload.ApplyStacks(StackingDebuff.UNRAVELED, 1));
    private static final UpgradeNode HIGH_PERCH = UpgradeNode.of(RangeNodes.RANGE_2_ID, "High Perch", 10)
            .withModifiers(TowerModifiers.range(1f).plus(TowerModifiers.huntRadius(1f)))
            .inTier(2);

    private static final UpgradeNode ICE_WAKE = UpgradeNode.of("aerie.ice_wake", "Ice Wake", 30)
            .inTier(3);
    private static final UpgradeNode SHATTER = UpgradeNode.of("aerie.shatter", "Shatter", 30)
            .withModifiers(TowerModifiers.shatterDamage(12f))
            .inTier(3);
    private static final UpgradeNode RICH_BROOD = UpgradeNode.of("aerie.rich_brood", "Rich Brood", 10)
            .withRequires(UpgradeCondition.owns(RUBY.id()).or(UpgradeCondition.owns(SHADE.id())))
            .inTier(3);
    private static final UpgradeNode DEEP_FREEZE_2 = UpgradeNode.of("aerie.deep_freeze_2", "Deep Freeze II", 10)
            .withModifiers(TowerModifiers.freezeDuration(40))
            .inTier(2);
    private static final UpgradeNode QUICK_BROOD = UpgradeNode.of("aerie.quick_brood", "Quick Brood", 30)
            .withModifiers(TowerModifiers.attackSpeed(0.25f))
            .inTier(3);
    private static final UpgradeNode SHARP_STING_2 = UpgradeNode.of("aerie.sharp_sting_2", "Sharp Sting II", 30)
            .withModifiers(TowerModifiers.damage(17f))
            .inTier(3);

    private static final UpgradeNode MOONSTONE = UpgradeNode.of("aerie.moonstone", "Moonstone", 40)
            .withModifiers(TowerModifiers.nestCapacity(4))
            .withRequires(UpgradeCondition.owns(RUBY.id()).or(UpgradeCondition.owns(SHADE.id())))
            .inTier(4);
    private static final UpgradeNode BLOODSTONE = UpgradeNode.of("aerie.bloodstone", "Bloodstone", 40)
            .withRequires(UpgradeCondition.owns(RUBY.id()).or(UpgradeCondition.owns(SHADE.id())))
            .inTier(4);

    public static final UpgradeTree TREE = UpgradeTree.of(
            List.of(UpgradeTier.open().withMechanics(),
                    UpgradeTier.gated(60).withBonus(TowerModifiers.huntRadius(2f).plus(TowerModifiers.projectileSpeed(3.75f))),
                    UpgradeTier.gated(120).withPerk("Rime", RIME),
                    UpgradeTier.gated(200).withBonus(TowerModifiers.accuracy(100f)),
                    UpgradeTier.gated(UpgradeTier.TIER_FOUR_XP).withBonus(TowerModifiers.damage(8f)).withMechanics()),
            List.of(DEEP_FREEZE, WIDE_COMB,
                    RELEASE, SHARP_STING, WIDE_COMB_2,
                    RUBY, SHADE, HIGH_PERCH, FEEDING,
                    ICE_WAKE, SHATTER, RICH_BROOD, DEEP_FREEZE_2, QUICK_BROOD, SHARP_STING_2,
                    MOONSTONE, BLOODSTONE),
            List.of(UpgradeCluster.of("Second missile", RUBY, SHADE),
                    UpgradeCluster.of("Around the ice", ICE_WAKE, SHATTER),
                    UpgradeCluster.of("Apex", QUICK_BROOD, SHARP_STING_2),
                    UpgradeCluster.of("Gem", MOONSTONE, BLOODSTONE)));

    public static final MechanicCatalogue<AerieMechanic> MECHANICS = MechanicCatalogue.of(
            entry(UpgradeTree.tierNodeId(0), FreezeMechanic::new),
            entry(RELEASE.id(), ReleaseMechanic::new),
            entry(FEEDING.id(), FeedingMechanic::new),
            entry(RUBY.id(), () -> new SecondMissileMechanic(MissileKind.RUBY, AerieLook.RUBY)),
            entry(SHADE.id(), () -> new SecondMissileMechanic(MissileKind.SHADE, AerieLook.SHADE)),
            entry(RICH_BROOD.id(), RichBroodMechanic::new),
            entry(ICE_WAKE.id(), IceWakeMechanic::new),
            entry(SHATTER.id(), ShatterMechanic::new),
            entry(UpgradeTree.tierNodeId(4), () -> new AlarmMechanic(0.5f)),
            entry(MOONSTONE.id(), MoonstoneMechanic::new),
            entry(BLOODSTONE.id(), BloodstoneMechanic::new));

    private AerieUpgrades() {
    }
}
