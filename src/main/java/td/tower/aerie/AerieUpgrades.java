package td.tower.aerie;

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
public final class AerieUpgrades {

    private static final UpgradeNode DEEP_FREEZE = UpgradeNode.of("aerie.deep_freeze", "Deep Freeze", 5)
            .withModifiers(TowerModifiers.freezeDuration(20));
    private static final UpgradeNode WIDE_COMB = UpgradeNode.of("aerie.wide_comb", "Wide Comb", 5)
            .withModifiers(TowerModifiers.nestCapacity(2));

    private static final UpgradeNode VOLLEY = UpgradeNode.of("aerie.volley", "Volley", 10)
            .inTier(1);
    private static final UpgradeNode HATCHING = UpgradeNode.of("aerie.hatching", "Hatching", 10)
            .inTier(1);
    private static final UpgradeNode SHARP_STING = UpgradeNode.of("aerie.sharp_sting", "Sharp Sting", 10)
            .withModifiers(TowerModifiers.damage(5f))
            .inTier(1);
    private static final UpgradeNode WIDE_COMB_2 = UpgradeNode.of("aerie.wide_comb_2", "Wide Comb II", 5)
            .withModifiers(TowerModifiers.nestCapacity(2))
            .inTier(1);

    private static final UpgradeNode RUBY = UpgradeNode.of("aerie.ruby", "Ruby", 15)
            .withModifiers(TowerModifiers.secondMissileDamage(20f))
            .inTier(2);
    private static final UpgradeNode SHADE = UpgradeNode.of("aerie.shade", "Shade", 15)
            .withModifiers(TowerModifiers.secondMissileDamage(20f))
            .inTier(2);
    private static final UpgradeNode FEEDING = UpgradeNode.of("aerie.feeding", "Feeding", 10)
            .inTier(2);
    // Unravel comes with a freeze that took hold, never with every hit: the hit freezes before it is reported.
    private static final Proc RIME = Proc.onHit(new ProcPayload.ApplyStacks(StackingDebuff.UNRAVELED, 1))
            .when(new ProcCondition.TargetHasAnyOf(Set.of(EffectKind.FREEZE)));
    private static final UpgradeNode HIGH_PERCH = UpgradeNode.of(RangeNodes.RANGE_2_ID, "High Perch", 5)
            .withModifiers(TowerModifiers.range(1f).plus(TowerModifiers.huntRadius(1f)))
            .inTier(2);

    private static final UpgradeNode ICE_WAKE = UpgradeNode.of("aerie.ice_wake", "Ice Wake", 15)
            .inTier(3);
    private static final UpgradeNode SHATTER = UpgradeNode.of("aerie.shatter", "Shatter", 15)
            .withModifiers(TowerModifiers.shatterDamage(8f))
            .inTier(3);
    private static final UpgradeNode RICH_BROOD = UpgradeNode.of("aerie.rich_brood", "Rich Brood", 10)
            .withRequires(UpgradeCondition.owns(RUBY.id()).or(UpgradeCondition.owns(SHADE.id())))
            .inTier(3);
    private static final UpgradeNode DEEP_FREEZE_2 = UpgradeNode.of("aerie.deep_freeze_2", "Deep Freeze II", 5)
            .withModifiers(TowerModifiers.freezeDuration(40))
            .inTier(2);
    private static final UpgradeNode QUICK_BROOD = UpgradeNode.of("aerie.quick_brood", "Quick Brood", 55)
            .withModifiers(TowerModifiers.attackSpeed(0.55f))
            .inTier(3);
    private static final UpgradeNode SHARP_STING_2 = UpgradeNode.of("aerie.sharp_sting_2", "Sharp Sting II", 55)
            .withModifiers(TowerModifiers.damage(30f))
            .inTier(3);

    public static final UpgradeTree TREE = UpgradeTree.of(
            List.of(UpgradeTier.open(),
                    UpgradeTier.gated(60).withBonus(TowerModifiers.huntRadius(2f).plus(TowerModifiers.projectileSpeed(3.75f))),
                    UpgradeTier.gated(120).withPerk("Rime", RIME),
                    UpgradeTier.gated(200).withBonus(TowerModifiers.accuracy(100f)),
                    UpgradeTier.gated(500)),
            List.of(DEEP_FREEZE, WIDE_COMB,
                    VOLLEY, HATCHING, SHARP_STING, WIDE_COMB_2,
                    RUBY, SHADE, HIGH_PERCH, FEEDING,
                    ICE_WAKE, SHATTER, RICH_BROOD, DEEP_FREEZE_2, QUICK_BROOD, SHARP_STING_2),
            List.of(UpgradeCluster.of("Release", VOLLEY, HATCHING),
                    UpgradeCluster.of("Second missile", RUBY, SHADE),
                    UpgradeCluster.of("Around the ice", ICE_WAKE, SHATTER),
                    UpgradeCluster.of("Apex", QUICK_BROOD, SHARP_STING_2)));

    public static final MechanicCatalogue<AerieMechanic> MECHANICS = MechanicCatalogue.of(
            entry(VOLLEY.id(), () -> new ReleaseMechanic(Release.VOLLEY)),
            entry(HATCHING.id(), () -> new ReleaseMechanic(Release.HATCHING)),
            entry(FEEDING.id(), FeedingMechanic::new),
            entry(RUBY.id(), () -> new SecondMissileMechanic(MissileKind.RUBY)),
            entry(SHADE.id(), () -> new SecondMissileMechanic(MissileKind.SHADE)),
            entry(RICH_BROOD.id(), RichBroodMechanic::new),
            entry(ICE_WAKE.id(), IceWakeMechanic::new),
            entry(SHATTER.id(), ShatterMechanic::new));

    private AerieUpgrades() {
    }
}
