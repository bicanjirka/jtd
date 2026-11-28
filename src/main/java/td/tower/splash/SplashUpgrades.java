package td.tower.splash;

import td.tower.TowerModifiers;
import td.tower.upgrade.MechanicCatalogue;
import td.tower.upgrade.RangeNodes;
import td.tower.upgrade.UpgradeCluster;
import td.tower.upgrade.UpgradeCondition;
import td.tower.upgrade.UpgradeNode;
import td.tower.upgrade.UpgradeTier;
import td.tower.upgrade.UpgradeTree;

import java.util.List;

import static td.tower.upgrade.MechanicCatalogue.entry;

/** The Burst's upgrade tree and the mechanics its nodes bring: content the tower reads. */
public final class SplashUpgrades {

    private static final Hex DOOM = new DoomHex();
    private static final Hex BLIGHT = new BlightHex();
    private static final Hex BACKLASH = new BacklashHex();
    /** Every hex a Hexer can cast, each the one instance its mechanics hold. */
    public static final List<Hex> HEXES = List.of(DOOM, BLIGHT, BACKLASH);

    private static final UpgradeNode LONG_THROW = UpgradeNode.of(RangeNodes.RANGE_ID, "Long Throw", 5)
            .withModifiers(TowerModifiers.range(0.5f));
    private static final UpgradeNode FLINT_STONES = UpgradeNode.of("splash.flint_stones", "Flint Stones", 5)
            .withModifiers(TowerModifiers.armorPenetrationFlat(70f));
    private static final UpgradeNode SHARP_STONES = UpgradeNode.of("splash.sharp_stones", "Sharp Stones", 5)
            .withModifiers(TowerModifiers.damage(1f));

    public static final UpgradeNode STORMCALLER = UpgradeNode.of("splash.stormcaller", "Stormcaller", 10)
            .inTier(1);
    public static final UpgradeNode HEXER = UpgradeNode.of("splash.hexer", "Hexer", 10)
            .inTier(1);
    private static final UpgradeNode ARC = UpgradeNode.of("splash.arc", "Arc", 5)
            .after(STORMCALLER)
            .inTier(1);
    private static final UpgradeNode HEX_OF_DOOM = UpgradeNode.of("splash.hex_of_doom", "Hex of Doom", 5)
            .after(HEXER)
            .inTier(1);
    private static final UpgradeNode HEX_OF_BLIGHT = UpgradeNode.of("splash.hex_of_blight", "Hex of Blight", 5)
            .after(HEXER)
            .inTier(1);
    private static final UpgradeNode HEX_OF_BACKLASH = UpgradeNode.of("splash.hex_of_backlash", "Hex of Backlash", 15)
            .after(HEXER)
            .withOwnArt()
            .inTier(3);
    private static final UpgradeCondition A_HEX = UpgradeCondition.owns(HEX_OF_DOOM.id())
            .or(UpgradeCondition.owns(HEX_OF_BLIGHT.id()))
            .or(UpgradeCondition.owns(HEX_OF_BACKLASH.id()));

    private static final UpgradeNode RECKONING = UpgradeNode.of("splash.reckoning", "Reckoning", 10)
            .after(HEX_OF_DOOM)
            .withOwnArt()
            .inTier(2);
    private static final UpgradeNode BLIGHT_CLOUD = UpgradeNode.of("splash.blight_cloud", "Blight Cloud", 10)
            .after(HEX_OF_BLIGHT)
            .withOwnArt()
            .inTier(2);
    private static final UpgradeNode CONTAGION = UpgradeNode.of("splash.contagion", "Contagion", 5)
            .after(HEXER)
            .withOwnArt()
            .inTier(2);
    private static final UpgradeNode CHAIN_LIGHTNING = UpgradeNode.of("splash.chain_lightning", "Chain Lightning", 10)
            .after(ARC)
            .inTier(2);
    private static final UpgradeNode WILD_ARC = UpgradeNode.of("splash.wild_arc", "Wild Arc", 10)
            .after(ARC)
            .inTier(2);
    private static final UpgradeNode CONDUCTOR = UpgradeNode.of("splash.conductor", "Conductor", 5)
            .after(ARC)
            .withOwnArt()
            .inTier(2);
    private static final UpgradeNode HARD_STONES = UpgradeNode.of("splash.hard_stones", "Hard Stones", 10)
            .withModifiers(TowerModifiers.damage(7f))
            .inTier(3);
    private static final UpgradeNode LONG_THROW_2 = UpgradeNode.of(RangeNodes.RANGE_2_ID, "Long Throw II", 10)
            .withModifiers(TowerModifiers.range(1.2f))
            .inTier(2);

    private static final UpgradeNode SOUL_HARVEST = UpgradeNode.of("splash.soul_harvest", "Soul Harvest", 10)
            .after(HEXER)
            .withOwnArt()
            .inTier(3);
    private static final UpgradeNode CHOKING_HEXES = UpgradeNode.of("splash.choking_hexes", "Choking Hexes", 10)
            .after(HEXER)
            .withOwnArt()
            .inTier(3);
    private static final UpgradeNode TWIN_HEX = UpgradeNode.of("splash.twin_hex", "Twin Hex", 10)
            .withRequires(A_HEX)
            .withOwnArt()
            .inTier(3);
    private static final UpgradeNode SHOCKWAVE = UpgradeNode.of("splash.shockwave", "Shockwave", 15)
            .after(STORMCALLER)
            .inTier(3);
    private static final UpgradeNode THUNDERSTRIKE = UpgradeNode.of("splash.thunderstrike", "Thunderstrike", 15)
            .after(STORMCALLER)
            .inTier(3);
    private static final UpgradeNode HIGH_VOLTAGE = UpgradeNode.of("splash.high_voltage", "High Voltage", 5)
            .after(ARC)
            .withOwnArt()
            .inTier(3);
    private static final UpgradeNode FEEDBACK = UpgradeNode.of("splash.feedback", "Feedback", 10)
            .after(CONDUCTOR)
            .withOwnArt()
            .inTier(3);

    public static final UpgradeTree TREE = UpgradeTree.of(List.of(LONG_THROW, FLINT_STONES, SHARP_STONES))
            .with(STORMCALLER, HEXER, ARC, HEX_OF_DOOM, HEX_OF_BLIGHT,
                    RECKONING, BLIGHT_CLOUD, CONTAGION, CHAIN_LIGHTNING, WILD_ARC, CONDUCTOR,
                    LONG_THROW_2, HARD_STONES,
                    SOUL_HARVEST, HEX_OF_BACKLASH, CHOKING_HEXES, TWIN_HEX, SHOCKWAVE, THUNDERSTRIKE, HIGH_VOLTAGE,
                    FEEDBACK)
            .withCluster(UpgradeCluster.of("Stones", FLINT_STONES, SHARP_STONES))
            .withFork(UpgradeCluster.of("Stormcaller or Hexer", STORMCALLER, HEXER))
            .withCluster(UpgradeCluster.of("Hex", HEX_OF_DOOM, HEX_OF_BLIGHT))
            .withCluster(UpgradeCluster.of("Arc's path", CHAIN_LIGHTNING, WILD_ARC))
            .withCluster(UpgradeCluster.of("Storm", SHOCKWAVE, THUNDERSTRIKE))
            .withTiers(List.of(UpgradeTier.open(),
                    UpgradeTier.gated(60, 0).withBonus(TowerModifiers.areaRadius(0.3f).plus(TowerModifiers.blastEdge(0.6f))),
                    UpgradeTier.gated(120, 0).withMechanics(), UpgradeTier.gated(200, 0).withBonus(TowerModifiers.attackSpeed(0.25f))));

    public static final MechanicCatalogue<SplashMechanic> MECHANICS = MechanicCatalogue.of(
            entry(STORMCALLER.id(), StaticMechanic::new),
            entry(HEXER.id(), SoulbrandMechanic::new),
            entry(ARC.id(), ArcMechanic::new),
            entry(HEX_OF_DOOM.id(), () -> new HexMechanic(DOOM, 2)),
            entry(HEX_OF_BLIGHT.id(), () -> new HexMechanic(BLIGHT, 2)),
            entry(RECKONING.id(), ReckoningMechanic::new),
            entry(BLIGHT_CLOUD.id(), BlightCloudMechanic::new),
            entry(CONTAGION.id(), ContagionMechanic::new),
            entry(CHAIN_LIGHTNING.id(), ChainLightningMechanic::new),
            entry(WILD_ARC.id(), WildArcMechanic::new),
            entry(CONDUCTOR.id(), ConductorMechanic::new),
            entry(SOUL_HARVEST.id(), SoulHarvestMechanic::new),
            entry(HEX_OF_BACKLASH.id(), () -> new HexMechanic(BACKLASH, 3)),
            entry(CHOKING_HEXES.id(), ChokingHexesMechanic::new),
            entry(TWIN_HEX.id(), TwinHexMechanic::new),
            entry(SHOCKWAVE.id(), ShockwaveMechanic::new),
            entry(THUNDERSTRIKE.id(), ThunderstrikeMechanic::new),
            entry(HIGH_VOLTAGE.id(), HighVoltageMechanic::new),
            entry(FEEDBACK.id(), FeedbackMechanic::new),
            entry(UpgradeTree.tierNodeId(2), SpellMarkMechanic::new));

    private SplashUpgrades() {
    }
}
