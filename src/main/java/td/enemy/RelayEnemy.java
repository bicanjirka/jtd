package td.enemy;

import td.board.BoardMood;
import td.board.Darkness;
import td.effect.Cleanse;
import td.effect.HealTemplate;
import td.effect.ShieldTemplate;
import td.effect.SprintTemplate;

import java.util.List;

/**
 * The Relay ({@code relay}): a signal post that calls Walkers a rank below its own (Grunts at Grunt and Soldier) the
 * first time it is hurt, more with rank and unpaid from Elite, and from Veteran a second, unpaid call of tougher Walkers
 * once badly hurt, sent on ahead of it as a Champion, and a small unpaid call each time it is frozen. It is heavily
 * insulated, more with rank, so a burn or any other small magic hit does next to nothing to it. Kill it in
 * one blow, or fight what it calls. Its boss is the Blackout, at half a Champion's pace.
 */
final class RelayEnemy {

    private RelayEnemy() {
    }

    static void registerIn(EnemyCatalog catalog) {
        catalog.register(RankedEnemy
                .startingAt(EnemyDefinition.of("relay", "Relay", 59, 1, 1.1f, BodyArchetype.RELAY)
                                .withDescription("Calls for help when hurt; kill it in one blow.")
                                .withInsulation(15f)
                                .withIdentifiedAbilities(List.of(alarm(1, Rank.GRUNT))),
                        RankGrowth.stepped(128, 405, 1184, 4795).paying(2, 2, 3, 4))
                .thenAt(Rank.SOLDIER, e -> e
                        .withInsulation(20f)
                        .withAdditionalAbilities(List.of(alarm(2, Rank.GRUNT))))
                .thenAt(Rank.VETERAN, e -> e
                        .withInsulation(30f)
                        .withAdditionalAbilities(List.of(alarm(3, Rank.SOLDIER), distress(3, Rank.SOLDIER),
                                frozenSignal(2, Rank.SOLDIER))))
                .thenAt(Rank.ELITE, e -> e
                        .withStats(10f, 10f, 5f, 50f, 10f, 0f, 20f, 15f)
                        .withAdditionalAbilities(List.of(unpaidAlarm(5, Rank.VETERAN), distress(4, Rank.VETERAN),
                                frozenSignal(2, Rank.VETERAN))))
                .thenAt(Rank.CHAMPION, e -> e
                        .withStats(25f, 25f, 5f, 100f, 15f, 60f, 40f, 35f)
                        .withAdditionalAbilities(List.of(unpaidAlarm(10, Rank.VETERAN), signalAhead(5, Rank.ELITE),
                                frozenSignal(3, Rank.ELITE))))
                .thenBoss(270, e -> e
                        .withDisplayName("Relay, the Blackout")
                        .withDescription("It puts out your Beacons and signals its host: stop it as a lamp blinks.")
                        .withArchetype(BodyArchetype.BLACKOUT)
                        .withHealthAndPrice(15_000, 90)
                        .withBaseSpeed(0.55f)
                        .withoutAbility("alarm")
                        .withoutAbility("distress")
                        .withoutAbility("frozenSignal")
                        .withPhases(Phases.startingIn(BoardMood.dark(Darkness.BLACK))
                                .thenAtHealth(0.75f, BoardMood.dark(Darkness.DARK))
                                .thenAtHealth(0.5f, BoardMood.dark(Darkness.DIM))
                                .thenAtHealth(0.25f, BoardMood.calm()))
                        .withAdditionalAbilities(List.of(
                                IdentifiedAbility.anonymous(new Ability(AbilityTerm.BLACKOUT, PhaseBeganTrigger.each(),
                                        new BlackoutAction(4))),
                                IdentifiedAbility.anonymous(new Ability(AbilityTerm.BLACKOUT, new OnDeathTrigger(),
                                        new RelightAction())),
                                squad(0, "walker", 5), squad(1, "knight", 4), squad(2, "walker", 5), squad(3, "runner", 6),
                                signals(new PeriodicTrigger(80).inPhases(0, 2)), signals(new PeriodicTrigger(40).fromPhase(3)))))
                .build());
    }

    /** Its signals; each arm is lost with a phase, the sprint's never. */
    private static IdentifiedAbility signals(PeriodicTrigger every) {
        return IdentifiedAbility.anonymous(new Ability(AbilityTerm.SIGNALS, every, new SignalAction(List.of(
                new CleanseAction(new BoardTarget(), Cleanse.strongestDebuff()),
                new ApplyEffectAction(HealTemplate.ofHealth(0.03f, 20), new BoardTarget()),
                new ApplyEffectAction(ShieldTemplate.ofHealthUntilBroken(0.03f), new BoardTarget()),
                new ApplyEffectAction(new SprintTemplate(60), new BoardTarget()))))
                .withCast(CastTime.walking(20)));
    }

    private static IdentifiedAbility squad(int phase, String definitionId, int members) {
        return IdentifiedAbility.anonymous(new Ability(AbilityTerm.REINFORCE, new PhaseBeganTrigger(phase),
                SquadAction.ofElites(definitionId, members, 0.02f)));
    }

    /** The call it sends the first time it is hurt; what it calls is weaker than itself, so its body carries its weight. */
    private static IdentifiedAbility alarm(int walkers, Rank rank) {
        return IdentifiedAbility.named("alarm", new Ability(AbilityTerm.REINFORCE, new OnFirstDamageTakenTrigger(),
                new SpawnEnemiesAction("walker", AbilitySpawnShape.brood(walkers, 1f, 1f), false).atRank(rank)));
    }

    /** The same call from Elite on, paying nothing, since a large call that pays would outpay the Relay many times. */
    private static IdentifiedAbility unpaidAlarm(int walkers, Rank rank) {
        return IdentifiedAbility.named("alarm", new Ability(AbilityTerm.REINFORCE, new OnFirstDamageTakenTrigger(),
                new SpawnEnemiesAction("walker", AbilitySpawnShape.brood(walkers, 1f, 0f), false).atRank(rank)));
    }

    /** The call it sends once badly hurt: Walkers tougher than their rank, paying nothing. */
    private static IdentifiedAbility distress(int walkers, Rank rank) {
        return IdentifiedAbility.named("distress", new Ability(AbilityTerm.REINFORCE, new HealthThresholdTrigger(0.25f),
                new SpawnEnemiesAction("walker", AbilitySpawnShape.brood(walkers, 1.5f, 0f), false).atRank(rank)).withCast(CastTime.focused(20)));
    }

    /** The call once badly hurt, sent on ahead of it so the Walkers meet the towers it has not reached yet. */
    private static IdentifiedAbility signalAhead(int walkers, Rank rank) {
        return IdentifiedAbility.named("distress", new Ability(AbilityTerm.SIGNAL_AHEAD, new HealthThresholdTrigger(0.25f),
                new SpawnEnemiesAction("walker", AbilitySpawnShape.brood(walkers, 1.5f, 0f), false).atRank(rank).ahead(4f))
                .withCast(CastTime.focused(20)));
    }

    /** The call a freeze sets off, unpaid, since a tower that freezes often would otherwise farm it. */
    private static IdentifiedAbility frozenSignal(int walkers, Rank rank) {
        return IdentifiedAbility.named("frozenSignal", new Ability(AbilityTerm.FROZEN_SIGNAL, new OnFreezeTrigger(),
                new SpawnEnemiesAction("walker", AbilitySpawnShape.brood(walkers, 1f, 0f), false).atRank(rank)).withCooldown(20));
    }
}
