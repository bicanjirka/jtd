package td.tower.sniper;

import td.effect.StackingDebuff;
import td.stat.StatModifiers;
import td.tower.TowerCapability;
import td.tower.TowerModifiers;
import td.tower.TowerStatus;
import td.tower.TowerTerm;
import td.tower.proc.HitAdjustment;
import td.tower.proc.HitBonus;
import td.tower.proc.HitScaling;
import td.tower.proc.Proc;
import td.tower.proc.ProcPayload;
import td.tower.targeting.ExecuteThreshold;
import td.tower.targeting.TargetPriority;
import td.tower.upgrade.MechanicCatalogue;
import td.tower.upgrade.UpgradeCluster;
import td.tower.upgrade.UpgradeNode;
import td.tower.upgrade.UpgradeTier;
import td.tower.upgrade.UpgradeTree;
import td.util.TickRate;

import java.util.List;
import java.util.Map;

import static td.tower.upgrade.MechanicCatalogue.entry;

/** The Sniper's upgrade tree and the mechanics its nodes bring: content the tower reads. */
public final class SniperUpgrades {

    /** The shot every Fourth Shot node primes. */
    private static final int FOURTH = 4;
    /** How far a ricochet hops, in cells. */
    private static final float HOP_REACH_CELLS = 3f;
    /** What a hop deals, a share of the shot or hop before it. */
    private static final float HOP_SHARE = 0.75f;
    /** The most hops a chain of crits makes. */
    private static final int MOST_CRIT_HOPS = 3;
    /** Hollow Point's Bleed, a share of what its hit dealt, for each cell walked. */
    private static final float BLEED_SHARE_PER_CELL = 0.10f;
    /** Grudge a hit that does not crit adds, as a share of the damage. */
    private static final float GRUDGE_STEP = 0.20f;
    private static final float GRUDGE_MOST = 1.00f;
    /** What each spell costs, in whole units of its bar. */
    private static final int SNAP_SHOT_COST = 2;
    private static final int LONG_SHOT_COST = 5;
    private static final float LONG_SHOT_AIM_SECONDS = 2f;
    /** What a Long Shot deals, in shots. */
    private static final float LONG_SHOT_DAMAGE = 6f;
    /** What every other enemy near a Long Shot's line takes, a share of the shot. */
    private static final float LONG_SHOT_LINE_SHARE = 0.5f;
    private static final float LONG_SHOT_WIDTH_CELLS = 0.3f;
    /** How many more shots Pursuit fires after a target that walked out of range. */
    private static final int PURSUIT_SHOTS = 2;

    /** Reads the same whichever node grants it. */
    private static final ProcPayload GRANTS_FRENZY = new ProcPayload.GrantStatus(TowerStatus.nextShots(TowerTerm.FRENZY, 3,
            TowerModifiers.attackSpeed(0.30f)).lengthenedByBuffs());

    private static final HitBonus STEADY_AIM_BONUS = perSteadyAimStack(
            HitAdjustment.attackSpeed(0.05f).plus(HitAdjustment.critChance(0.02f)).plus(HitAdjustment.accuracy(2f))
                    .plus(HitAdjustment.range(0.1f)));

    private static final UpgradeNode RIFLING = UpgradeNode.of("sniper.rifling", "Rifling", 5)
            .withModifiers(TowerModifiers.critChance(0.10f));

    private static final UpgradeNode FOURTH_SHOT = UpgradeNode.of("sniper.fourth_shot", "Fourth Shot", 10)
            .withProc(everyFourthShotIs(TowerStatus.nextShots(TowerTerm.FOURTH_SHOT, 1, StatModifiers.none())
                    .withCapability(TowerCapability.GUARANTEED_CRIT)))
            .inTier(1);
    private static final UpgradeNode DEEP_BREATH = UpgradeNode.of("sniper.deep_breath", "Deep Breath", 10)
            .withModifiers(TowerModifiers.aimStacks(5))
            .inTier(1);
    private static final UpgradeNode KEEN_EYE = UpgradeNode.of("sniper.keen_eye", "Keen Eye", 10)
            .withHitBonus(perSteadyAimStack(HitAdjustment.critChance(0.03f).plus(HitAdjustment.range(0.1f))))
            .inTier(1);
    private static final UpgradeNode DEADEYE = UpgradeNode.of("sniper.deadeye", "Deadeye", 10)
            .withModifiers(TowerModifiers.critMultiplier(1.0f))
            .inTier(1);

    private static final UpgradeNode RICOCHET_ALWAYS = UpgradeNode.of("sniper.ricochet_always", "Ricochet: Always", 10);
    private static final UpgradeNode RICOCHET_ON_CRIT = UpgradeNode.of("sniper.ricochet_on_crit", "Ricochet: On Crit", 10);
    private static final UpgradeNode EXPOSING_CRITS = UpgradeNode.of("sniper.exposing_crits", "Exposing Crits", 5)
            .inTier(2);
    private static final UpgradeNode SILVER_ROUND = UpgradeNode.of("sniper.silver_round", "Silver Round", 25)
            .withProc(everyFourthShotIs(TowerStatus.nextShots(TowerTerm.SILVER_ROUND, 1,
                    TowerModifiers.damage(37f).plus(TowerModifiers.magicPenetration(1f))).withCapability(TowerCapability.MAGIC_DAMAGE)))
            .after(FOURTH_SHOT)
            .inTier(2);
    private static final UpgradeNode HOLLOW_POINT = UpgradeNode.of("sniper.hollow_point", "Hollow Point", 25)
            .withProc(everyFourthShotIs(TowerStatus.nextShots(TowerTerm.HOLLOW_POINT, 1,
                    TowerModifiers.damage(36f))))
            .after(FOURTH_SHOT)
            .inTier(2);
    private static final UpgradeNode HARD_ROUNDS = UpgradeNode.of("sniper.hard_rounds", "Hard Rounds", 20)
            .withModifiers(TowerModifiers.damage(12f))
            .inTier(2);

    private static final UpgradeNode HEAVY_ROUNDS = UpgradeNode.of("sniper.heavy_rounds", "Heavy Rounds", 40)
            .withModifiers(TowerModifiers.damage(14f))
            .inTier(3);
    private static final UpgradeNode KILLING_SPREE = UpgradeNode.of("sniper.killing_spree", "Killing Spree", 40)
            .withProc(Proc.onKill(GRANTS_FRENZY))
            .inTier(3);
    private static final UpgradeNode SNAP_SHOT = UpgradeNode.of("sniper.snap_shot", "Snap Shot", 15)
            .inTier(3);

    private static final UpgradeNode HEADHUNTER = UpgradeNode.of("sniper.headhunter", "Headhunter", 20)
            .withTargeting(TargetPriority.HUNTED_FIRST)
            .after(HEAVY_ROUNDS)
            .inTier(4);
    private static final UpgradeNode EXECUTIONER = UpgradeNode.of("sniper.executioner", "Executioner", 20)
            .withTargeting(TargetPriority.EXECUTABLE_FIRST)
            .after(KILLING_SPREE)
            .inTier(4);
    private static final UpgradeNode LONG_SHOT = UpgradeNode.of("sniper.long_shot", "Long Shot", 25)
            .inTier(4);

    public static final UpgradeTree TREE = UpgradeTree.of(
            List.of(UpgradeTier.open()
                            .withBonus(TowerModifiers.aimStacks(5).plus(TowerModifiers.aimStacksPerShot(1)))
                            .withHitBonus(STEADY_AIM_BONUS),
                    UpgradeTier.gated(60).withBonus(TowerModifiers.range(1f)),
                    UpgradeTier.gated(120).withPerk("Sundering Rounds",
                            Proc.onHit(new ProcPayload.ApplyStacks(StackingDebuff.SUNDERED, 1))),
                    UpgradeTier.gated(200).withBonus(TowerModifiers.attackSpeed(0.15f)),
                    UpgradeTier.gated(UpgradeTier.TIER_FOUR_XP).withMechanics()),
            List.of(RIFLING, RICOCHET_ALWAYS, RICOCHET_ON_CRIT,
                    FOURTH_SHOT, DEEP_BREATH, KEEN_EYE, DEADEYE,
                    EXPOSING_CRITS, SILVER_ROUND, HOLLOW_POINT, HARD_ROUNDS,
                    HEAVY_ROUNDS, KILLING_SPREE, SNAP_SHOT,
                    HEADHUNTER, EXECUTIONER, LONG_SHOT),
            List.of(UpgradeCluster.of("Ricochet", RICOCHET_ALWAYS, RICOCHET_ON_CRIT),
                    UpgradeCluster.of("Aim", DEEP_BREATH, KEEN_EYE),
                    UpgradeCluster.of("Ammo", SILVER_ROUND, HOLLOW_POINT),
                    UpgradeCluster.of("Rounds", HEAVY_ROUNDS, KILLING_SPREE),
                    UpgradeCluster.of("Finisher", HEADHUNTER, EXECUTIONER)));

    public static final MechanicCatalogue<SniperMechanic> MECHANICS = MechanicCatalogue.of(
            entry(RICOCHET_ALWAYS.id(), () -> new RicochetMechanic(Ricochet.always(HOP_REACH_CELLS, HOP_SHARE))),
            entry(RICOCHET_ON_CRIT.id(), () -> new RicochetMechanic(
                    Ricochet.onCrit(HOP_REACH_CELLS, HOP_SHARE, MOST_CRIT_HOPS))),
            entry(HOLLOW_POINT.id(), () -> new HollowPointMechanic(BLEED_SHARE_PER_CELL)),
            entry(EXPOSING_CRITS.id(), ExposingMechanic::new),
            entry(EXECUTIONER.id(), () -> new ExecutionerMechanic(ExecuteThreshold.EXECUTIONER)),
            entry(HEADHUNTER.id(), () -> new HeadhunterMechanic(GRUDGE_STEP, GRUDGE_MOST)),
            entry(SNAP_SHOT.id(), () -> new SnapShotMechanic(SNAP_SHOT_COST)),
            entry(LONG_SHOT.id(), () -> new LongShotMechanic(LONG_SHOT_COST, new LongShot(
                    Math.round(LONG_SHOT_AIM_SECONDS * TickRate.TICKS_PER_SECOND), LONG_SHOT_DAMAGE,
                    LONG_SHOT_LINE_SHARE, LONG_SHOT_WIDTH_CELLS))),
            entry(UpgradeTree.tierNodeId(4), () -> new PursuitMechanic(PURSUIT_SHOTS)));

    /** The barrel each pick of rounds gives the rifle. */
    public static final Map<String, BarrelKind> BARRELS = Map.of(
            HEAVY_ROUNDS.id(), BarrelKind.HEAVY,
            KILLING_SPREE.id(), BarrelKind.RIBBONED);

    private SniperUpgrades() {
    }

    private static HitBonus perSteadyAimStack(HitAdjustment adjustment) {
        return HitBonus.per(new HitScaling.PerFocus(TowerTerm.STEADY_AIM, 0), adjustment);
    }

    /** Every fourth shot is {@code round}. */
    private static Proc everyFourthShotIs(TowerStatus round) {
        return Proc.everyNthShot(FOURTH, new ProcPayload.GrantStatus(round));
    }
}
