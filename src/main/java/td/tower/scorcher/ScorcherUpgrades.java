package td.tower.scorcher;

import td.tower.TowerModifiers;
import td.tower.upgrade.MechanicCatalogue;
import td.tower.upgrade.RangeNodes;
import td.tower.upgrade.UpgradeCluster;
import td.tower.upgrade.UpgradeNode;
import td.tower.upgrade.UpgradeTier;
import td.tower.upgrade.UpgradeTree;

import java.util.List;

import static td.tower.upgrade.MechanicCatalogue.entry;

/** The Scorcher's upgrade tree and the mechanics its nodes bring: content the tower reads. */
public final class ScorcherUpgrades {

    private static final UpgradeNode HOT_FLAME = UpgradeNode.of("scorcher.hot_flame", "Hot Flame", 10)
            .withModifiers(TowerModifiers.damage(7f).plus(TowerModifiers.oilUse(4f)));
    private static final UpgradeNode LONG_STREAM = UpgradeNode.of("scorcher.long_stream", "Long Stream", 5)
            .withModifiers(TowerModifiers.oilTank(20f).plus(TowerModifiers.oilRefill(10f)));
    private static final UpgradeNode WIDE_NOZZLE = UpgradeNode.of("scorcher.wide_nozzle", "Wide Nozzle", 5)
            .withModifiers(TowerModifiers.coneWidth(60f).plus(TowerModifiers.oilUse(3f)))
            .inTier(1);
    private static final UpgradeNode LONG_NOZZLE = UpgradeNode.of(RangeNodes.RANGE_ID, "Long Nozzle", 5)
            .withModifiers(TowerModifiers.range(1f).plus(TowerModifiers.oilUse(3f)))
            .inTier(1);

    private static final UpgradeNode CORE = UpgradeNode.of("scorcher.core", "Core", 10)
            .inTier(1);

    private static final UpgradeNode SOULFIRE = UpgradeNode.of("scorcher.soulfire", "Soulfire", 15)
            .withModifiers(TowerModifiers.damage(13f).plus(TowerModifiers.oilUse(12f)).plus(TowerModifiers.oilTank(20f)))
            .inTier(2);
    private static final UpgradeNode DRAGONS_BREATH = UpgradeNode.of("scorcher.dragons_breath", "Dragon's Breath", 15)
            .withModifiers(TowerModifiers.damageTimes(0.8f).plus(TowerModifiers.oilUse(-28f))
                    .plus(TowerModifiers.oilRefill(140f)))
            .inTier(2);
    private static final UpgradeNode BLUE_FLAME = UpgradeNode.of("scorcher.blue_flame", "Blue Flame", 45)
            .inTier(3);

    private static final UpgradeNode HEATSTROKE = UpgradeNode.of("scorcher.heatstroke", "Heatstroke", 25)
            .inTier(3);
    private static final UpgradeNode MELTDOWN = UpgradeNode.of("scorcher.meltdown", "Meltdown", 25)
            .inTier(3);
    private static final UpgradeNode THERMAL_SHOCK = UpgradeNode.of("scorcher.thermal_shock", "Thermal Shock", 25)
            .inTier(3);
    private static final UpgradeNode HOT_FLAME_2 = UpgradeNode.of("scorcher.hot_flame_2", "Hot Flame II", 20)
            .withModifiers(TowerModifiers.damage(16f).plus(TowerModifiers.oilUse(8f)))
            .inTier(2);

    public static final UpgradeTree TREE = UpgradeTree.of(
            List.of(UpgradeTier.open().withMechanics(),
                    UpgradeTier.gated(60).withMechanics(),
                    UpgradeTier.gated(120).withBonus(TowerModifiers.oilRefill(20f)),
                    UpgradeTier.gated(200).withBonus(TowerModifiers.oilTank(60f).plus(TowerModifiers.oilRefill(20f)).plus(TowerModifiers.damage(8f))),
                    UpgradeTier.gated(UpgradeTier.TIER_FOUR_XP)),
            List.of(HOT_FLAME, LONG_STREAM,
                    WIDE_NOZZLE, LONG_NOZZLE, CORE,
                    SOULFIRE, DRAGONS_BREATH, BLUE_FLAME,
                    HEATSTROKE, MELTDOWN, THERMAL_SHOCK, HOT_FLAME_2),
            List.of(UpgradeCluster.of("Flame", SOULFIRE, DRAGONS_BREATH),
                    UpgradeCluster.of("Burning", HEATSTROKE, MELTDOWN, THERMAL_SHOCK)));

    public static final MechanicCatalogue<ScorcherMechanic> MECHANICS = MechanicCatalogue.of(
            entry(UpgradeTree.tierNodeId(0), OilMechanic::new),
            entry(CORE.id(), CoreMechanic::new),
            entry(UpgradeTree.tierNodeId(1), SingeMechanic::new),
            entry(SOULFIRE.id(), SoulfireMechanic::new),
            entry(DRAGONS_BREATH.id(), DragonsBreathMechanic::new),
            entry(BLUE_FLAME.id(), BlueFlameMechanic::new),
            entry(HEATSTROKE.id(), HeatstrokeMechanic::new),
            entry(MELTDOWN.id(), MeltdownMechanic::new),
            entry(THERMAL_SHOCK.id(), ThermalShockMechanic::new));

    private ScorcherUpgrades() {
    }
}
