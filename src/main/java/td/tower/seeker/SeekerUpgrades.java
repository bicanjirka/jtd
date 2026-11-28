package td.tower.seeker;

import td.effect.EffectKind;
import td.effect.StackingDebuff;
import td.tower.TowerModifiers;
import td.tower.proc.Proc;
import td.tower.proc.ProcCondition;
import td.tower.proc.ProcPayload;
import td.tower.upgrade.MechanicCatalogue;
import td.tower.upgrade.RangeNodes;
import td.tower.upgrade.UpgradeCluster;
import td.tower.upgrade.UpgradeCondition;
import td.tower.upgrade.UpgradeNode;
import td.tower.upgrade.UpgradeTier;
import td.tower.upgrade.UpgradeTree;

import java.util.List;
import java.util.Set;

import static td.tower.upgrade.MechanicCatalogue.entry;

/** The Aerie's upgrade tree and the mechanics its nodes bring: content the tower reads. */
public final class SeekerUpgrades {

    private static final UpgradeNode DEEP_FREEZE = UpgradeNode.of("seeker.deep_freeze", "Deep Freeze", 5)
            .withModifiers(TowerModifiers.freezeDuration(20));
    private static final UpgradeNode WIDE_COMB = UpgradeNode.of("seeker.wide_comb", "Wide Comb", 5)
            .withModifiers(TowerModifiers.nestCapacity(2));

    public static final UpgradeNode VOLLEY = UpgradeNode.of("seeker.volley", "Volley", 10)
            .inTier(1);
    public static final UpgradeNode HATCHING = UpgradeNode.of("seeker.hatching", "Hatching", 10)
            .inTier(1);
    private static final UpgradeNode SHARP_STING = UpgradeNode.of("seeker.sharp_sting", "Sharp Sting", 10)
            .withModifiers(TowerModifiers.damage(5f))
            .inTier(1);
    private static final UpgradeNode WIDE_COMB_2 = UpgradeNode.of("seeker.wide_comb_2", "Wide Comb II", 5)
            .withModifiers(TowerModifiers.nestCapacity(2))
            .inTier(1);

    private static final UpgradeNode RUBY = UpgradeNode.of("seeker.ruby", "Ruby", 15)
            .withModifiers(TowerModifiers.secondMissileDamage(20f))
            .inTier(2);
    private static final UpgradeNode SHADE = UpgradeNode.of("seeker.shade", "Shade", 15)
            .withModifiers(TowerModifiers.secondMissileDamage(20f))
            .inTier(2);
    private static final UpgradeNode FEEDING = UpgradeNode.of("seeker.feeding", "Feeding", 10)
            .inTier(2);
    // Unravel comes with a freeze that took hold, never with every hit: the hit freezes before it is reported.
    private static final Proc RIME = Proc.onHit(new ProcPayload.ApplyStacks(StackingDebuff.UNRAVELED, 1))
            .when(new ProcCondition.TargetHasAnyOf(Set.of(EffectKind.FREEZE)));
    private static final UpgradeNode HIGH_PERCH = UpgradeNode.of(RangeNodes.RANGE_2_ID, "High Perch", 5)
            .withModifiers(TowerModifiers.range(1f).plus(TowerModifiers.huntRadius(1f)))
            .inTier(2);

    private static final UpgradeNode ICE_WAKE = UpgradeNode.of("seeker.ice_wake", "Ice Wake", 15)
            .inTier(3);
    private static final UpgradeNode SHATTER = UpgradeNode.of("seeker.shatter", "Shatter", 15)
            .withModifiers(TowerModifiers.shatterDamage(8f))
            .inTier(3);
    private static final UpgradeNode RICH_BROOD = UpgradeNode.of("seeker.rich_brood", "Rich Brood", 10)
            .withRequires(UpgradeCondition.owns(RUBY.id()).or(UpgradeCondition.owns(SHADE.id())))
            .inTier(3);
    private static final UpgradeNode DEEP_FREEZE_2 = UpgradeNode.of("seeker.deep_freeze_2", "Deep Freeze II", 5)
            .withModifiers(TowerModifiers.freezeDuration(40))
            .inTier(2);
    private static final UpgradeNode QUICK_BROOD = UpgradeNode.of("seeker.quick_brood", "Quick Brood", 55)
            .withModifiers(TowerModifiers.attackSpeed(0.55f))
            .inTier(3);
    private static final UpgradeNode SHARP_STING_2 = UpgradeNode.of("seeker.sharp_sting_2", "Sharp Sting II", 55)
            .withModifiers(TowerModifiers.damage(30f))
            .inTier(3);

    public static final UpgradeTree TREE = UpgradeTree.of(List.of(DEEP_FREEZE, WIDE_COMB))
            .with(VOLLEY, HATCHING, SHARP_STING, WIDE_COMB_2,
                    RUBY, SHADE, HIGH_PERCH, FEEDING,
                    ICE_WAKE, SHATTER, RICH_BROOD, DEEP_FREEZE_2, QUICK_BROOD, SHARP_STING_2)
            .withCluster(UpgradeCluster.of("Release", VOLLEY, HATCHING))
            .withCluster(UpgradeCluster.of("Second missile", RUBY, SHADE))
            .withCluster(UpgradeCluster.of("Around the ice", ICE_WAKE, SHATTER))
            .withCluster(UpgradeCluster.of("Apex", QUICK_BROOD, SHARP_STING_2))
            .withTiers(List.of(UpgradeTier.open(), UpgradeTier.gated(60, 0).withBonus(TowerModifiers.huntRadius(2f).plus(TowerModifiers.projectileSpeed(3.75f))),
                    UpgradeTier.gated(120, 0).withPerk("Rime", RIME),
                    UpgradeTier.gated(200, 0).withBonus(TowerModifiers.accuracy(100f))));

    public static final MechanicCatalogue<SeekerMechanic> MECHANICS = MechanicCatalogue.of(
            entry(VOLLEY.id(), () -> new ReleaseMechanic(Release.VOLLEY)),
            entry(HATCHING.id(), () -> new ReleaseMechanic(Release.HATCHING)),
            entry(FEEDING.id(), FeedingMechanic::new),
            entry(RUBY.id(), () -> new SecondMissileMechanic(MissileKind.RUBY)),
            entry(SHADE.id(), () -> new SecondMissileMechanic(MissileKind.SHADE)),
            entry(RICH_BROOD.id(), RichBroodMechanic::new),
            entry(ICE_WAKE.id(), IceWakeMechanic::new),
            entry(SHATTER.id(), ShatterMechanic::new));

    private SeekerUpgrades() {
    }
}
