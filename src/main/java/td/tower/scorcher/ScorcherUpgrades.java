package td.tower.scorcher;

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

/** The Scorcher's upgrade tree and the mechanics its nodes bring: content the tower reads. */
public final class ScorcherUpgrades {

    private static final UpgradeNode HOT_FLAME = UpgradeNode.of("scorcher.hot_flame", "Hot Flame", 10)
            .withModifiers(TowerModifiers.damage(8f));
    private static final UpgradeNode LONG_STREAM = UpgradeNode.of("scorcher.long_stream", "Long Stream", 5)
            .withModifiers(TowerModifiers.stream(Math.round(0.5f * TickRate.TICKS_PER_SECOND)));
    private static final UpgradeNode WIDE_NOZZLE = UpgradeNode.of("scorcher.wide_nozzle", "Wide Nozzle", 5)
            .withModifiers(TowerModifiers.coneWidth(60f).plus(TowerModifiers.range(-0.25f)))
            .inTier(1);
    private static final UpgradeNode LONG_NOZZLE = UpgradeNode.of(RangeNodes.RANGE_ID, "Long Nozzle", 5)
            .withModifiers(TowerModifiers.range(1f).plus(TowerModifiers.coneWidth(-20f)))
            .inTier(1);

    private static final UpgradeNode CORE = UpgradeNode.of("scorcher.core", "Core", 10)
            .inTier(1);

    private static final UpgradeNode SOULFIRE = UpgradeNode.of("scorcher.soulfire", "Soulfire", 15)
            .withModifiers(TowerModifiers.damage(12f))
            .inTier(2);
    private static final UpgradeNode DRAGONS_BREATH = UpgradeNode.of("scorcher.dragons_breath", "Dragon's Breath", 15)
            .withModifiers(TowerModifiers.streamTimes(2f).plus(TowerModifiers.damageTimes(0.8f))
                    .plus(TowerModifiers.reload(-Math.round(1.25f * TickRate.TICKS_PER_SECOND))))
            .inTier(2);
    private static final UpgradeNode BLUE_FLAME = UpgradeNode.of("scorcher.blue_flame", "Blue Flame", 20)
            .inTier(3);

    private static final UpgradeNode HEATSTROKE = UpgradeNode.of("scorcher.heatstroke", "Heatstroke", 5)
            .inTier(3);
    private static final UpgradeNode MELTDOWN = UpgradeNode.of("scorcher.meltdown", "Meltdown", 5)
            .inTier(3);
    private static final UpgradeNode THERMAL_SHOCK = UpgradeNode.of("scorcher.thermal_shock", "Thermal Shock", 5)
            .inTier(3);
    private static final UpgradeNode HOT_FLAME_2 = UpgradeNode.of("scorcher.hot_flame_2", "Hot Flame II", 15)
            .withModifiers(TowerModifiers.damage(15f))
            .inTier(2);

    public static final UpgradeTree TREE = UpgradeTree.of(
            List.of(UpgradeTier.open(),
                    UpgradeTier.gated(60).withMechanics(),
                    UpgradeTier.gated(120).withBonus(TowerModifiers.reload(-Math.round(0.5f * TickRate.TICKS_PER_SECOND))),
                    UpgradeTier.gated(200).withBonus(TowerModifiers.stream(Math.round(TickRate.TICKS_PER_SECOND))),
                    UpgradeTier.gated(500)),
            List.of(HOT_FLAME, LONG_STREAM,
                    WIDE_NOZZLE, LONG_NOZZLE, CORE,
                    SOULFIRE, DRAGONS_BREATH, BLUE_FLAME,
                    HEATSTROKE, MELTDOWN, THERMAL_SHOCK, HOT_FLAME_2),
            List.of(UpgradeCluster.of("Nozzle", WIDE_NOZZLE, LONG_NOZZLE),
                    UpgradeCluster.of("Flame", SOULFIRE, DRAGONS_BREATH),
                    UpgradeCluster.of("Burning", HEATSTROKE, MELTDOWN, THERMAL_SHOCK)));

    public static final MechanicCatalogue<ScorcherMechanic> MECHANICS = MechanicCatalogue.of(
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
