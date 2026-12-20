package td.tower.scorcher;

import td.effect.EffectKind;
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

/** The Scorcher's upgrade tree and the mechanics its nodes bring: content the tower reads. */
public final class ScorcherUpgrades {

    private static final UpgradeNode HOT_FLAME = UpgradeNode.of("scorcher.hot_flame", "Hot Flame", 10)
            .withModifiers(TowerModifiers.damage(7f).plus(TowerModifiers.flow(4f)));
    private static final UpgradeNode LONG_STREAM = UpgradeNode.of("scorcher.long_stream", "Long Stream", 5)
            .withModifiers(TowerModifiers.tank(20f).plus(TowerModifiers.refill(10f)));
    private static final UpgradeNode WIDE_NOZZLE = UpgradeNode.of("scorcher.wide_nozzle", "Wide Nozzle", 5)
            .withModifiers(TowerModifiers.coneWidth(60f).plus(TowerModifiers.flow(3f)))
            .inTier(1);
    private static final UpgradeNode LONG_NOZZLE = UpgradeNode.of(RangeNodes.RANGE_ID, "Long Nozzle", 5)
            .withModifiers(TowerModifiers.range(1f).plus(TowerModifiers.flow(3f)))
            .inTier(1);

    private static final UpgradeNode CORE = UpgradeNode.of("scorcher.core", "Core", 10)
            .inTier(1);

    private static final UpgradeNode DAEMONS_BLOOD = UpgradeNode.of("scorcher.daemons_blood", "Daemon's Blood", 15)
            .withModifiers(TowerModifiers.damage(13f).plus(TowerModifiers.flow(3f)).plus(TowerModifiers.refill(-11f)))
            .inTier(2);
    private static final UpgradeNode DRAGONS_BREATH = UpgradeNode.of("scorcher.dragons_breath", "Dragon's Breath", 15)
            .withModifiers(TowerModifiers.damageTimes(0.8f).plus(TowerModifiers.flow(-28f))
                    .plus(TowerModifiers.refill(140f)))
            .inTier(2);
    private static final UpgradeNode YETIS_BREATH = UpgradeNode.of("scorcher.yetis_breath", "Yeti's Breath", 15)
            .withModifiers(TowerModifiers.damage(0f).plus(TowerModifiers.flow(0f)).plus(TowerModifiers.refill(0f)))
            .inTier(2);
    private static final UpgradeNode GOLDEN_FLAME = UpgradeNode.of("scorcher.blue_flame", "Golden Flame", 20)
            .inTier(3);
    private static final UpgradeNode BLUE_FLAME = UpgradeNode.of("scorcher.blue_flame_2", "Blue Flame", 20)
            .after(GOLDEN_FLAME)
            .inTier(4);

    private static final UpgradeNode TORMENT = UpgradeNode.of("scorcher.torment", "Torment", 15)
            .after(DAEMONS_BLOOD)
            .inTier(3);
    private static final UpgradeNode TERROR = UpgradeNode.of("scorcher.terror", "Terror", 15)
            .after(DRAGONS_BREATH)
            .inTier(3);
    private static final UpgradeNode COLD_SNAP = UpgradeNode.of("scorcher.cold_snap", "Cold Snap", 15)
            .after(YETIS_BREATH)
            .inTier(3);
    private static final UpgradeNode POSSESSION = UpgradeNode.of("scorcher.possession", "Possession", 15)
            .after(TORMENT)
            .inTier(4);
    private static final UpgradeNode SCORCHED_EARTH = UpgradeNode.of("scorcher.scorched_earth", "Scorched Earth", 15)
            .after(TERROR)
            .inTier(4);
    private static final UpgradeNode SHATTER = UpgradeNode.of("scorcher.shatter", "Shatter", 15)
            .withModifiers(TowerModifiers.shatterDamage(8f))
            .after(COLD_SNAP)
            .inTier(4);
    private static final UpgradeNode UNCHAINED = UpgradeNode.of("scorcher.unchained", "Unchained", 15)
            .withRequires(UpgradeCondition.owns(DAEMONS_BLOOD.id()).or(UpgradeCondition.owns(DRAGONS_BREATH.id()))
                    .or(UpgradeCondition.owns(YETIS_BREATH.id())))
            .inTier(4);
    private static final UpgradeNode HOT_FLAME_2 = UpgradeNode.of("scorcher.hot_flame_2", "Hot Flame II", 20)
            .withModifiers(TowerModifiers.damage(16f).plus(TowerModifiers.flow(8f)))
            .inTier(2);

    public static final UpgradeTree TREE = UpgradeTree.of(
            List.of(UpgradeTier.open().withMechanics(),
                    UpgradeTier.gated(60).withMechanics(),
                    UpgradeTier.gated(120).withBonus(TowerModifiers.refill(20f)),
                    UpgradeTier.gated(200).withBonus(TowerModifiers.tank(60f).plus(TowerModifiers.refill(20f)).plus(TowerModifiers.damage(8f))),
                    UpgradeTier.gated(UpgradeTier.TIER_FOUR_XP).withMechanics()),
            List.of(HOT_FLAME, LONG_STREAM,
                    WIDE_NOZZLE, LONG_NOZZLE, CORE,
                    DAEMONS_BLOOD, DRAGONS_BREATH, YETIS_BREATH, GOLDEN_FLAME,
                    TORMENT, TERROR, COLD_SNAP, HOT_FLAME_2, BLUE_FLAME,
                    POSSESSION, SCORCHED_EARTH, SHATTER, UNCHAINED),
            List.of(UpgradeCluster.of("Captive", DAEMONS_BLOOD, DRAGONS_BREATH, YETIS_BREATH),
                    UpgradeCluster.of("Captive's Power", TORMENT, TERROR, COLD_SNAP),
                    UpgradeCluster.of("Captive's Legacy", POSSESSION, SCORCHED_EARTH, SHATTER)));

    public static final MechanicCatalogue<ScorcherMechanic> MECHANICS = MechanicCatalogue.of(
            entry(UpgradeTree.tierNodeId(0), () -> new FuelMechanic(ScorcherFuel.OIL, PreyHold.none())),
            entry(CORE.id(), CoreMechanic::new),
            entry(UpgradeTree.tierNodeId(1), () -> new SingeMechanic(1)),
            entry(DAEMONS_BLOOD.id(), () -> new FuelMechanic(ScorcherFuel.DAEMONS_BLOOD, PreyHold.none())),
            entry(DRAGONS_BREATH.id(), () -> new FuelMechanic(ScorcherFuel.DRAGONS_BREATH,
                    new PreyHold(2f, 1f / 3f, Math.round(2f * TickRate.TICKS_PER_SECOND)))),
            entry(YETIS_BREATH.id(), () -> new FuelMechanic(ScorcherFuel.YETIS_BREATH, PreyHold.none())),
            entry(GOLDEN_FLAME.id(), () -> new MiddleFlameMechanic("gold")),
            entry(BLUE_FLAME.id(), () -> new MiddleFlameMechanic("blue inside the gold")),
            entry(TORMENT.id(), () -> new FollowUpMechanic(CaptiveFollowUp.torment(), EffectKind.SOULFIRE)),
            entry(TERROR.id(), () -> new FollowUpMechanic(CaptiveFollowUp.terror(), EffectKind.BURN)),
            entry(COLD_SNAP.id(), () -> new FollowUpMechanic(CaptiveFollowUp.coldSnap(), EffectKind.CHILL)),
            entry(POSSESSION.id(), () -> new AftermathMechanic(Aftermath.possession(), EffectKind.SOULFIRE)),
            entry(SCORCHED_EARTH.id(), () -> new AftermathMechanic(Aftermath.scorchedEarth(), EffectKind.BURN)),
            entry(SHATTER.id(), () -> new AftermathMechanic(Aftermath.shatter(), EffectKind.CHILL)),
            entry(UNCHAINED.id(), () -> new UnchainedMechanic(UnchainedMechanic.FUEL_PER_UNIT)),
            entry(UpgradeTree.tierNodeId(4), () -> new SingeMechanic(2)));

    private ScorcherUpgrades() {
    }
}
