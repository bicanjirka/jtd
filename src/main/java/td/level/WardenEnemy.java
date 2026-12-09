package td.level;

import td.effect.EffectKind;
import td.effect.HealTemplate;
import td.effect.ShieldTemplate;
import td.enemy.Ability;
import td.enemy.AbilityTerm;
import td.enemy.ApplyEffectAction;
import td.enemy.BodyArchetype;
import td.enemy.CastTime;
import td.enemy.EnemyDefinition;
import td.enemy.HealthThresholdTrigger;
import td.enemy.HivemindTrait;
import td.enemy.IdentifiedAbility;
import td.enemy.IdentifiedTrait;
import td.enemy.ImmunityTrait;
import td.enemy.OnCriticalHitTakenTrigger;
import td.enemy.OnDeathTrigger;
import td.enemy.OnceTrigger;
import td.enemy.PeriodicTrigger;
import td.enemy.RadiusTarget;
import td.enemy.Rank;
import td.enemy.RankedEnemy;
import td.enemy.SelfTarget;
import td.enemy.SpawnEnemiesAction;
import td.enemy.TimeSinceLastHitTrigger;

import java.util.ArrayList;
import java.util.List;

/**
 * The Warden boss chain: three Wardens, each weaker than the last, and the egg each leaves on death.
 * An egg hatches into the next Warden unless it is killed in time, and the last egg has no ability,
 * so the chain is finite and always ends. An egg stands still, so nothing may keep it from hatching: one held
 * silenced and too hard to kill would never leave the board. Every stage is unique: Boss rank only. A Warden calls
 * drones to its side and hardens for every ally near it, so its escort has to be cleared before it can be worn down.
 */
final class WardenEnemy {

    private static final int WARDEN_SCORE = 300;
    private static final int EGG_SCORE = 30;

    private WardenEnemy() {
    }

    /** Every stage and egg, each unique. */
    static List<RankedEnemy> chain() {
        return List.of(
                // Protection, not health, is what makes a hatch likely: the first egg shrugs off all but the
                // heaviest hits and each later one gives something up, until the last can simply be shot.
                RankedEnemy.unique(egg("wardensFinalEgg", "Warden's Final Egg",
                        "The last egg, sealed in amber: destroy it to end the encounter.",
                        new Shell(100f, 5f, 0f), List.of()), EGG_SCORE),
                // High enough that an un-upgraded weak tower does nothing; later stages weaken it.
                RankedEnemy.unique(warden("exhaustedWarden", "The Exhausted Warden", 5100,
                        "guardian of the hive, barely standing", new Shell(25f, 4f, 0f), "wardensFinalEgg"), WARDEN_SCORE),
                RankedEnemy.unique(egg("wardensSecondEgg", "Warden's Second Egg",
                        "Sealed in amber, it hatches into a weaker Warden if not destroyed in time.",
                        new Shell(200f, 10f, 50f),
                        List.of(IdentifiedTrait.anonymous(new ImmunityTrait(EffectKind.BURN)),
                                IdentifiedTrait.anonymous(new ImmunityTrait(EffectKind.FREEZE)),
                                IdentifiedTrait.anonymous(new ImmunityTrait(EffectKind.DAZED)),
                                IdentifiedTrait.anonymous(new ImmunityTrait(EffectKind.SILENCED))))
                        .withAbilities(hatchInto("exhaustedWarden")), EGG_SCORE),
                RankedEnemy.unique(warden("weakenedWarden", "The Weakened Warden", 8250,
                        "guardian of the hive, worn down from its last hatching",
                        new Shell(75f, 6f, 25f), "wardensSecondEgg"), WARDEN_SCORE),
                RankedEnemy.unique(egg("wardensFirstEgg", "Warden's First Egg",
                        "Sealed in amber, it hatches into a weaker Warden if not destroyed in time.",
                        new Shell(400f, 20f, 100f),
                        List.of(IdentifiedTrait.anonymous(new ImmunityTrait(EffectKind.BURN)),
                                IdentifiedTrait.anonymous(new ImmunityTrait(EffectKind.FREEZE)),
                                IdentifiedTrait.anonymous(new ImmunityTrait(EffectKind.CHILL)),
                                IdentifiedTrait.anonymous(new ImmunityTrait(EffectKind.DAZED)),
                                IdentifiedTrait.anonymous(new ImmunityTrait(EffectKind.SILENCED))))
                        .withAbilities(hatchInto("weakenedWarden")), EGG_SCORE),
                RankedEnemy.unique(warden("warden", "The Warden", 13500, "guardian of the hive, crested in gold",
                        new Shell(100f, 8f, 40f), "wardensFirstEgg"), WARDEN_SCORE));
    }

    /**
     * What one stage of the chain is protected by.
     *
     * @param resist     armor and magic resist, in points
     * @param plating    plating, and insulation too on an egg; a Warden has no insulation
     * @param resilience against crits; 100 is crit-immune. A Warden has none: it answers a crit with a shield,
     *                   and resilience would only mute its own ability
     */
    private record Shell(float resist, float plating, float resilience) {
    }

    private static EnemyDefinition egg(String id, String name, String description, Shell shell,
                                       List<IdentifiedTrait> traits) {
        return EnemyDefinition.of(id, name, 2250, 10, 0f, BodyArchetype.WARDEN_EGG)
                .withDescription(description)
                .withStats(shell.resist(), shell.resist(), shell.plating(), shell.plating(), 0f, 0f, shell.resilience(), 0f)
                .withIdentifiedTraits(traits);
    }

    private static List<Ability> hatchInto(String wardenId) {
        return List.of(new Ability(AbilityTerm.HATCH, new OnceTrigger(200), new SpawnEnemiesAction(wardenId, 1, true)));
    }

    /** One stage: "A {@code lead}.", the standing abilities every stage shares, and {@code eggId} left on death. */
    private static EnemyDefinition warden(String id, String name, int health, String lead, Shell shell, String eggId) {
        List<IdentifiedAbility> abilities = new ArrayList<>(List.of(
                IdentifiedAbility.anonymous(new Ability(AbilityTerm.REINFORCE, new PeriodicTrigger(100),
                        new SpawnEnemiesAction("drone", 2, false).atRank(Rank.ELITE)).withCast(CastTime.focused(30))),
                // Its plating only answers physical hits, so its own shield covers the other type.
                IdentifiedAbility.anonymous(new Ability(AbilityTerm.ARCANE_WARD, new PeriodicTrigger(200),
                        new ApplyEffectAction(ShieldTemplate.magicOnly(health * 0.075f, 200), new SelfTarget())).withCast(CastTime.walking(15))),
                IdentifiedAbility.anonymous(new Ability(AbilityTerm.AEGIS, new HealthThresholdTrigger(0.5f),
                        new ApplyEffectAction(ShieldTemplate.untilBroken(1000), new RadiusTarget(4.6875f))).withCast(CastTime.walking(20))),
                // Re-arms after each hit, so it fires every time it is left alone, not just once.
                IdentifiedAbility.anonymous(new Ability(AbilityTerm.RECOVER, new TimeSinceLastHitTrigger(200),
                        new ApplyEffectAction(new HealTemplate(health * 0.001f, 100), new SelfTarget())).withCast(CastTime.walking(10))),
                IdentifiedAbility.anonymous(new Ability(AbilityTerm.HARDEN, new OnCriticalHitTakenTrigger(),
                        new ApplyEffectAction(new ShieldTemplate(100f, 40), new SelfTarget())).withCooldown(10))));
        abilities.add(IdentifiedAbility.anonymous(new Ability(AbilityTerm.LAY_EGG, new OnDeathTrigger(),
                new SpawnEnemiesAction(eggId, 1, false))));
        return EnemyDefinition.of(id, name, health, 100, 0.64f, BodyArchetype.WARDEN)
                .withDescription("A " + lead + ".")
                .withStats(shell.resist(), shell.resist(), shell.plating(), 0f, -30f, 0f, shell.resilience(), 0f)
                .withTraits(List.of(
                        new HivemindTrait(5f, 10),
                        new ImmunityTrait(EffectKind.DAZED)))
                .withIdentifiedAbilities(List.copyOf(abilities));
    }
}
