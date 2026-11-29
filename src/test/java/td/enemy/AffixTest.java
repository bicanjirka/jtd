package td.enemy;

import org.junit.jupiter.api.Test;
import td.damage.Damage;
import td.damage.DamageMix;
import td.effect.EffectKind;
import td.fixtures.EnemyFixtures;
import td.fixtures.WorldFixtures;
import td.stat.EnemyStat;
import td.util.TickRate;
import td.world.GameWorld;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.assertj.core.api.Assertions.within;

class AffixTest {

    private static final AffixContext WHOLE = new AffixContext(Rank.GRUNT, 1f);
    private static final Damage LETHAL = Damage.physical(1_000_000_000);
    private static final int SECONDS_3 = Math.round(3 * TickRate.TICKS_PER_SECOND);

    private final GameWorld world = WorldFixtures.newWorldOnStraightPath();
    private final EnemyDefinition grub = EnemyFixtures.simpleDefinition("grub").withDisplayName("Grub");

    @Test
    void anAffixsTraitStacksWithANamedTraitTheEnemyAlreadyHas() {
        EnemyDefinition named = this.grub
                .withIdentifiedTraits(List.of(IdentifiedTrait.named("armor", new RegenerationTrait(1f))));

        EnemyDefinition affixed = named.withAffixes(List.of(StatAffix.ARMORED.at(AffixTier.II)), WHOLE);

        assertThat(affixed.traitsFor(DamageMix.none())).hasSize(2);
    }

    @Test
    void aDefinitionRecordsItsAffixesAndItsTitleNamesThemBeforeTheNoun() {
        EnemyDefinition affixed = this.grub.withAffixes(List.of(StatAffix.ARMORED.at(AffixTier.II)), WHOLE);

        assertThat(affixed.affixes()).containsExactly(StatAffix.ARMORED.at(AffixTier.II));
        assertThat(affixed.title()).isEqualTo(StatAffix.ARMORED.title() + " Grub");
        assertThat(affixed.displayName()).isEqualTo("Grub");
        assertThat(this.grub.title()).isEqualTo("Grub");
    }

    @Test
    void aTraceNamesTheEnemyWithItsAffixes() {
        EnemyDefinition affixed = this.grub.withAffixes(List.of(StatAffix.ARMORED.at(AffixTier.II)), WHOLE);

        DefinedEnemyMob mob = EnemyFixtures.liveMob(this.world, affixed);

        assertThat(mob.label().name()).isEqualTo(affixed.title());
    }

    @Test
    void onlyATauntingAffixMakesAnEnemyTaunt() {
        EnemyDefinition taunting = this.grub.withAffixes(List.of(StatAffix.ARMORED.at(AffixTier.II), TrickAffix.TAUNTING.plain()), WHOLE);
        EnemyDefinition armored = this.grub.withAffixes(List.of(StatAffix.ARMORED.at(AffixTier.II)), WHOLE);

        assertThat(EnemyFixtures.liveMob(this.world, taunting).taunts()).isTrue();
        assertThat(EnemyFixtures.liveMob(this.world, armored).taunts()).isFalse();
    }

    @Test
    void hulkingRaisesHealthLowersSpeedAndGrowsTheBodyButNotTheBounty() {
        EnemyDefinition hulking = this.grub.withAffixes(List.of(TrickAffix.HULKING.plain()), WHOLE);

        assertThat(hulking.baseHealth()).isGreaterThan(this.grub.baseHealth());
        assertThat(hulking.baseSpeed()).isLessThan(this.grub.baseSpeed());
        assertThat(hulking.sizeMultiplier()).isGreaterThan(1f);
        assertThat(hulking.price()).isEqualTo(this.grub.price());
    }

    @Test
    void aShareOfHealthAffixMeasuresTheHealthOneMemberIsSentWith() {
        float whole = regeneration(this.grub.withAffixes(List.of(StatAffix.REGENERATING.at(AffixTier.II)), WHOLE));
        float quarter = regeneration(this.grub.withAffixes(List.of(StatAffix.REGENERATING.at(AffixTier.II)),
                new AffixContext(Rank.GRUNT, 0.25f)));

        assertThat(quarter).isCloseTo(whole / 4f, within(0.01f));
    }

    @Test
    void hulkingAppliesFirstSoAShareOfHealthMeasuresTheHulkingHealth() {
        EnemyDefinition hulking = this.grub.withAffixes(List.of(TrickAffix.HULKING.plain()), WHOLE);
        float plain = regeneration(this.grub.withAffixes(List.of(StatAffix.REGENERATING.at(AffixTier.II)), WHOLE));

        float both = regeneration(this.grub.withAffixes(List.of(StatAffix.REGENERATING.at(AffixTier.II), TrickAffix.HULKING.plain()), WHOLE));

        assertThat(both).isCloseTo(plain * hulking.baseHealth() / this.grub.baseHealth(), within(0.01f));
    }

    @Test
    void exaltedDoublesAStrengthHalvesAWeaknessAndLeavesSpeed() {
        EnemyDefinition sheet = this.grub.withArmor(10f).withAgility(-20f).withBase(EnemyStat.PHYSICAL_DAMAGE_TAKEN, 1.2f)
                .withBase(EnemyStat.MAGIC_DAMAGE_TAKEN, 0.8f);

        EnemyDefinition exalted = sheet.withAffixes(List.of(TrickAffix.EXALTED.plain()), WHOLE);

        assertThat(exalted.baseStats().value(EnemyStat.ARMOR)).isEqualTo(20f);
        assertThat(exalted.baseStats().value(EnemyStat.AGILITY)).isEqualTo(-10f);
        assertThat(exalted.baseStats().value(EnemyStat.PHYSICAL_DAMAGE_TAKEN)).isCloseTo(1.1f, within(1e-6f));
        assertThat(exalted.baseStats().value(EnemyStat.MAGIC_DAMAGE_TAKEN)).isCloseTo(0.6f, within(1e-6f));
        assertThat(exalted.baseStats().value(EnemyStat.MAGIC_RESIST)).isEqualTo(EnemyStat.MAGIC_RESIST.defaultBase());
        assertThat(exalted.baseSpeed()).isEqualTo(sheet.baseSpeed());
    }

    @Test
    void exaltedHasNothingToDoOnAnEnemyWithEveryStatAtItsDefault() {
        assertThat(TrickAffix.EXALTED.problemWith(this.grub)).isPresent();
        assertThat(TrickAffix.EXALTED.problemWith(this.grub.withArmor(10f))).isEmpty();
    }

    @Test
    void shieldedRaisesAShieldOnceBelowHalfItsHealth() {
        DefinedEnemyMob mob = EnemyFixtures.liveMob(this.world, this.grub.withAffixes(List.of(TrickAffix.SHIELDED.plain()), WHOLE));

        mob.doDamage(Damage.physical(mob.getHealth() * 6 / 10));
        mob.doTick(1);

        assertThat(mob.hasEffect(EffectKind.SHIELD)).isTrue();
    }

    @Test
    void witheredMovesFasterAndComesApartOnItsOwn() {
        EnemyDefinition withered = this.grub.withAffixes(List.of(TrickAffix.WITHERED.plain()), WHOLE);
        DefinedEnemyMob mob = EnemyFixtures.liveMob(this.world, withered);
        int before = mob.getHealth();

        EnemyFixtures.tickEnemies(this.world, 1, 100);

        assertThat(withered.baseSpeed()).isGreaterThan(this.grub.baseSpeed());
        assertThat(mob.getHealth()).isLessThan(before);
    }

    @Test
    void anAllyBesideACommanderIsGivenResolveAndLosesItAStackAtATimeAfterTheCommanderFalls() {
        DefinedEnemyMob commander = EnemyFixtures.liveMob(this.world, this.grub.withAffixes(List.of(AuraAffix.COMMANDING.plain()), WHOLE));
        DefinedEnemyMob ally = EnemyFixtures.liveMob(this.world, this.grub);

        EnemyFixtures.tickEnemies(this.world, 1, SECONDS_3);
        int heldWhileItLived = ally.effectStacks(EffectKind.RESOLVE);
        commander.doDamage(LETHAL);
        EnemyFixtures.tickEnemies(this.world, SECONDS_3 + 1, 3 * SECONDS_3);

        assertThat(heldWhileItLived).isPositive();
        assertThat(commander.hasEffect(EffectKind.RESOLVE)).isFalse();
        assertThat(ally.effectStacks(EffectKind.RESOLVE)).isLessThan(heldWhileItLived);
    }

    @Test
    void anAllyBesideAVengefulEnemySprintsAsItDiesAndOneOutOfReachDoesNot() {
        DefinedEnemyMob vengeful = EnemyFixtures.liveMob(this.world, this.grub.withAffixes(List.of(AuraAffix.VENGEFUL.plain()), WHOLE));
        DefinedEnemyMob near = EnemyFixtures.liveMob(this.world, this.grub);
        DefinedEnemyMob far = EnemyFixtures.liveMob(this.world, this.grub.withBaseSpeed(20f));
        EnemyFixtures.tickEnemies(this.world, 1, 20);

        vengeful.doDamage(LETHAL);
        EnemyFixtures.tickEnemies(this.world, 21, 21);

        assertThat(near.hasEffect(EffectKind.SPRINTING)).isTrue();
        assertThat(far.hasEffect(EffectKind.SPRINTING)).isFalse();
    }

    @Test
    void anAllyBesideAWardingEnemyIsShieldedAgainstPhysicalHitsOnly() {
        EnemyFixtures.liveMob(this.world, this.grub.withAffixes(List.of(AuraAffix.WARDING.plain()), WHOLE));
        DefinedEnemyMob ally = EnemyFixtures.liveMob(this.world, this.grub);
        EnemyFixtures.tickEnemies(this.world, 1, 2 * SECONDS_3);
        int before = ally.getHealth();

        ally.doDamage(Damage.magic(1));

        assertThat(ally.hasEffect(EffectKind.SHIELD)).isTrue();
        assertThat(ally.getHealth()).isLessThan(before);
    }

    @Test
    void anAllyBesideAMendingEnemyIsHealed() {
        EnemyFixtures.liveMob(this.world, this.grub.withAffixes(List.of(AuraAffix.MENDING.plain()), WHOLE));
        DefinedEnemyMob ally = EnemyFixtures.liveMob(this.world, this.grub);

        EnemyFixtures.tickEnemies(this.world, 1, SECONDS_3);

        assertThat(ally.hasEffect(EffectKind.HEAL)).isTrue();
    }

    @Test
    void jammingGivesTheEnemyAJamUnlessItJamsAlready() {
        EnemyDefinition jamming = this.grub.withAffixes(List.of(AuraAffix.JAMMING.plain()), WHOLE);

        assertThat(jamming.disruption()).isPresent();
        assertThat(AuraAffix.JAMMING.problemWith(this.grub)).isEmpty();
        assertThat(AuraAffix.JAMMING.problemWith(jamming)).isPresent();
    }

    @Test
    void aCommandersAndAVengefulEnemysReachIsTheRingTheBoardDraws() {
        assertThat(this.grub.withAffixes(List.of(AuraAffix.COMMANDING.plain()), WHOLE).supportAura())
                .hasValueSatisfying(aura -> assertThat(aura.kind()).isEqualTo(EffectKind.RESOLVE));
        assertThat(this.grub.withAffixes(List.of(AuraAffix.VENGEFUL.plain()), WHOLE).supportAura())
                .hasValueSatisfying(aura -> assertThat(aura.kind()).isEqualTo(EffectKind.SPRINTING));
    }

    private static float regeneration(EnemyDefinition definition) {
        return definition.traitsFor(DamageMix.none()).stream()
                .filter(RegenerationTrait.class::isInstance)
                .map(trait -> ((RegenerationTrait) trait).pointsPerSecond())
                .findFirst().orElseThrow();
    }

    @Test
    void aTierGivesItsShareOfAStrongValueAndAClimbingValueAlsoTheRanksShareOfItsBossValue() {
        AffixContext veteran = new AffixContext(Rank.VETERAN, 1f);

        AffixContext weakest = veteran.applying(StatAffix.ARMORED.at(AffixTier.I));
        AffixContext middle = veteran.applying(StatAffix.ARMORED.at(AffixTier.II));
        AffixContext untiered = veteran.applying(TrickAffix.TAUNTING.plain());

        assertThat(weakest.tiered(200f)).isEqualTo(50f);
        assertThat(middle.tiered(200f)).isEqualTo(100f);
        assertThat(untiered.tiered(200f)).isEqualTo(200f);
        assertThat(middle.climbing(200f)).isCloseTo(60f, within(1e-4f));
        assertThat(new AffixContext(Rank.BOSS, 1f).applying(StatAffix.ARMORED.at(AffixTier.III)).climbing(200f))
                .isEqualTo(200f);
    }

    @Test
    void aTieredAffixCannotBeCarriedWithoutATierNorAnUntieredOneWithOne() {
        assertThatThrownBy(StatAffix.ARMORED::plain).isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> new CarriedAffix(TrickAffix.TAUNTING, Optional.of(AffixTier.I)))
                .isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    void aStatAffixRaisesItsStatOnTheMobButLeavesTheEnemysOwnBase() {
        EnemyDefinition agile = this.grub.withAffixes(List.of(StatAffix.AGILE.at(AffixTier.I)), WHOLE);

        DefinedEnemyMob mob = EnemyFixtures.liveMob(this.world, agile);

        assertThat(agile.baseStats().value(EnemyStat.AGILITY)).isEqualTo(this.grub.baseStats().value(EnemyStat.AGILITY));
        assertThat(mob.stats().value(EnemyStat.AGILITY)).isGreaterThan(this.grub.baseStats().value(EnemyStat.AGILITY));
    }

    @Test
    void everyStatAnAffixDeclaresChangesOnTheEnemyItGoesOn() {
        AffixContext boss = new AffixContext(Rank.BOSS, 1f);
        DefinedEnemyMob plain = EnemyFixtures.liveMob(this.world, this.grub);
        List<String> unchanged = new ArrayList<>();

        for (Affix affix : Affix.all()) {
            EnemyDefinition affixed = this.grub.withAffixes(List.of(strongest(affix)), boss);
            DefinedEnemyMob mob = EnemyFixtures.liveMob(this.world, affixed);
            for (EnemyStat stat : affix.changedStats()) {
                boolean changed = switch (stat) {
                    case MOVE_SPEED -> affixed.baseSpeed() != this.grub.baseSpeed();
                    // Stealth comes and goes with an ability, so the moment of spawn need not show it.
                    case STEALTH -> true;
                    case ARMOR, MAGIC_RESIST, PLATING, INSULATION, PHYSICAL_DAMAGE_TAKEN, MAGIC_DAMAGE_TAKEN, RESILIENCE,
                         AGILITY, PERIODIC_DAMAGE_TAKEN, SPIRIT, REGENERATION, TENACITY ->
                            mob.stats().value(stat) != plain.stats().value(stat);
                };
                if (!changed) {
                    unchanged.add(affix.word() + " " + stat);
                }
            }
        }

        assertThat(unchanged).isEmpty();
    }

    private static CarriedAffix strongest(Affix affix) {
        return switch (affix) {
            case StatAffix tiered -> tiered.at(AffixTier.III);
            case AuraAffix aura -> aura.plain();
            case TrickAffix trick -> trick.plain();
            case ProofAffix proof -> proof.plain();
            case KindAffix kind -> kind.plain();
        };
    }
}
