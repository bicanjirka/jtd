package td;

import ch.qos.logback.classic.Level;
import org.junit.jupiter.api.Test;
import td.board.BoardGround;
import td.board.BoardMood;
import td.board.GroundMotif;
import td.damage.Damage;
import td.economy.EconomyDelta;
import td.economy.EconomyState;
import td.enemy.Ability;
import td.enemy.AbilitySpawnShape;
import td.enemy.AbilityTerm;
import td.enemy.BodyArchetype;
import td.enemy.EnemyDefinition;
import td.enemy.EnemyMob;
import td.enemy.EnemyMobVisitor;
import td.enemy.FellCalledAction;
import td.enemy.OnDeathTrigger;
import td.enemy.OnceTrigger;
import td.enemy.PeriodicTrigger;
import td.enemy.ShoveAlliesAction;
import td.enemy.SpawnEnemiesAction;
import td.fixtures.CapturedLog;
import td.fixtures.EnemyFixtures;
import td.fixtures.FakeGameHost;
import td.fixtures.LevelFixtures;
import td.fixtures.TowerFixtures;
import td.level.LevelOutcome;
import td.path.Vec2;
import td.sound.scene.Cue;
import td.sound.scene.Ending;
import td.sound.scene.SoundScene;
import td.sound.scene.SoundSource;
import td.sound.scene.Sounding;
import td.tower.TowerFactory;
import td.tower.TowerTally;
import td.ui.board.BoardRenderer;
import td.ui.render.RenderFrame;
import td.util.RandomSource;
import td.wave.RoundDefinition;
import td.world.GameWorld;

import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import java.util.Optional;
import java.util.function.IntConsumer;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.tuple;

class RenderPulseTest {

    private static final int GAME = 1;
    private static final int LAST_TICK = 3_000;
    private static final EnemyDefinition PLAIN = EnemyFixtures.simpleDefinition("plain");
    /** Heard on every tick it is on the board. */
    private static final EnemyDefinition LOUD = EnemyFixtures.simpleDefinition("loud").withArchetype(BodyArchetype.GALE)
            .withAbilities(List.of(new Ability(AbilityTerm.GUST, new PeriodicTrigger(1), new ShoveAlliesAction(1f, 0.1f))));

    /** What a play came to: whatever its luck and its orders decide. */
    private record Played(EconomyState economy, List<Integer> enemyHealth, List<Vec2> enemiesAt, List<TowerTally> towers,
                          LevelOutcome outcome, double nextLuck) {

        static Played of(GameEngine engine) {
            GameWorld world = engine.getGameWorld();
            return new Played(world.economy().state(),
                    Arrays.stream(world.enemies().getEnemies()).map(EnemyMob::getHealth).toList(),
                    Arrays.stream(world.enemies().getEnemies()).map(enemy -> new Vec2(enemy.getX(), enemy.getY())).toList(),
                    engine.getTowers().stream().map(tower -> tower.record().tally()).toList(), engine.outcome(),
                    world.random().nextDouble());
        }
    }

    @Test
    void aSeededPlayWithAWholePulseAfterEveryTickEndsAsOneWithout() {
        GameEngine alone = defended();
        GameEngine shown = defended();
        BoardRenderer renderer = new BoardRenderer(shown.getGameWorld(), shown::cellHighlight, Optional::empty, List::of,
                shown::getCurrentWaveIndex);
        RenderPulse<RenderFrame> pulse = new RenderPulse<>(shown, renderer::buildFrame, RenderFrame::askedMood);

        Played unseen = playedOut(alone, _ -> {
        });
        Played seen = playedOut(shown, tick -> pulse.run(GAME, tick, 0.5, tick, 1));
        SoundScene atTheEnd = pulse.run(GAME, LAST_TICK, 0.5, LAST_TICK, 1).scene();

        assertThat(unseen.outcome()).isNotEqualTo(LevelOutcome.PLAYING);
        assertThat(seen).isEqualTo(unseen);
        assertThat(atTheEnd.situation().ending()).as("no pulse failed: a scene is silent for the rest of a game it failed in")
                .isNotEqualTo(Ending.NONE);
    }

    @Test
    void aSceneThatCannotBeBuiltCostsNoFrameAndIsSilentForTheRestOfThatGameOnly() {
        GameEngine engine = loaded(1);
        engine.nextWave();
        engine.doTick(1);
        RenderPulse<Integer> pulse = new RenderPulse<>(engine, (time, _, _, _) -> time, RenderPulseTest::moodFailingAtTwo);

        try (CapturedLog log = new CapturedLog(RenderPulse.class)) {
            RenderPulse.Described<Integer> before = pulse.run(GAME, 1, 0, 0, 1);
            RenderPulse.Described<Integer> failing = pulse.run(GAME, 2, 0, 0, 1);
            RenderPulse.Described<Integer> after = pulse.run(GAME, 3, 0, 0, 1);
            RenderPulse.Described<Integer> longAfter = pulse.run(GAME, 4, 0, 0, 1);
            RenderPulse.Described<Integer> nextGame = pulse.run(GAME + 1, 5, 0, 0, 1);

            assertThat(before.scene().soundings()).isNotEmpty();
            assertThat(failing).isEqualTo(new RenderPulse.Described<>(2, SoundScene.silent(GAME)));
            assertThat(after).isEqualTo(new RenderPulse.Described<>(3, SoundScene.silent(GAME)));
            assertThat(longAfter).isEqualTo(new RenderPulse.Described<>(4, SoundScene.silent(GAME)));
            assertThat(nextGame.scene().game()).isEqualTo(GAME + 1);
            assertThat(nextGame.scene().soundings()).isEqualTo(before.scene().soundings());
            assertThat(log.atLevel(Level.ERROR)).hasSize(1);
        }
    }

    @Test
    void aWaveIsListedAsStartedWhileItIsOutAndAsClearedUntilTheNextStarts() {
        GameEngine engine = loaded(3);
        List<Sounding> beforeAny = heard(engine, 0);
        engine.nextWave();
        engine.doTick(1);
        List<Sounding> whileOut = heard(engine, 1);
        engine.getGameWorld().enemies().clear();
        engine.doTick(2);
        List<Sounding> cleared = heard(engine, 2);

        engine.nextWave();
        List<Sounding> theNext = heard(engine, 2);

        assertThat(beforeAny).isEmpty();
        assertThat(whileOut).containsExactly(happened(Cue.SIG_WAVE_START, 1));
        assertThat(cleared).containsExactly(happened(Cue.SIG_WAVE_CLEAR, 1));
        assertThat(theNext).containsExactly(happened(Cue.SIG_WAVE_START, 2));
    }

    @Test
    void aClearBonusIsListedOnceItIsPaidWithHowManyWere() {
        GameEngine engine = FakeGameHost.newBoundEngine();
        RoundDefinition paying = RoundDefinition.of("plain").withClearBonus(5);
        engine.loadLevel(LevelFixtures.levelWith(List.of(paying, paying, paying), 100).withCustomEnemies(List.of(PLAIN)));

        clearAWave(engine, 1);
        List<Sounding> afterOne = heard(engine, 1);
        clearAWave(engine, 2);
        List<Sounding> afterTwo = heard(engine, 2);

        assertThat(afterOne).contains(happened(Cue.SIG_BONUS, 1));
        assertThat(afterTwo).contains(happened(Cue.SIG_BONUS, 2));
    }

    @Test
    void theLastLifeIsListedOnceNoOtherIsLeft() {
        GameEngine engine = loaded(1);
        leaveLives(engine, 2);
        List<Sounding> withTwo = heard(engine, 0);

        leaveLives(engine, 1);

        assertThat(withTwo).isEmpty();
        assertThat(heard(engine, 0)).containsExactly(Sounding.stands(Cue.SIG_LIFE_LAST, SoundSource.game()));
    }

    @Test
    void aVictoryIsListedInPlaceOfItsLastWavesClearHoweverManyTicksPassBeforeThePulse() {
        GameEngine engine = loaded(1);

        clearAWave(engine, 1);
        passTicks(engine, 2, 500);

        assertThat(heard(engine, 500)).containsExactly(Sounding.stands(Cue.SIG_VICTORY, SoundSource.game()));
    }

    @Test
    void aDefeatIsListedAndNoMoreOfTheWaveStillOutHoweverManyTicksPassBeforeThePulse() {
        GameEngine engine = loaded(1);
        engine.nextWave();
        leaveLives(engine, 0);

        passTicks(engine, 1, 500);

        assertThat(heard(engine, 500)).containsExactly(Sounding.stands(Cue.SIG_DEFEAT, SoundSource.game()));
    }

    @Test
    void nothingIsHeardOfAnEnemyThatHasNotEntered() {
        GameEngine engine = FakeGameHost.newBoundEngine();
        EnemyDefinition caller = EnemyFixtures.simpleDefinition("caller").withAbilities(List.of(
                new Ability(AbilityTerm.GUARD, new OnceTrigger(1),
                        new SpawnEnemiesAction(PLAIN.id(), new AbilitySpawnShape(2, 2.0), false)),
                new Ability(AbilityTerm.GUARD, new OnDeathTrigger(), new FellCalledAction())));
        engine.loadLevel(LevelFixtures.levelWith(List.of(RoundDefinition.of("caller")), 100)
                .withCustomEnemies(List.of(caller, PLAIN)));
        engine.nextWave();
        int tick = 0;
        while (engine.getGameWorld().enemies().getEnemies().length < 3 && tick < LAST_TICK) {
            engine.doTick(++tick);
        }
        EnemyMob[] sent = engine.getGameWorld().enemies().getEnemies();
        List<Boolean> waiting = Arrays.stream(sent).map(EnemyMob::isInactive).toList();

        sent[0].doDamage(Damage.physical(Integer.MAX_VALUE / 2));
        engine.doTick(++tick);

        assertThat(waiting).containsExactly(false, false, true);
        assertThat(sent).allMatch(EnemyMob::isDead);
        assertThat(enemiesHeard(engine, tick)).containsExactly(idOf(sent[0]), idOf(sent[1]));
    }

    @Test
    void aLeakIsListedUntilTheNextWaveHoweverManyTicksPassBeforeThePulse() {
        GameEngine engine = loaded(2);
        engine.nextWave();
        long leaker = idOf(engine.getGameWorld().enemies().getEnemies()[0]);
        int leakedAt = tickUntilLeaks(engine, 0, 1);

        passTicks(engine, leakedAt + 1, leakedAt + 500);
        List<Sounding> longAfter = leaksHeard(engine, leakedAt + 500);
        engine.nextWave();

        assertThat(longAfter).extracting(Sounding::source, sounding -> sounding.number().orElseThrow())
                .containsExactly(tuple(new SoundSource.Enemy(leaker), (long) leakedAt));
        assertThat(leaksHeard(engine, leakedAt + 500)).isEmpty();
    }

    @Test
    void ofTheLeaksOfALostGameOnlyThoseUpToTheDecidingTickAreListed() {
        GameEngine engine = FakeGameHost.newBoundEngine();
        engine.loadLevel(LevelFixtures.levelWith(List.of(RoundDefinition.of("3 plain")), 100)
                .withCustomEnemies(List.of(PLAIN)).withStartingLives(2));
        engine.nextWave();

        int first = tickUntilLeaks(engine, 0, 1);
        int deciding = tickUntilLeaks(engine, first, 2);
        int afterwards = tickUntilLeaks(engine, deciding, 3);

        assertThat(engine.outcome()).isEqualTo(LevelOutcome.LOST);
        assertThat(leaksHeard(engine, afterwards)).extracting(sounding -> sounding.number().orElseThrow())
                .containsExactly((long) first, (long) deciding);
    }

    /** A game of a few waves in a place that sounds, against towers that draw on its luck. */
    private static GameEngine defended() {
        GameEngine engine = FakeGameHost.newBoundEngine(RandomSource.seeded(11));
        engine.loadLevel(LevelFixtures.levelWith(List.of(RoundDefinition.of("5 plain"), RoundDefinition.of("9 plain 2 loud")), 100)
                .withCustomEnemies(List.of(PLAIN, LOUD)).withGround(BoardGround.of(0, GroundMotif.RAIN, 0)));
        GameWorld world = engine.getGameWorld();
        int x = 0;
        for (TowerFactory.Type type : TowerFactory.Type.values()) {
            world.towers().add(TowerFixtures.tower(type, world, x % 5, x < 5 ? 1 : 3));
            x++;
        }
        return engine;
    }

    /** Plays every wave, each sent as the one before is cleared, {@code afterTick} told of every tick. */
    private static Played playedOut(GameEngine engine, IntConsumer afterTick) {
        for (int tick = 1; tick <= LAST_TICK && !engine.outcome().isOver(); tick++) {
            engine.requestNextWave();
            engine.doTick(tick);
            afterTick.accept(tick);
        }
        return Played.of(engine);
    }

    private static BoardMood moodFailingAtTwo(int time) {
        if (time == 2) {
            throw new IllegalStateException("no mood");
        }
        return BoardMood.calm();
    }

    private static GameEngine loaded(int waves) {
        GameEngine engine = FakeGameHost.newBoundEngine();
        engine.loadLevel(LevelFixtures.levelWith(Collections.nCopies(waves, RoundDefinition.of("plain")), 100)
                .withCustomEnemies(List.of(PLAIN)));
        return engine;
    }

    /** Sends the next wave and has it gone by the end of the tick {@code tick}. */
    private static void clearAWave(GameEngine engine, int tick) {
        engine.nextWave();
        engine.getGameWorld().enemies().clear();
        engine.doTick(tick);
    }

    private static void passTicks(GameEngine engine, int from, int to) {
        for (int tick = from; tick <= to; tick++) {
            engine.doTick(tick);
        }
    }

    /** Ticks on from {@code tick} until {@code leaks} enemies in all have got through; the tick the last of them did. */
    private static int tickUntilLeaks(GameEngine engine, int tick, int leaks) {
        int now = tick;
        while (engine.getGameWorld().enemies().leaks() < leaks && now < LAST_TICK) {
            engine.doTick(++now);
        }
        return now;
    }

    private static List<Sounding> leaksHeard(GameEngine engine, int tick) {
        return heard(engine, tick).stream().filter(sounding -> sounding.cue() == Cue.SIG_LIFE_LOST).toList();
    }

    /** The ids of the enemies of which the pulse after {@code tick} lists anything. */
    private static List<Long> enemiesHeard(GameEngine engine, int tick) {
        return heard(engine, tick).stream().map(Sounding::source).filter(SoundSource.Enemy.class::isInstance)
                .map(source -> ((SoundSource.Enemy) source).id()).distinct().toList();
    }

    private static long idOf(EnemyMob enemy) {
        return enemy.accept(EnemyMobVisitor.AS_DEFINED).id();
    }

    private static void leaveLives(GameEngine engine, int lives) {
        engine.getGameWorld().economy().apply(EconomyDelta.lives(lives - engine.getGameWorld().economy().state().lives()));
    }

    /** What the pulse after {@code tick} lists. */
    private static List<Sounding> heard(GameEngine engine, int tick) {
        SoundScene scene = new RenderPulse<>(engine, (_, _, _, _) -> tick, _ -> BoardMood.calm()).run(GAME, tick, 0, 0, 1).scene();
        return scene.soundings();
    }

    private static Sounding happened(Cue cue, long number) {
        return Sounding.happened(cue, SoundSource.game(), number);
    }
}
