package td.tower.obelisk;

import td.tower.TowerModifiers;
import td.tower.upgrade.MechanicCatalogue;
import td.tower.upgrade.RangeNodes;
import td.tower.upgrade.UpgradeCluster;
import td.tower.upgrade.UpgradeNode;
import td.tower.upgrade.UpgradeTier;
import td.tower.upgrade.UpgradeTree;
import td.util.TickRate;

import java.util.List;

import static td.tower.upgrade.MechanicCatalogue.entry;

/** The Obelisk's upgrade tree and the mechanics its nodes bring: content the tower reads. */
public final class ObeliskUpgrades {

    private static final float HUM_POINTS = 5f;

    private static final UpgradeNode WIDE_FIELD = UpgradeNode.of(RangeNodes.RANGE_ID, "Wide Field", 30)
            .withModifiers(TowerModifiers.range(0.5f));
    private static final UpgradeNode HUM = UpgradeNode.of("obelisk.hum", "Hum", 15)
            .withModifiers(TowerModifiers.damage(HUM_POINTS));

    private static final UpgradeNode SUNDIAL = UpgradeNode.of("obelisk.sundial", "Sundial", 40)
            .inTier(1);
    private static final UpgradeNode WARD = UpgradeNode.of("obelisk.ward", "Ward", 5)
            .inTier(1);
    private static final UpgradeNode QUICK_TOLL = UpgradeNode.of("obelisk.quick_toll", "Quick Toll", 5)
            .withModifiers(TowerModifiers.tollPace(-Math.round(0.25f * TickRate.TICKS_PER_SECOND)))
            .inTier(1);
    private static final UpgradeNode DEEP_PULL = UpgradeNode.of("obelisk.deep_pull", "Deep Pull", 25)
            .withModifiers(TowerModifiers.dragPerToll(0.02f))
            .inTier(1);

    private static final UpgradeNode BURDEN = UpgradeNode.of("obelisk.burden", "Burden", 45)
            .withModifiers(TowerModifiers.dragPerToll(0.03f))
            .inTier(2);
    private static final UpgradeNode GRAVITY = UpgradeNode.of("obelisk.gravity", "Gravity", 45)
            .inTier(2);
    private static final UpgradeNode UMBRA = UpgradeNode.of("obelisk.umbra", "Umbra", 45)
            .after(SUNDIAL)
            .inTier(2);
    private static final UpgradeNode HUM_2 = UpgradeNode.of("obelisk.hum_2", "Hum II", 25)
            .withModifiers(TowerModifiers.damage(HUM_POINTS))
            .inTier(2);
    private static final UpgradeNode DEEP_SHADOW = UpgradeNode.of("obelisk.deep_shadow", "Deep Shadow", 5)
            .after(SUNDIAL)
            .inTier(2);
    private static final UpgradeNode WIDE_FIELD_2 = UpgradeNode.of(RangeNodes.RANGE_2_ID, "Wide Field II", 40)
            .withModifiers(TowerModifiers.range(0.5f))
            .inTier(2);

    private static final UpgradeNode KNELL = UpgradeNode.of("obelisk.knell", "Knell", 100)
            .inTier(3);
    private static final UpgradeNode DEEP_TOLL = UpgradeNode.of("obelisk.deep_toll", "Deep Toll", 100)
            .inTier(3);
    private static final UpgradeNode DEEP_PULL_2 = UpgradeNode.of("obelisk.deep_pull_2", "Deep Pull II", 55)
            .withModifiers(TowerModifiers.dragPerToll(0.02f))
            .inTier(3);
    private static final UpgradeNode SWIFT_SHADOW = UpgradeNode.of("obelisk.swift_shadow", "Swift Shadow", 20)
            .after(SUNDIAL)
            .inTier(3);

    public static final UpgradeTree TREE = UpgradeTree.of(
            List.of(UpgradeTier.open(),
                    UpgradeTier.gated(60).withMechanics(),
                    UpgradeTier.gated(120),
                    UpgradeTier.gated(200),
                    UpgradeTier.gated(500)),
            List.of(WIDE_FIELD, HUM,
                    SUNDIAL, WARD, QUICK_TOLL, DEEP_PULL,
                    BURDEN, GRAVITY, UMBRA, HUM_2, DEEP_SHADOW, WIDE_FIELD_2,
                    KNELL, DEEP_TOLL, DEEP_PULL_2, SWIFT_SHADOW),
            List.of(UpgradeCluster.of("The stone", BURDEN, GRAVITY, UMBRA),
                    UpgradeCluster.of("Payoff", KNELL, DEEP_TOLL)));

    public static final MechanicCatalogue<ObeliskMechanic> MECHANICS = MechanicCatalogue.of(
            entry(UpgradeTree.tierNodeId(1), TollMechanic::new),
            entry(SUNDIAL.id(), SundialMechanic::new),
            entry(WARD.id(), WardMechanic::new),
            entry(BURDEN.id(), BurdenMechanic::new),
            entry(GRAVITY.id(), GravityMechanic::new),
            entry(UMBRA.id(), UmbraMechanic::new),
            entry(DEEP_SHADOW.id(), DeepShadowMechanic::new),
            entry(KNELL.id(), KnellMechanic::new),
            entry(DEEP_TOLL.id(), DeepTollMechanic::new),
            entry(SWIFT_SHADOW.id(), SwiftShadowMechanic::new));

    private ObeliskUpgrades() {
    }
}
