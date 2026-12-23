package td.ui.sheet;

import org.junit.jupiter.api.Test;
import td.damage.AttackOrigin;
import td.damage.AttackProfile;
import td.damage.Damage;
import td.damage.DamageUnits;
import td.effect.DamageSink;
import td.effect.Effect;
import td.effect.EffectKind;
import td.effect.ShieldTemplate;
import td.enemy.Ability;
import td.enemy.AbilityTerm;
import td.enemy.ApplyEffectAction;
import td.enemy.CastTime;
import td.enemy.DefinedEnemyMob;
import td.enemy.EnemyDefinition;
import td.enemy.EnemyInspection;
import td.enemy.HurtAgilityTrait;
import td.enemy.LeakCost;
import td.enemy.OnceTrigger;
import td.enemy.PeriodicTrigger;
import td.enemy.Rank;
import td.enemy.SelfTarget;
import td.fixtures.EnemyFixtures;
import td.fixtures.WorldFixtures;
import td.stat.StatWording;
import td.ui.hud.PanelEnemy;
import td.ui.render.GaugeReadout;
import td.ui.render.InfoSheet;
import td.ui.render.SheetIcon;
import td.ui.render.SheetLine;
import td.ui.render.SheetLine.Glyph;
import td.ui.render.SheetLine.Row;
import td.ui.render.SheetLine.Trend;
import td.ui.render.TitledIcon;
import td.world.GameWorld;

import java.util.List;
import java.util.Optional;
import java.util.stream.Stream;

import static org.assertj.core.api.Assertions.assertThat;

class EnemyStatTextTest {

    private static final int CELL = 40;
    private static final StatWording WORDING = new StatWording(CELL);
    private static final float ARMOR = 25f;

    private final GameWorld world = WorldFixtures.newWorld();

    private InfoSheet hoverSheet(EnemyDefinition definition, Rank rank) {
        return PanelEnemy.previewMob(definition, rank, this.world).accept(new EnemyInfoText(WORDING));
    }

    private InfoSheet hoverSheet(EnemyDefinition definition) {
        return this.hoverSheet(definition, Rank.GRUNT);
    }

    private DefinedEnemyMob anEnemy() {
        return EnemyFixtures.plainMob(this.world, 100, 5);
    }

    private DefinedEnemyMob armored() {
        return EnemyFixtures.liveMob(this.world, EnemyFixtures.simpleDefinition("armored").withArmor(ARMOR));
    }

    private static Optional<Row> row(InfoSheet sheet, String label) {
        return sheet.lines().stream().filter(Row.class::isInstance).map(Row.class::cast)
                .filter(row -> row.label().equals(label)).findFirst();
    }

    private static List<SheetIcon> icons(InfoSheet sheet, String label) {
        return sheet.lines().stream().filter(SheetLine.TermBand.class::isInstance).map(SheetLine.TermBand.class::cast)
                .flatMap(band -> band.groups().stream()).filter(group -> group.caption().equals(label))
                .flatMap(group -> group.terms().stream()).map(TitledIcon::icon).toList();
    }

    private static SheetIcon iconOf(InfoSheet sheet, String label, String pictogram) {
        return icons(sheet, label).stream().filter(icon -> icon.face().pictogram().equals(pictogram)).findFirst()
                .orElseThrow();
    }

    private static int healthOn(InfoSheet sheet) {
        return healthBar(sheet).health();
    }

    @Test
    void theSheetFollowsTheEnemyItIsAskedFor() {
        DefinedEnemyMob mob = this.anEnemy();
        EnemyInspection whole = mob.inspect();
        mob.doDamage(Damage.physical(DamageUnits.ofPoints(30)));
        EnemyInspection hurt = mob.inspect();
        EnemyStatText.LiveCache cache = new EnemyStatText.LiveCache();

        InfoSheet first = cache.live(whole, WORDING);
        InfoSheet second = cache.live(hurt, WORDING);
        InfoSheet again = cache.live(whole, WORDING);

        assertThat(healthOn(first)).isEqualTo(100);
        assertThat(healthOn(second)).isEqualTo(70);
        assertThat(healthOn(again)).isEqualTo(100);
    }

    @Test
    void aStatBetterForThePlayerThanItsBaseIsBetter() {
        DefinedEnemyMob mob = this.armored();
        mob.applyEffect(Effect.sundered(2));

        InfoSheet sheet = EnemyStatText.live(mob.inspect(), WORDING);

        assertThat(row(sheet, "Armor").orElseThrow().trend()).isEqualTo(Trend.BETTER);
    }

    @Test
    void aChilledEnemysSpeedIsBetterForThePlayer() {
        DefinedEnemyMob mob = this.anEnemy();
        mob.applyEffect(Effect.chill(0.4f, 100, DamageSink.none()));

        InfoSheet sheet = EnemyStatText.live(mob.inspect(), WORDING);

        assertThat(row(sheet, "Move speed").orElseThrow().trend()).isEqualTo(Trend.BETTER);
    }

    @Test
    void aStackingDebuffShowsItsStacks() {
        DefinedEnemyMob mob = this.anEnemy();
        mob.applyEffect(Effect.sundered(3));

        InfoSheet sheet = EnemyStatText.live(mob.inspect(), WORDING);

        assertThat(iconOf(sheet, "Debuffs", "effect.sundered").face().corner()).isEqualTo("3");
    }

    private static Optional<Row> effectRow(InfoSheet sheet, String pictogram, String label) {
        return iconOf(sheet, "Debuffs", pictogram).tooltip().lines().stream()
                .filter(Row.class::isInstance).map(Row.class::cast)
                .filter(row -> row.label().equals(label)).findFirst();
    }

    @Test
    void aCountShowsHowLongItsHoldRunsAndOnceFadingWhenItNextLosesAStack() {
        DefinedEnemyMob mob = this.anEnemy();
        mob.applyEffect(Effect.sundered(2));
        InfoSheet holding = EnemyStatText.live(mob.inspect(), WORDING);
        for (int tick = 1; tick <= Effect.HOLD_TICKS + 1; tick++) {
            mob.doTick(tick);
        }

        InfoSheet fading = EnemyStatText.live(mob.inspect(), WORDING);

        assertThat(effectRow(holding, "effect.sundered", "Held for")).isPresent();
        assertThat(effectRow(fading, "effect.sundered", "Next stack lost in")).isPresent();
        assertThat(effectRow(fading, "effect.sundered", "Held for")).isEmpty();
    }

    @Test
    void aCountASourceHoldsShowsItIsHeldWithNoTime() {
        DefinedEnemyMob mob = this.anEnemy();
        mob.holdStacks(EffectKind.TOLL, 1, 3, Effect.FADE_STEP_TICKS);
        mob.doTick(1);

        InfoSheet sheet = EnemyStatText.live(mob.inspect(), WORDING);

        assertThat(effectRow(sheet, "effect.toll", "Held")).hasValueSatisfying(
                row -> assertThat(row.value()).isEqualTo("while its source lasts"));
    }

    @Test
    void aDebuffInSharesShowsHowManyTowersKeepItAndWhenTheNextShareEnds() {
        DefinedEnemyMob mob = this.anEnemy();
        mob.applyEffect(Effect.cracked(1, 100, DamageSink.none()), AttackOrigin.fresh());
        mob.applyEffect(Effect.cracked(1, 40, DamageSink.none()), AttackOrigin.fresh());

        InfoSheet sheet = EnemyStatText.live(mob.inspect(), WORDING);

        assertThat(effectRow(sheet, "effect.cracked", "From")).hasValueSatisfying(
                row -> assertThat(row.value()).isEqualTo("2 towers"));
        assertThat(effectRow(sheet, "effect.cracked", "Next share ends in")).hasValueSatisfying(
                row -> assertThat(row.value()).isEqualTo("2"));
    }

    @Test
    void abilitiesOfOneNameShareAnIconThatSaysWhatEachDoes() {
        EnemyDefinition definition = EnemyFixtures.simpleDefinition("twice").withAbilities(List.of(guardAfter(10), guardAfter(50)));

        List<SheetIcon> icons = icons(EnemyStatText.live(EnemyFixtures.liveMob(this.world, definition).inspect(), WORDING), "Abilities");

        assertThat(icons).hasSize(1);
        assertThat(icons.getFirst().tooltip().lines()).filteredOn(SheetLine.Sentence.class::isInstance).hasSize(2);
    }

    private static Ability guardAfter(int ticks) {
        return new Ability(AbilityTerm.GUARD, new OnceTrigger(ticks), new ApplyEffectAction(ShieldTemplate.untilBroken(1f), new SelfTarget()));
    }

    @Test
    void aFreezeWhoseMeterRunsStaysFadedAndSaysWhatTheNextLasts() {
        DefinedEnemyMob mob = this.anEnemy();
        mob.applyEffect(Effect.freeze(20, DamageSink.none()));
        for (int tick = 1; tick <= 21; tick++) {
            mob.doTick(tick);
        }

        InfoSheet sheet = EnemyStatText.live(mob.inspect(), WORDING);

        SheetIcon freeze = iconOf(sheet, "Debuffs", "effect.freeze");
        assertThat(freeze.face().faded()).isTrue();
        assertThat(freeze.tooltip().lines()).anySatisfy(line -> assertThat(line).isInstanceOfSatisfying(
                SheetLine.Sentence.class, sentence -> assertThat(sentence.text().plain())
                        .startsWith("The next one lasts ")));
    }

    @Test
    void theLiveViewShowsCurrentHealthAndFate() {
        DefinedEnemyMob mob = this.anEnemy();
        mob.doDamage(Damage.physical(4000));

        InfoSheet alive = EnemyStatText.live(mob.inspect(), WORDING);
        mob.doDamage(Damage.physical(1_000_000));
        InfoSheet killed = EnemyStatText.live(mob.inspect(), WORDING);

        assertThat(healthBar(alive).health()).isEqualTo(60);
        assertThat(healthBar(alive).fate()).isEmpty();
        assertThat(row(alive, "Bounty").orElseThrow().value()).isEqualTo("$5");
        assertThat(row(alive, "Leak costs").orElseThrow().value()).isEqualTo("1");
        assertThat(healthBar(killed).health()).isZero();
        assertThat(healthBar(killed).fate()).contains("Killed");
    }

    @Test
    void theHealthBarCarriesWhatItsShieldsHoldByTheDamageTheyTake() {
        DefinedEnemyMob mob = this.anEnemy();
        mob.applyEffect(Effect.shield(500f, 100, DamageSink.none()).from(AttackOrigin.fresh()));
        mob.applyEffect(ShieldTemplate.physicalOnly(3f, 100).toEffect(DamageSink.none()).from(AttackOrigin.fresh()));

        InfoSheet sheet = EnemyStatText.live(mob.inspect(), WORDING);

        assertThat(healthBar(sheet).shields()).isEqualTo(new GaugeReadout.Shields(5f, 3f, 0f));
    }

    @Test
    void aShieldsHoverListsEachSourcesShieldWithWhatItTakesAndHowLongItHas() {
        DefinedEnemyMob mob = this.anEnemy();
        mob.applyEffect(ShieldTemplate.physicalOnly(3f, 40).toEffect(DamageSink.none()).from(AttackOrigin.fresh()));
        mob.applyEffect(ShieldTemplate.untilBroken(2f).toEffect(DamageSink.none()).from(AttackOrigin.fresh()));

        InfoSheet hover = icons(EnemyStatText.live(mob.inspect(), WORDING), "Buffs").getFirst().tooltip();

        assertThat(hover.lines()).contains(
                Row.plain(Glyph.DOT, "Holds physical", "3 / 3").withGloss("hp", "2 s"),
                Row.plain(Glyph.DOT, "Holds", "2 / 2").withGloss("hp", "until broken"));
    }

    @Test
    void agilityReadsAsPointsWithItsDodgeChance() {
        InfoSheet sheet = this.hoverSheet(EnemyFixtures.simpleDefinition("nimble").withAgility(25f));

        assertThat(row(sheet, "Agility").orElseThrow().value()).isEqualTo("25");
        assertThat(row(sheet, "Agility").orElseThrow().meaning()).isEqualTo("dodges 20%");
    }

    @Test
    void negativeAgilityReadsAsWhatItMultipliesCritChanceBy() {
        InfoSheet sheet = this.hoverSheet(EnemyFixtures.simpleDefinition("clumsy").withAgility(-50f));

        assertThat(row(sheet, "Agility").orElseThrow().meaning()).isEqualTo("x1.5 crit chance");
    }

    @Test
    void theLiveViewCountsTheHitsAnEnemyDodged() {
        GameWorld lucky = WorldFixtures.newWorld(() -> 0.0);
        DefinedEnemyMob nimble = EnemyFixtures.liveMob(lucky, EnemyFixtures.simpleDefinition("nimble").withAgility(25f));
        InfoSheet before = EnemyStatText.live(nimble.inspect(), WORDING);

        nimble.takeHit(Damage.physical(10), AttackProfile.none().asAimed());
        nimble.takeHit(Damage.physical(10), AttackProfile.none().asAimed());
        InfoSheet after = EnemyStatText.live(nimble.inspect(), WORDING);

        assertThat(row(before, "Dodged").orElseThrow().value()).isEqualTo("0");
        assertThat(after.lines()).contains(Row.plain(Glyph.CROSSHAIR, "Dodged", "2").withGloss("hits", ""));
    }

    @Test
    void theLivePaneKeepsTheSameLinesWhateverActsOnTheEnemy() {
        DefinedEnemyMob mob = EnemyFixtures.liveMob(this.world,
                EnemyFixtures.simpleDefinition("skittish").withTraits(List.of(new HurtAgilityTrait(50f))));
        mob.doDamage(Damage.physical(mob.getHealth() / 2));
        InfoSheet hurt = EnemyStatText.live(mob.inspect(), WORDING);

        mob.applyEffect(Effect.dazed(100, DamageSink.none()));
        mob.applyEffect(Effect.sundered(2));
        mob.applyEffect(Effect.shield(500f, 100, DamageSink.none()).from(AttackOrigin.fresh()));
        InfoSheet dazed = EnemyStatText.live(mob.inspect(), WORDING);

        assertThat(row(hurt, "Agility").orElseThrow().value()).isNotEqualTo(row(dazed, "Agility").orElseThrow().value());
        assertThat(shape(dazed)).isEqualTo(shape(hurt));
    }

    @Test
    void aCastThatStartsFillsItsBarAndMovesNoLine() {
        Ability guard = new Ability(AbilityTerm.GUARD, new PeriodicTrigger(5),
                new ApplyEffectAction(ShieldTemplate.untilBroken(1f), new SelfTarget())).withCast(CastTime.walking(10));
        DefinedEnemyMob mob = EnemyFixtures.liveMob(this.world,
                EnemyFixtures.simpleDefinition("caster").withAbilities(List.of(guard)));
        InfoSheet idle = EnemyStatText.live(mob.inspect(), WORDING);
        for (int tick = 1; tick <= 9; tick++) {
            mob.doTick(tick);
        }

        InfoSheet casting = EnemyStatText.live(mob.inspect(), WORDING);

        assertThat(castMeter(idle).fill()).isZero();
        assertThat(castMeter(casting).fill()).isEqualTo(0.5f);
        assertThat(shape(casting)).isEqualTo(shape(idle));
    }

    private static GaugeReadout.Meter castMeter(InfoSheet sheet) {
        return gauges(sheet).map(SheetLine.Gauge::readout).filter(GaugeReadout.Meter.class::isInstance)
                .map(GaugeReadout.Meter.class::cast).findFirst().orElseThrow();
    }

    @Test
    void aLiveStatSaysWhatItsValueMeansInItsHover() {
        DefinedEnemyMob nimble = EnemyFixtures.liveMob(this.world,
                EnemyFixtures.simpleDefinition("nimble").withAgility(25f));

        Row agility = row(EnemyStatText.live(nimble.inspect(), WORDING), "Agility").orElseThrow();

        assertThat(agility.tooltip().orElseThrow().sheet().lines()).contains(
                Row.plain(Glyph.DOT, "Now", "25").withGloss("", "dodges 20%"));
    }

    @Test
    void aLevelEndingEnemyCostsAllLives() {
        InfoSheet sheet = this.hoverSheet(EnemyFixtures.simpleDefinition("final").withLeakCost(LeakCost.LEVEL));

        assertThat(sheet.lines()).filteredOn(SheetLine.KeyFigures.class::isInstance).singleElement()
                .satisfies(line -> assertThat(((SheetLine.KeyFigures) line).figures()).extracting(SheetLine.KeyFigure::value)
                        .last().isEqualTo("all"));
    }

    /** Each line's kind, and a row's label: what the player finds where. */
    private static List<String> shape(InfoSheet sheet) {
        return sheet.lines().stream().map(line -> line instanceof Row row ? "row " + row.label()
                : line instanceof SheetLine.TermBand band ? "band " + band.groups().stream().map(SheetLine.BandGroup::caption).toList()
                : line.getClass().getSimpleName()).toList();
    }

    private static GaugeReadout.Health healthBar(InfoSheet sheet) {
        return gauges(sheet).map(SheetLine.Gauge::readout).filter(GaugeReadout.Health.class::isInstance)
                .map(GaugeReadout.Health.class::cast).findFirst().orElseThrow();
    }

    private static Stream<SheetLine.Gauge> gauges(InfoSheet sheet) {
        return sheet.lines().stream().filter(SheetLine.Gauge.class::isInstance).map(SheetLine.Gauge.class::cast);
    }
}
