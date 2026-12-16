package td.enemy;

import td.board.BoardMood;
import td.board.Darkness;
import td.effect.Cleanse;
import td.effect.EffectKind;
import td.effect.EffectTemplate;
import td.effect.HealTemplate;
import td.effect.KneelTemplate;
import td.effect.ShieldTemplate;

import java.util.List;

/**
 * The Templar ({@code templar}): magic barely touches it, and it has little armor, so physical damage handles it
 * nearly as it handles a Walker. From Soldier its ward also blunts every small magic hit; from Veteran it slowly heals
 * and raises a shield against magic, holding until broken, once badly hurt. A Champion cannot be Dazed and shakes off
 * what holds it far sooner; every few seconds it lifts the strongest debuff from each ally near it, and as it dies it
 * leaves each of them a shield against magic like its own. Its boss is the Vigil: what weakens
 * it lights its candles, and once all are lit it absolves itself, behind a shield nothing goes past from the second phase
 * on; in the last it throws off its armor and runs, and kneels once on the way.
 */
final class TemplarEnemy {

    private static final float CHAMPION_BULWARK = 880f;
    private static final float BLESSING_RADIUS_CELLS = 3f;

    private static final CandleRule CANDLES = new CandleRule(6, 40, 120, 2);

    /** How long the night it fell in holds before the dawn. */
    private static final int DAWN_TICKS = 14;

    private static final KneelRule LAST_PRAYER = new KneelRule(new KneelTemplate(60), 1f / 3f);

    private TemplarEnemy() {
    }

    static void registerIn(EnemyCatalog catalog) {
        catalog.register(RankedEnemy
                .startingAt(EnemyDefinition.of("templar", "Templar", 114, 3, 1.28f, BodyArchetype.TEMPLAR)
                        .withDescription("Spells slide off its ward; a blade does not.")
                        .withMagicResist(50f),
                        RankGrowth.stepped(179, 502, 1367, 5001).paying(5, 8, 16, 32))
                .thenAt(Rank.SOLDIER, e -> e
                        .withMagicResist(70f)
                        .withInsulation(5f))
                .thenAt(Rank.VETERAN, e -> e
                        .withStats(10f, 120f, 0f, 10f, 0f, 15f, 0f, 15f)
                        .withAdditionalAbilities(List.of(bulwark(240f)))
                        .withAdditionalTraits(List.of(regeneration(4f))))
                .thenAt(Rank.ELITE, e -> e
                        .withStats(20f, 160f, 0f, 10f, 0f, 20f, 10f, 30f)
                        .withAdditionalAbilities(List.of(bulwark(480f)))
                        .withAdditionalTraits(List.of(regeneration(8f))))
                .thenAt(Rank.CHAMPION, e -> e
                        .withStats(30f, 220f, 0f, 25f, 0f, 60f, 20f, 45f)
                        .withAdditionalAbilities(List.of(bulwark(CHAMPION_BULWARK), dispel(), martyr(CHAMPION_BULWARK)))
                        .withAdditionalTraits(List.of(regeneration(16f),
                                IdentifiedTrait.anonymous(new ImmunityTrait(EffectKind.DAZED)))))
                .thenBoss(285, e -> e
                        .withDisplayName("Templar, the Vigil")
                        .withDescription("Too many kinds of debuff at once, and it sheds them all and heals.")
                        .withArchetype(BodyArchetype.VIGIL)
                        .withHealthAndPrice(26_000, 95)
                        .withBaseSpeed(0.64f)
                        .withStats(120f, 200f, 0f, 10f, 0f, 60f, 20f, 45f)
                        .withoutTrait("regeneration")
                        .withoutAbility("bulwark")
                        .withoutAbility("dispel")
                        .withoutAbility("martyr")
                        .withMoreTraits(List.of(new ImmunityTrait(EffectKind.SILENCED),
                                ShieldedImmunityTrait.consecrated(),
                                new PhasedTrait(PhaseSpan.from(2), new RecklessTrait(TraitTerm.MARTYR, 120f, 200f, 2f))))
                        .withMechanics(List.of(CANDLES, LAST_PRAYER))
                        // The cleanse before the heal, which what it lifts would spoil, and before the shield.
                        .withMoreAbilities(List.of(
                                onceLit(AbilityTerm.ABSOLUTION, 0, new CleanseAction(new SelfTarget(), Cleanse.everyDebuff())),
                                onceLit(AbilityTerm.ABSOLUTION, 0, onItself(HealTemplate.ofHealth(0.0275f, 20))),
                                onceLit(AbilityTerm.DIVINE_SHIELD, 1, onItself(ShieldTemplate.ofHealthAgainstAll(0.08f))),
                                new Ability(AbilityTerm.DIVINE_SHIELD, new PhaseBeganTrigger(2),
                                        new CleanseAction(new SelfTarget(), Cleanse.restoratives())),
                                new Ability(AbilityTerm.LAST_PRAYER, new HealthThresholdTrigger(0.2f),
                                        new MechanicAction(LAST_PRAYER))))
                        .withPhases(Phases.startingIn(BoardMood.calm())
                                .thenAtHealth(0.666f, BoardMood.dark(Darkness.DARK))
                                .thenAtHealth(0.333f, BoardMood.dark(Darkness.BLACK)))
                        .withMoodHeld(DAWN_TICKS))
                .build());
    }

    /** What it does as the last of its candles lights, from {@code phase} on. */
    private static Ability onceLit(AbilityTerm term, int phase, AbilityAction action) {
        return new Ability(term, CANDLES.lit(), action).inPhases(PhaseSpan.from(phase));
    }

    private static ApplyEffectAction onItself(EffectTemplate template) {
        return new ApplyEffectAction(template, new SelfTarget());
    }

    private static IdentifiedTrait regeneration(float pointsPerSecond) {
        return IdentifiedTrait.named("regeneration", new RegenerationTrait(pointsPerSecond));
    }

    /** Lifts the whole of the strongest debuff from each ally near it, casting on the move. */
    private static IdentifiedAbility dispel() {
        return IdentifiedAbility.named("dispel", new Ability(AbilityTerm.DISPEL, new PeriodicTrigger(100),
                new CleanseAction(new RadiusTarget(BLESSING_RADIUS_CELLS), Cleanse.strongestDebuff()))
                .withCast(CastTime.walking(20)));
    }

    /** As it dies: each ally near it takes up a shield against magic like its own. */
    private static IdentifiedAbility martyr(float points) {
        return IdentifiedAbility.named("martyr", new Ability(AbilityTerm.MARTYR, new OnDeathTrigger(),
                new ApplyEffectAction(ShieldTemplate.magicOnlyUntilBroken(points), new RadiusTarget(BLESSING_RADIUS_CELLS))));
    }

    /** The shield against magic it raises once badly hurt. */
    private static IdentifiedAbility bulwark(float points) {
        return IdentifiedAbility.named("bulwark", new Ability(AbilityTerm.BULWARK, new HealthThresholdTrigger(0.333f),
                new ApplyEffectAction(ShieldTemplate.magicOnlyUntilBroken(points), new SelfTarget())).withCast(CastTime.walking(10)));
    }
}
