package td.tower.burst;

import td.tower.TowerModifiers;
import td.tower.upgrade.MechanicCatalogue;
import td.tower.upgrade.RangeNodes;
import td.tower.upgrade.UpgradeCluster;
import td.tower.upgrade.UpgradeCondition;
import td.tower.upgrade.UpgradeNode;
import td.tower.upgrade.UpgradeTier;
import td.tower.upgrade.UpgradeTree;

import java.util.List;
import java.util.Map;

import static td.tower.upgrade.MechanicCatalogue.entry;

/** The Burst's upgrade tree and the mechanics its nodes bring: content the tower reads. */
public final class BurstUpgrades {

    private static final Hex DOOM = new DoomHex();
    private static final Hex BLIGHT = new BlightHex();
    private static final Hex BACKLASH = new BacklashHex();
    /** Every hex a Hexer can cast, each the one instance its mechanics hold. */
    public static final List<Hex> HEXES = List.of(DOOM, BLIGHT, BACKLASH);

    private static final UpgradeNode LONG_THROW = UpgradeNode.of(RangeNodes.RANGE_ID, "Long Throw", 5)
            .withModifiers(TowerModifiers.range(0.5f));
    private static final UpgradeNode FLINT_STONES = UpgradeNode.of("burst.flint_stones", "Flint Stones", 5)
            .withModifiers(TowerModifiers.armorPenetrationFlat(70f));
    private static final UpgradeNode SHARP_STONES = UpgradeNode.of("burst.sharp_stones", "Sharp Stones", 5)
            .withModifiers(TowerModifiers.damage(1f));

    public static final UpgradeNode STORMCALLER = UpgradeNode.of("burst.stormcaller", "Stormcaller", 10)
            .inTier(1);
    public static final UpgradeNode HEXER = UpgradeNode.of("burst.hexer", "Hexer", 10)
            .inTier(1);
    private static final UpgradeNode ARC = UpgradeNode.of("burst.arc", "Arc", 5)
            .after(STORMCALLER)
            .inTier(1);
    private static final UpgradeNode HEX_OF_DOOM = UpgradeNode.of("burst.hex_of_doom", "Hex of Doom", 5)
            .after(HEXER)
            .inTier(1);
    private static final UpgradeNode HEX_OF_BLIGHT = UpgradeNode.of("burst.hex_of_blight", "Hex of Blight", 5)
            .after(HEXER)
            .inTier(1);
    private static final UpgradeNode HEX_OF_BACKLASH = UpgradeNode.of("burst.hex_of_backlash", "Hex of Backlash", 30)
            .after(HEXER)
            .withOwnArt()
            .inTier(3);
    private static final UpgradeCondition A_HEX = UpgradeCondition.owns(HEX_OF_DOOM.id())
            .or(UpgradeCondition.owns(HEX_OF_BLIGHT.id()))
            .or(UpgradeCondition.owns(HEX_OF_BACKLASH.id()));

    private static final UpgradeNode RECKONING = UpgradeNode.of("burst.reckoning", "Reckoning", 20)
            .after(HEX_OF_DOOM)
            .withOwnArt()
            .inTier(2);
    private static final UpgradeNode BLIGHT_CLOUD = UpgradeNode.of("burst.blight_cloud", "Blight Cloud", 15)
            .after(HEX_OF_BLIGHT)
            .withOwnArt()
            .inTier(2);
    private static final UpgradeNode CONTAGION = UpgradeNode.of("burst.contagion", "Contagion", 5)
            .after(HEXER)
            .withOwnArt()
            .inTier(2);
    private static final UpgradeNode CHAIN_LIGHTNING = UpgradeNode.of("burst.chain_lightning", "Chain Lightning", 15)
            .after(ARC)
            .inTier(2);
    private static final UpgradeNode WILD_ARC = UpgradeNode.of("burst.wild_arc", "Wild Arc", 15)
            .after(ARC)
            .inTier(2);
    private static final UpgradeNode CONDUCTOR = UpgradeNode.of("burst.conductor", "Conductor", 5)
            .after(ARC)
            .withOwnArt()
            .inTier(2);
    private static final UpgradeNode HARD_STONES = UpgradeNode.of("burst.hard_stones", "Hard Stones", 55)
            .withModifiers(TowerModifiers.damage(7f))
            .inTier(3);
    private static final UpgradeNode LONG_THROW_2 = UpgradeNode.of(RangeNodes.RANGE_2_ID, "Long Throw II", 15)
            .withModifiers(TowerModifiers.range(1.2f))
            .inTier(2);

    private static final UpgradeNode SOUL_HARVEST = UpgradeNode.of("burst.soul_harvest", "Soul Harvest", 25)
            .after(HEXER)
            .withOwnArt()
            .inTier(3);
    private static final UpgradeNode CHOKING_HEXES = UpgradeNode.of("burst.choking_hexes", "Choking Hexes", 25)
            .after(HEXER)
            .withOwnArt()
            .inTier(3);
    private static final UpgradeNode TWIN_HEX = UpgradeNode.of("burst.twin_hex", "Twin Hex", 15)
            .withRequires(A_HEX)
            .withOwnArt()
            .inTier(3);
    private static final UpgradeNode SHOCKWAVE = UpgradeNode.of("burst.shockwave", "Shockwave", 40)
            .after(STORMCALLER)
            .inTier(3);
    private static final UpgradeNode THUNDERSTRIKE = UpgradeNode.of("burst.thunderstrike", "Thunderstrike", 40)
            .after(STORMCALLER)
            .inTier(3);
    private static final UpgradeNode HIGH_VOLTAGE = UpgradeNode.of("burst.high_voltage", "High Voltage", 5)
            .after(ARC)
            .withOwnArt()
            .inTier(3);
    private static final UpgradeNode FEEDBACK = UpgradeNode.of("burst.feedback", "Feedback", 20)
            .after(CONDUCTOR)
            .withOwnArt()
            .inTier(3);

    public static final UpgradeTree TREE = UpgradeTree.forked(
            List.of(UpgradeTier.open().withMechanics(),
                    UpgradeTier.gated(60).withBonus(TowerModifiers.areaRadius(0.3f).plus(TowerModifiers.blastEdge(0.6f))),
                    UpgradeTier.gated(120).withMechanics(),
                    UpgradeTier.gated(200).withBonus(TowerModifiers.attackSpeed(0.25f)),
                    UpgradeTier.gated(UpgradeTier.TIER_FOUR_XP)),
            List.of(LONG_THROW, FLINT_STONES, SHARP_STONES,
                    STORMCALLER, HEXER, ARC, HEX_OF_DOOM, HEX_OF_BLIGHT,
                    RECKONING, BLIGHT_CLOUD, CONTAGION, CHAIN_LIGHTNING, WILD_ARC, CONDUCTOR,
                    LONG_THROW_2, HARD_STONES,
                    SOUL_HARVEST, HEX_OF_BACKLASH, CHOKING_HEXES, TWIN_HEX, SHOCKWAVE, THUNDERSTRIKE, HIGH_VOLTAGE,
                    FEEDBACK),
            UpgradeCluster.of("Stormcaller or Hexer", STORMCALLER, HEXER),
            List.of(UpgradeCluster.of("Stones", FLINT_STONES, SHARP_STONES),
                    UpgradeCluster.of("Hex", HEX_OF_DOOM, HEX_OF_BLIGHT),
                    UpgradeCluster.of("Arc's path", CHAIN_LIGHTNING, WILD_ARC),
                    UpgradeCluster.of("Storm", SHOCKWAVE, THUNDERSTRIKE)));

    public static final MechanicCatalogue<BurstMechanic> MECHANICS = MechanicCatalogue.of(
            entry(UpgradeTree.tierNodeId(0), SplashMechanic::new),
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

    /** The stone each stone node makes the Burst throw; the one bought last is the one it throws. */
    public static final Map<String, StoneKind> STONES = Map.of(
            FLINT_STONES.id(), StoneKind.FLINT,
            SHARP_STONES.id(), StoneKind.SHARP,
            HARD_STONES.id(), StoneKind.HARD);

    private BurstUpgrades() {
    }

    /** The side of the fork {@code node} belongs to: none for a node either side may buy. */
    public static BurstTower.Fork forkOf(UpgradeNode node) {
        List<UpgradeNode> path = TREE.pathTo(node);
        if (path.contains(STORMCALLER)) {
            return BurstTower.Fork.STORMCALLER;
        }
        return path.contains(HEXER) ? BurstTower.Fork.HEXER : BurstTower.Fork.NONE;
    }
}
