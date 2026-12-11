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
import td.tower.targeting.TargetPriority;
import td.tower.upgrade.MechanicCatalogue;
import td.tower.upgrade.UpgradeCluster;
import td.tower.upgrade.UpgradeNode;
import td.tower.upgrade.UpgradeTier;
import td.tower.upgrade.UpgradeTree;

import java.util.List;

import static td.tower.upgrade.MechanicCatalogue.entry;

/** The Sniper's upgrade tree and the mechanics its nodes bring: content the tower reads. */
public final class SniperUpgrades {

    /** The shot every Fourth Shot node primes. */
    private static final int FOURTH = 4;

    /** Reads the same whichever node grants it. */
    private static final ProcPayload GRANTS_FRENZY = new ProcPayload.GrantStatus(TowerStatus.nextShots(TowerTerm.FRENZY, 3,
            TowerModifiers.attackSpeed(0.30f)).lengthenedByBuffs());

    private static final HitBonus STEADY_AIM_BONUS = perSteadyAimStack(
            HitAdjustment.attackSpeed(0.05f).plus(HitAdjustment.critChance(0.02f)).plus(HitAdjustment.accuracy(2f))
                    .plus(HitAdjustment.range(0.1f)));

    private static final UpgradeNode STEADY_AIM = UpgradeNode.of("sniper.steady_aim", "Steady Aim", 5)
            .withModifiers(TowerModifiers.aimStacks(5).plus(TowerModifiers.aimStacksPerShot(1)))
            .withHitBonus(STEADY_AIM_BONUS);
    private static final UpgradeNode RIFLING = UpgradeNode.of("sniper.rifling", "Rifling", 5)
            .withModifiers(TowerModifiers.critChance(0.10f));

    private static final UpgradeNode FOURTH_SHOT = UpgradeNode.of("sniper.fourth_shot", "Fourth Shot", 10)
            .withProc(everyFourthShotIs(TowerStatus.nextShots(TowerTerm.FOURTH_SHOT, 1, StatModifiers.none())
                    .withCapability(TowerCapability.GUARANTEED_CRIT)))
            .inTier(1);
    private static final UpgradeNode DEEP_BREATH = UpgradeNode.of("sniper.deep_breath", "Deep Breath", 10)
            .withModifiers(TowerModifiers.aimStacks(5))
            .after(STEADY_AIM)
            .inTier(1);
    private static final UpgradeNode KEEN_EYE = UpgradeNode.of("sniper.keen_eye", "Keen Eye", 10)
            .withHitBonus(perSteadyAimStack(HitAdjustment.critChance(0.03f).plus(HitAdjustment.range(0.1f))))
            .after(STEADY_AIM)
            .inTier(1);
    private static final UpgradeNode DEADEYE = UpgradeNode.of("sniper.deadeye", "Deadeye", 10)
            .withModifiers(TowerModifiers.critMultiplier(1.0f))
            .inTier(1);

    private static final UpgradeNode HEMORRHAGE = UpgradeNode.of("sniper.hemorrhage", "Hemorrhage", 5);
    private static final UpgradeNode RICOCHET = UpgradeNode.of("sniper.ricochet", "Ricochet", 5);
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

    private static final UpgradeNode EXECUTIONER = UpgradeNode.of("sniper.executioner", "Executioner", 20)
            .withTargeting(TargetPriority.EXECUTABLE_FIRST)
            .inTier(3);
    private static final UpgradeNode HEADHUNTER = UpgradeNode.of("sniper.headhunter", "Headhunter", 20)
            .withTargeting(TargetPriority.HUNTED_FIRST)
            .inTier(3);
    private static final UpgradeNode HEAVY_ROUNDS = UpgradeNode.of("sniper.heavy_rounds", "Heavy Rounds", 45)
            .withModifiers(TowerModifiers.damage(14f))
            .after(HEADHUNTER)
            .inTier(3);
    private static final UpgradeNode UNBROKEN_AIM = UpgradeNode.of("sniper.unbroken_aim", "Unbroken Aim", 35)
            .withModifiers(TowerModifiers.aimStacks(5))
            .after(DEEP_BREATH)
            .inTier(3);
    private static final UpgradeNode KILLING_SPREE = UpgradeNode.of("sniper.killing_spree", "Killing Spree", 40)
            .withProc(Proc.onKill(GRANTS_FRENZY))
            .after(EXECUTIONER)
            .withOwnArt()
            .inTier(3);

    public static final UpgradeTree TREE = UpgradeTree.of(
            List.of(UpgradeTier.open(),
                    UpgradeTier.gated(60).withBonus(TowerModifiers.range(1f)),
                    UpgradeTier.gated(120).withPerk("Sundering Rounds",
                            Proc.onHit(new ProcPayload.ApplyStacks(StackingDebuff.SUNDERED, 1))),
                    UpgradeTier.gated(200).withBonus(TowerModifiers.attackSpeed(0.15f)),
                    UpgradeTier.gated(500)),
            List.of(STEADY_AIM, RIFLING, HEMORRHAGE, RICOCHET,
                    FOURTH_SHOT, DEEP_BREATH, KEEN_EYE, DEADEYE,
                    EXPOSING_CRITS, SILVER_ROUND, HOLLOW_POINT, HARD_ROUNDS,
                    HEAVY_ROUNDS, EXECUTIONER, HEADHUNTER, UNBROKEN_AIM, KILLING_SPREE),
            List.of(UpgradeCluster.of("Aim", DEEP_BREATH, KEEN_EYE),
                    UpgradeCluster.of("On crit", HEMORRHAGE, RICOCHET),
                    UpgradeCluster.of("Ammo", SILVER_ROUND, HOLLOW_POINT),
                    UpgradeCluster.of("Finisher", HEADHUNTER, EXECUTIONER)));

    public static final MechanicCatalogue<SniperMechanic> MECHANICS = MechanicCatalogue.of(
            entry(HEMORRHAGE.id(), HemorrhageMechanic::new),
            entry(RICOCHET.id(), RicochetMechanic::new),
            entry(EXPOSING_CRITS.id(), ExposingMechanic::new),
            entry(EXECUTIONER.id(), ExecutionerMechanic::new),
            entry(HEADHUNTER.id(), HeadhunterMechanic::new));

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
