package td.tower.beacon;

import td.tower.TowerModifiers;
import td.tower.upgrade.MechanicCatalogue;
import td.tower.upgrade.UpgradeCluster;
import td.tower.upgrade.UpgradeNode;
import td.tower.upgrade.UpgradeTier;
import td.tower.upgrade.UpgradeTree;
import td.util.TickRate;

import java.util.List;

import static td.tower.upgrade.MechanicCatalogue.entry;

/** The Beacon's upgrade tree and the mechanics its nodes bring: content the tower reads. */
public final class BeaconUpgrades {

    private static final int AFTERGLOW_TICKS = Math.round(2f * TickRate.TICKS_PER_SECOND);

    private static final UpgradeNode LANTERN = UpgradeNode.of("beacon.lantern", "Lantern", 10);
    private static final UpgradeNode AFTERGLOW = UpgradeNode.of("beacon.afterglow", "Afterglow", 5)
            .withModifiers(TowerModifiers.revealTime(AFTERGLOW_TICKS));

    private static final UpgradeNode SEARCHLIGHT = UpgradeNode.of("beacon.searchlight", "Searchlight", 5).inTier(1);
    private static final UpgradeNode LAST_LIGHT = UpgradeNode.of("beacon.last_light", "Last Light", 5).inTier(1);
    private static final UpgradeNode RINGLEADER = UpgradeNode.of("beacon.ringleader", "Ringleader", 5).inTier(1);
    private static final UpgradeNode KINSHIP = UpgradeNode.of("beacon.kinship", "Kinship", 5).inTier(1);
    private static final UpgradeNode MENTOR = UpgradeNode.of("beacon.mentor", "Mentor", 5).inTier(1);
    private static final UpgradeNode BREAKTHROUGH = UpgradeNode.of("beacon.breakthrough", "Breakthrough", 5).inTier(1);

    private static final UpgradeNode DAYLIGHT = UpgradeNode.of("beacon.daylight", "Daylight", 10).inTier(2);
    private static final UpgradeNode GLARE = UpgradeNode.of("beacon.glare", "Glare", 10).inTier(2);

    private static final UpgradeNode SANCTUARY = UpgradeNode.of("beacon.sanctuary", "Sanctuary", 15)
            .withEmission(TowerModifiers.disruptionTaken(0f))
            .inTier(3);
    private static final UpgradeNode PRISM = UpgradeNode.of("beacon.prism", "Prism", 20).inTier(3);

    public static final UpgradeTree TREE = UpgradeTree.of(
            List.of(UpgradeTier.open(),
                    UpgradeTier.gated(60).withMechanics(),
                    UpgradeTier.gated(120).withMechanics(),
                    UpgradeTier.gated(200).withMechanics(),
                    UpgradeTier.gated(500)),
            List.of(LANTERN, AFTERGLOW,
                    SEARCHLIGHT, LAST_LIGHT, RINGLEADER, KINSHIP, MENTOR, BREAKTHROUGH,
                    DAYLIGHT, GLARE,
                    SANCTUARY, PRISM),
            List.of(UpgradeCluster.of("Spotlight", SEARCHLIGHT, LAST_LIGHT, RINGLEADER),
                    UpgradeCluster.of("Lessons", KINSHIP, MENTOR, BREAKTHROUGH),
                    UpgradeCluster.of("Edge of light", DAYLIGHT, GLARE)));

    public static final MechanicCatalogue<BeaconMechanic> MECHANICS = MechanicCatalogue.of(
            entry(LANTERN.id(), LanternMechanic::new),
            entry(UpgradeTree.tierNodeId(1), SteadyLightMechanic::new),
            entry(UpgradeTree.tierNodeId(2), SelfLightMechanic::new),
            entry(UpgradeTree.tierNodeId(3), HeadStartMechanic::new),
            entry(SEARCHLIGHT.id(), SearchlightMechanic::new),
            entry(LAST_LIGHT.id(), LastLightMechanic::new),
            entry(RINGLEADER.id(), RingleaderMechanic::new),
            entry(KINSHIP.id(), KinshipMechanic::new),
            entry(MENTOR.id(), MentorMechanic::new),
            entry(BREAKTHROUGH.id(), BreakthroughMechanic::new),
            entry(DAYLIGHT.id(), DaylightMechanic::new),
            entry(GLARE.id(), GlareMechanic::new),
            entry(PRISM.id(), PrismMechanic::new));

    private BeaconUpgrades() {
    }
}
