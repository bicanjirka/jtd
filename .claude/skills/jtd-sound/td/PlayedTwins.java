package td;

import td.damage.Damage;
import td.effect.DamageSink;
import td.effect.Effect;
import td.enemy.BodyArchetype;
import td.enemy.DefinedEnemyMob;
import td.enemy.EnemyMob;
import td.enemy.EnemyMobVisitor;
import td.sound.mix.Sample;
import td.sound.scene.Cue;
import td.sound.scene.Fight;
import td.sound.scene.SoundScene;
import td.sound.scene.Sounding;
import td.ui.render.RenderFrame;
import td.util.TickRate;
import td.util.TickSpeed;
import td.wave.RoundDefinition;

import java.util.List;
import java.util.Locale;
import java.util.Optional;
import java.util.stream.Stream;

/**
 * A real fight of the twins with nobody else in their round, in which each is brought down at a moment that is set: the
 * game's own engine, standstill and render pulse make every scene. It prints each act, and each change of what the scenes
 * say of the fight, with its time, to be read beside the list of what was heard. The blows and the silence are given.
 */
public abstract class PlayedTwins implements SceneScripts.Script {

    private static final RoundDefinition ROUND = RoundDefinition.of("thunder", "lightning");

    private final GameEngine engine = HarnessLoadout.funded(PlayScripts.level().withRounds(List.of(ROUND)));
    private final PulsedGame game;
    private final double overAt;
    private final TimedActs acts = new TimedActs(this::tell);
    private String told = "";

    /** @param overAt when it ends, in seconds */
    protected PlayedTwins(TickSpeed speed, double overAt) {
        this.game = new PulsedGame(this.engine, speed, () -> {
        });
        this.overAt = overAt;
        // Within a tick, as a tower would: so the last blow, the fight's end and the victory come in one scene, as in the game.
        this.engine.getGameWorld().playtestHooks().add(_ -> this.acts.doDue(this.game.seconds()));
    }

    /** Sends the twins {@code at} seconds in. */
    protected final void send(double at) {
        this.acts.plan(at, "the twins are sent", this.engine::requestNextWave);
    }

    protected final void thunderFalls(double at) {
        this.acts.plan(at, "the Thunder is brought down", () -> this.bringDown(BodyArchetype.THUNDER));
    }

    protected final void lightningFalls(double at) {
        this.acts.plan(at, "the Lightning is brought down", () -> this.bringDown(BodyArchetype.LIGHTNING));
    }

    protected final void thunderIsSilenced(double at, double seconds) {
        int ticks = (int) Math.round(seconds * TickRate.TICKS_PER_SECOND);
        this.acts.plan(at, "the Thunder is silenced for " + ticks + " ticks",
                () -> this.living(BodyArchetype.THUNDER).applyEffect(Effect.silenced(ticks, DamageSink.none())));
    }

    private void bringDown(BodyArchetype body) {
        this.living(body).doDamage(Damage.physical(Integer.MAX_VALUE / 2));
    }

    private DefinedEnemyMob living(BodyArchetype body) {
        return Stream.of(this.engine.getGameWorld().enemies().getEnemies()).filter(mob -> !mob.isDead())
                .map((EnemyMob mob) -> mob.accept(EnemyMobVisitor.AS_DEFINED))
                .filter(mob -> mob.definition().archetype() == body).findFirst().orElseThrow();
    }

    @Override
    public final SoundScene sceneAt(long frame) {
        SoundScene scene = this.game.nextScene();
        this.tellFight(scene);
        return scene;
    }

    private void tellFight(SoundScene scene) {
        Optional<Fight> fight = scene.situation().fight();
        String now = "    " + fight.map(each -> each.stage() + ", force " + each.force() + ", " + each.voices()).orElse("no fight")
                + (scene.situation().standstill() ? ", the game stands still" : "")
                + scene.soundings().stream().filter(each -> each.cue() == Cue.BOSS_BOND_COUNT).findFirst().map(PlayedTwins::numbered).orElse("");
        if (!now.equals(this.told)) {
            this.told = now;
            this.tell(now);
        }
    }

    private static String numbered(Sounding pulse) {
        return ", pulse " + pulse.number().orElseThrow();
    }

    private void tell(String words) {
        System.out.printf(Locale.ROOT, "%6.2f  tick %d  %s%n", this.game.seconds(), this.game.time(), words);
    }

    @Override
    public final Optional<RenderFrame> seen() {
        return this.game.seen();
    }

    @Override
    public final boolean isOver(long frame) {
        return frame >= this.overAt * Sample.FRAMES_PER_SECOND;
    }
}
