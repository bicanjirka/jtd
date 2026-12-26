package td.tower.obelisk;

import td.tower.TowerModifiers;
import td.tower.upgrade.MechanicCatalogue;
import td.tower.upgrade.RangeNodes;
import td.tower.upgrade.UpgradeCluster;
import td.tower.upgrade.UpgradeCondition;
import td.tower.upgrade.UpgradeNode;
import td.tower.upgrade.UpgradeTier;
import td.tower.upgrade.UpgradeTree;
import td.util.TickRate;

import java.util.List;

import static td.tower.upgrade.MechanicCatalogue.entry;

/** The Obelisk's upgrade tree and the mechanics its nodes bring: content the tower reads. */
public final class ObeliskUpgrades {

    private static final float HUM_POINTS = 5f;

    private static final UpgradeNode WIDE_FIELD = UpgradeNode.of(RangeNodes.RANGE_ID, "Wide Field", 25)
            .withModifiers(TowerModifiers.range(0.5f));
    private static final UpgradeNode HUM = UpgradeNode.of("obelisk.hum", "Hum", 10)
            .withModifiers(TowerModifiers.damage(HUM_POINTS));

    private static final UpgradeNode SUNDIAL = UpgradeNode.of("obelisk.sundial", "Sundial", 25)
            .inTier(1);
    private static final UpgradeNode HUSH = UpgradeNode.of("obelisk.hush", "Hush", 5)
            .inTier(1);
    private static final UpgradeNode QUICK_TOLL = UpgradeNode.of("obelisk.quick_toll", "Quick Toll", 5)
            .withModifiers(TowerModifiers.tollPace(-Math.round(0.5f * TickRate.TICKS_PER_SECOND)))
            .inTier(1);
    private static final UpgradeNode DEEP_PULL = UpgradeNode.of("obelisk.deep_pull", "Deep Pull", 10)
            .withModifiers(TowerModifiers.dragPerToll(0.02f))
            .inTier(1);

    private static final UpgradeNode RUNE_OF_STILLNESS = UpgradeNode.of("obelisk.rune_of_stillness", "Rune of Stillness", 15)
            .inTier(2);
    private static final UpgradeNode RUNE_OF_AGES = UpgradeNode.of("obelisk.rune_of_ages", "Rune of Ages", 15)
            .inTier(2);
    private static final UpgradeNode RUNE_OF_SHADOW = UpgradeNode.of("obelisk.rune_of_shadow", "Rune of Shadow", 15)
            .inTier(2);
    private static final UpgradeCondition A_RUNE = UpgradeCondition.owns(RUNE_OF_STILLNESS.id())
            .or(UpgradeCondition.owns(RUNE_OF_AGES.id()))
            .or(UpgradeCondition.owns(RUNE_OF_SHADOW.id()));
    private static final UpgradeNode MOON_SHADOW = UpgradeNode.of("obelisk.moon_shadow", "Moon Shadow", 30)
            .withOwnArt()
            .withRequires(UpgradeCondition.owns(SUNDIAL.id()))
            .inTier(3);
    private static final UpgradeNode WIDE_FIELD_2 = UpgradeNode.of(RangeNodes.RANGE_2_ID, "Wide Field II", 40)
            .withModifiers(TowerModifiers.range(0.3f))
            .inTier(3);

    private static final UpgradeNode KNELL = UpgradeNode.of("obelisk.knell", "Knell", 30)
            .withRequires(A_RUNE)
            .inTier(4);
    private static final UpgradeNode DEEP_TOLL = UpgradeNode.of("obelisk.deep_toll", "Deep Toll", 30)
            .withRequires(A_RUNE)
            .inTier(4);
    private static final UpgradeNode YESTERDAY = UpgradeNode.of("obelisk.yesterday", "Yesterday", 15)
            .withOwnArt()
            .withRequires(UpgradeCondition.owns(SUNDIAL.id()))
            .inTier(4);

    private static final UpgradeNode MENHIR = UpgradeNode.of("obelisk.menhir", "Menhir", 35)
            .inTier(4);

    public static final UpgradeTree TREE = UpgradeTree.of(
            List.of(UpgradeTier.open().withMechanics(),
                    UpgradeTier.gated(60).withMechanics(),
                    UpgradeTier.gated(120).withBonus(TowerModifiers.damage(HUM_POINTS)),
                    UpgradeTier.gated(200).withBonus(TowerModifiers.drag(0.1f)),
                    UpgradeTier.gated(UpgradeTier.TIER_FOUR_XP).withMechanics()),
            List.of(WIDE_FIELD, HUM,
                    SUNDIAL, HUSH, QUICK_TOLL, DEEP_PULL,
                    RUNE_OF_STILLNESS, RUNE_OF_AGES, RUNE_OF_SHADOW,
                    MOON_SHADOW, WIDE_FIELD_2, KNELL, DEEP_TOLL, YESTERDAY, MENHIR),
            List.of(UpgradeCluster.of("Runestone", RUNE_OF_STILLNESS, RUNE_OF_AGES, RUNE_OF_SHADOW),
                    UpgradeCluster.of("Payoff", KNELL, DEEP_TOLL)));

    public static final MechanicCatalogue<ObeliskMechanic> MECHANICS = MechanicCatalogue.of(
            entry(UpgradeTree.tierNodeId(0), DragMechanic::new),
            entry(UpgradeTree.tierNodeId(1), TollMechanic::new),
            entry(SUNDIAL.id(), SundialMechanic::new),
            entry(HUSH.id(), HushMechanic::new),
            entry(RUNE_OF_STILLNESS.id(), RuneMechanic::stillness),
            entry(RUNE_OF_AGES.id(), RuneMechanic::ages),
            entry(RUNE_OF_SHADOW.id(), RuneMechanic::shadow),
            entry(KNELL.id(), KnellMechanic::new),
            entry(MOON_SHADOW.id(), MoonShadowMechanic::new),
            entry(DEEP_TOLL.id(), DeepTollMechanic::new),
            entry(YESTERDAY.id(), YesterdayMechanic::new),
            entry(MENHIR.id(), MenhirMechanic::new),
            entry(UpgradeTree.tierNodeId(4), SlowFadeMechanic::new));

    private ObeliskUpgrades() {
    }
}
