package td.tower.mortar;

import td.tower.TowerModifiers;
import td.tower.targeting.TargetPriority;
import td.tower.upgrade.MechanicCatalogue;
import td.tower.upgrade.UpgradeCluster;
import td.tower.upgrade.UpgradeCondition;
import td.tower.upgrade.UpgradeNode;
import td.tower.upgrade.UpgradeTier;
import td.tower.upgrade.UpgradeTree;

import java.util.List;

import static td.tower.upgrade.MechanicCatalogue.entry;

/** The Mortar's upgrade tree and the mechanics its nodes bring: content the tower reads. */
public final class MortarUpgrades {

    private static final int DEEP_CRACK_STACKS = 2;
    private static final int DOUBLE_CRACK_TIMES = 2;

    private static final UpgradeNode PACKED_CHARGE = UpgradeNode.of("mortar.packed_charge", "Packed Charge", 5)
            .withModifiers(TowerModifiers.normalDamage(8f));
    private static final UpgradeNode WIDE_CRATER = UpgradeNode.of("mortar.wide_crater", "Wide Crater", 5)
            .withModifiers(TowerModifiers.heavyBlast(0.6f));
    private static final UpgradeNode BIG_BORE = UpgradeNode.of("mortar.big_bore", "Big Bore", 10)
            .withModifiers(TowerModifiers.heavyDamage(14f));
    private static final UpgradeNode PREDICTIVE_FIRE = UpgradeNode.of("mortar.predictive_fire", "Predictive Fire", 5)
            .withTargeting(TargetPriority.BIGGEST_GROUP_AHEAD);

    private static final UpgradeNode CONCUSSION = UpgradeNode.of("mortar.concussion", "Concussion", 5)
            .inTier(1);
    private static final UpgradeNode SHRAPNEL = UpgradeNode.of("mortar.shrapnel", "Shrapnel", 5)
            .inTier(1);
    private static final UpgradeNode NAPALM = UpgradeNode.of("mortar.napalm", "Napalm", 10)
            .inTier(1);
    private static final UpgradeNode TAR_SHELL = UpgradeNode.of("mortar.tar_shell", "Tar Shell", 10)
            .inTier(1);
    private static final UpgradeNode CRYO = UpgradeNode.of("mortar.cryo", "Cryo", 10)
            .inTier(1);
    private static final UpgradeNode FLARE = UpgradeNode.of("mortar.flare", "Flare", 15)
            .inTier(1);
    private static final UpgradeCondition A_PAYLOAD = UpgradeCondition.owns(NAPALM.id())
            .or(UpgradeCondition.owns(TAR_SHELL.id())).or(UpgradeCondition.owns(CRYO.id()));

    private static final UpgradeNode BARRAGE = UpgradeNode.of("mortar.barrage", "Barrage", 35)
            .inTier(3);
    private static final UpgradeNode CARPET_BOMBING = UpgradeNode.of("mortar.carpet_bombing", "Carpet Bombing", 35)
            .inTier(3);
    private static final UpgradeNode QUICK_LOAD = UpgradeNode.of("mortar.quick_load", "Quick Load", 35)
            .withModifiers(TowerModifiers.normalLoad(-0.5f))
            .inTier(3);
    private static final UpgradeNode OVERCHARGE = UpgradeNode.of("mortar.overcharge", "Overcharge", 20)
            .withModifiers(TowerModifiers.heavyDamage(50f))
            .inTier(2);
    private static final UpgradeNode AFTERSHOCK = UpgradeNode.of("mortar.aftershock", "Aftershock", 15)
            .inTier(2);
    private static final UpgradeNode HEAVY_RACK = UpgradeNode.of("mortar.heavy_rack", "Heavy Rack", 15)
            .inTier(2);
    private static final UpgradeNode COATED_SHELLS = UpgradeNode.of("mortar.coated_shells", "Coated Shells", 5)
            .withRequires(A_PAYLOAD)
            .inTier(2);

    private static final UpgradeNode FUSION = UpgradeNode.of("mortar.fusion", "Fusion", 35)
            .inTier(4);
    private static final UpgradeNode RICH_MIX = UpgradeNode.of("mortar.rich_mix", "Rich Mix", 35)
            .inTier(4);
    private static final UpgradeNode FIRE_FOR_EFFECT = UpgradeNode.of("mortar.fire_for_effect", "Fire for Effect", 20)
            .after(FLARE)
            .withOwnArt()
            .inTier(4);
    private static final UpgradeNode LASTING_MIX = UpgradeNode.of("mortar.lasting_mix", "Lasting Mix", 15)
            .after(COATED_SHELLS)
            .withOwnArt()
            .inTier(3);
    /** Air Strike's price, Fusion's. */
    private static final UpgradeNode AIR_STRIKE = UpgradeNode.of("mortar.air_strike", "Air Strike", 40)
            .inTier(4);
    private static final UpgradeNode DEEP_CRACK = UpgradeNode.of("mortar.deep_crack", "Deep Crack", 5)
            .withOwnArt()
            .inTier(2);

    public static final UpgradeTree TREE = UpgradeTree.of(
            List.of(UpgradeTier.open().withMechanics(),
                    UpgradeTier.gated(60).withMechanics(),
                    UpgradeTier.gated(120).withBonus(TowerModifiers.range(1.6f)),
                    UpgradeTier.gated(200).withBonus(TowerModifiers.attackSpeed(0.15f)),
                    UpgradeTier.gated(UpgradeTier.TIER_FOUR_XP).withMechanics()),
            List.of(BIG_BORE, PREDICTIVE_FIRE,
                    PACKED_CHARGE, WIDE_CRATER,
                    CONCUSSION, SHRAPNEL, NAPALM, TAR_SHELL, CRYO, FLARE,
                    BARRAGE, CARPET_BOMBING, QUICK_LOAD, OVERCHARGE, AFTERSHOCK, HEAVY_RACK, COATED_SHELLS,
                    FUSION, RICH_MIX, LASTING_MIX, DEEP_CRACK, FIRE_FOR_EFFECT, AIR_STRIKE),
            List.of(UpgradeCluster.of("Shell charge", WIDE_CRATER, PACKED_CHARGE),
                    UpgradeCluster.of("Heavy shell", CONCUSSION, SHRAPNEL),
                    UpgradeCluster.of("Payload", NAPALM, TAR_SHELL, CRYO),
                    UpgradeCluster.of("Heavy or Normal", HEAVY_RACK, AFTERSHOCK),
                    UpgradeCluster.of("Loading", BARRAGE, CARPET_BOMBING, QUICK_LOAD),
                    UpgradeCluster.of("Order", FUSION, RICH_MIX)));

    public static final MechanicCatalogue<MortarMechanic> MECHANICS = MechanicCatalogue.of(
            entry(BIG_BORE.id(), () -> new BigBoreMechanic(1)),
            entry(PREDICTIVE_FIRE.id(), PredictiveFireMechanic::new),
            entry(UpgradeTree.tierNodeId(0), HeavyShellsMechanic::new),
            entry(UpgradeTree.tierNodeId(0), ShellSplashMechanic::new),
            entry(UpgradeTree.tierNodeId(1), CrackingShellsMechanic::new),
            entry(CONCUSSION.id(), ConcussionMechanic::new),
            entry(SHRAPNEL.id(), ShrapnelMechanic::new),
            entry(NAPALM.id(), () -> new PayloadMechanic(ShellKind.NAPALM)),
            entry(TAR_SHELL.id(), () -> new PayloadMechanic(ShellKind.TAR)),
            entry(CRYO.id(), () -> new PayloadMechanic(ShellKind.CRYO)),
            entry(FLARE.id(), FlareMechanic::new),
            entry(BARRAGE.id(), BarrageMechanic::new),
            entry(CARPET_BOMBING.id(), CarpetBombingMechanic::new),
            entry(HEAVY_RACK.id(), () -> new BigBoreMechanic(2)),
            entry(HEAVY_RACK.id(), () -> AftershockMechanic.ofHeavies(0.3f)),
            entry(AFTERSHOCK.id(), () -> AftershockMechanic.ofLightShells(0.75f)),
            entry(COATED_SHELLS.id(), CoatedShellsMechanic::new),
            entry(FUSION.id(), FusionMechanic::new),
            entry(RICH_MIX.id(), RichMixMechanic::new),
            entry(LASTING_MIX.id(), LastingMixMechanic::new),
            entry(DEEP_CRACK.id(), () -> new DeepCrackMechanic(DEEP_CRACK_STACKS, DOUBLE_CRACK_TIMES)),
            entry(UpgradeTree.tierNodeId(4), () -> new DoubleCrackMechanic(DOUBLE_CRACK_TIMES, DEEP_CRACK_STACKS)),
            entry(FIRE_FOR_EFFECT.id(), () -> new FireForEffectMechanic(2)),
            entry(AIR_STRIKE.id(), AirStrikeMechanic::new));

    private MortarUpgrades() {
    }
}
