package td.enemy;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;
import td.board.BoardMood;
import td.damage.Damage;
import td.effect.DamageSink;
import td.effect.Effect;
import td.effect.EffectKind;
import td.effect.HealTemplate;
import td.effect.ShieldTemplate;
import td.fixtures.EnemyFixtures;
import td.fixtures.WorldFixtures;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

/** The candles a boss keeps, which what weakens it lights. */
class CandlesTest {

    private static final int REST = 10;
    private static final int OUT = 30;
    private static final int LONG = 1000;
    private static final CandleRule TWO = new CandleRule(2, REST, OUT, 1);

    /** The last candle heals it for a long while; they are over once half its health is gone. */
    private final DefinedEnemyMob boss = EnemyFixtures.liveMob(WorldFixtures.newWorldOnStraightPath(),
            EnemyFixtures.simpleDefinition("boss").withHealthAndPrice(1000, 1).withBaseSpeed(0f)
                    .withPhases(Phases.startingIn(BoardMood.calm()).thenAtHealth(0.5f, BoardMood.calm()))
                    .withMechanics(List.of(TWO))
                    .withAbilities(List.of(new Ability(AbilityTerm.GUARD, TWO.lit(),
                            new ApplyEffectAction(HealTemplate.ofHealth(0.1f, LONG), new SelfTarget())))));
    private int tick;

    private void tick(int ticks) {
        for (int i = 0; i < ticks; i++) {
            this.boss.doTick(++this.tick);
        }
    }

    private int lit() {
        return this.boss.mechanics().find(MobCandles.class).orElseThrow().lit();
    }

    private void wither(int ticks) {
        this.boss.applyEffect(Effect.withered(ticks, DamageSink.none()));
    }

    private void mark(int ticks) {
        this.boss.applyEffect(Effect.priority(ticks, DamageSink.none()));
    }

    @Test
    void manyStacksOfOneDebuffLightOneCandle() {
        this.boss.applyEffect(Effect.sundered(5));
        this.boss.applyEffect(Effect.sundered(5));
        this.tick(3 * REST);

        assertThat(this.lit()).isEqualTo(1);
    }

    @Test
    void onlyOneCandleLightsWithinItsRest() {
        this.wither(LONG);
        this.mark(LONG);

        this.tick(REST);
        int beforeItsRest = this.lit();
        this.tick(1);

        assertThat(beforeItsRest).isEqualTo(1);
        assertThat(this.boss.hasEffect(EffectKind.HEAL)).isTrue();
    }

    @Test
    void aCandleGoesOutWhenItsDebuffEnds() {
        this.wither(5);

        this.tick(4);
        int meanwhile = this.lit();
        this.tick(2);

        assertThat(meanwhile).isEqualTo(1);
        assertThat(this.lit()).isZero();
    }

    @ParameterizedTest
    @EnumSource(EffectKind.class)
    void whatDoesNotWeakenItLightsNone(EffectKind kind) {
        boolean weakens = switch (kind) {
            case SUNDERED, UNRAVELED, CRACKED, SINGED, SCORCHED, SICKENED, TOLL, VULNERABLE, EXPOSED, PRIORITY, WITHERED,
                 DEAD_ZONE, DOOM, BLIGHT, BACKLASH -> true;
            case CHILL, BURN, FREEZE, SHIELD, INVISIBLE, HEAL, REVEALED, POISON, DAZED, SILENCED, ANCHORED, DRAGGED, TARRED,
                 BLEEDING, SOULFIRE, SPRINTING, HASTENED, SPELLPROOF, UNYIELDING, IRRADIATED, RESOLVE, EN_GARDE,
                 KNEELING -> false;
        };

        assertThat(kind.weakens()).isEqualTo(weakens);
    }

    @Test
    void theLastCandleFiresOnceAndKeepsThemOutForTheirTime() {
        this.wither(LONG);
        this.mark(LONG);
        this.tick(1 + REST);
        boolean fired = this.boss.hasEffect(EffectKind.HEAL);
        this.boss.clearEffects();
        this.wither(LONG);

        this.tick(OUT - 1);
        int whileOut = this.lit();
        boolean firedAgain = this.boss.hasEffect(EffectKind.HEAL);
        this.tick(1);

        assertThat(fired).isTrue();
        assertThat(whileOut).isZero();
        assertThat(firedAgain).isFalse();
        assertThat(this.lit()).isEqualTo(1);
    }

    @Test
    void theLastCandleIsAnsweredThoughItIsStopped() {
        this.wither(LONG);
        this.mark(LONG);
        this.boss.applyEffect(Effect.freeze(LONG, DamageSink.none()));

        this.tick(1 + REST);

        assertThat(this.boss.hasEffect(EffectKind.HEAL)).isTrue();
    }

    @Test
    void noCandleLightsWhileAShieldIsOnIt() {
        this.boss.applyEffect(new ShieldTemplate(10f, LONG).toEffect(DamageSink.none()));
        this.wither(LONG);

        this.tick(3 * REST);

        assertThat(this.lit()).isZero();
    }

    @Test
    void theyAreOverInTheirLastPhase() {
        this.wither(LONG);
        this.mark(LONG);
        this.tick(1);
        this.boss.doDamage(Damage.physical(this.boss.getHealth() / 2 + 1));

        this.tick(3 * REST);

        assertThat(this.boss.hasEffect(EffectKind.HEAL)).isFalse();
    }

    @Test
    void itsSheetTellsHowManyAreLit() {
        this.wither(LONG);
        this.tick(1);

        assertThat(this.boss.inspect().traitEntries()).singleElement()
                .satisfies(entry -> assertThat(entry.text().toString()).contains("1 of " + TWO.count()));
    }
}
