package td.sound.listen;

import td.board.BoardShow;
import td.enemy.EnemyMob;
import td.sound.scene.Ending;
import td.sound.scene.SoundScene;
import td.world.GameWorld;

/**
 * Describes what can be heard of the world at a render pulse, on the thread that builds the frame. It only reads: what
 * sounds is found in the state and in the marks the game keeps anyway, so nothing here is kept from pulse to pulse.
 */
public final class SoundSceneBuilder {

    private final GameWorld world;
    // Made here, so that one that cannot be built stops the start and not a pulse.
    private final GroundAmbience ambience = GroundAmbience.builtIn();
    private final EnemyVoices voices = EnemyVoices.builtIn();
    private final BossCues bossCues = BossCues.builtIn();
    private final BossReaders bossReaders = BossReaders.builtIn();
    private final SpellCues spells = SpellCues.builtIn();
    private final ZoneLoops ground = ZoneLoops.builtIn();

    public SoundSceneBuilder(GameWorld world) {
        this.world = world;
    }

    /** Whether a boss's fall in the world is still being heard out at {@code time}, which what the round has to tell waits for. */
    public boolean isFallHeard(int time) {
        return FallWait.isOn(this.world.enemies().getEnemies(), time);
    }

    /** The scene as {@code sight} finds it, {@code show} being what the frame of the same pulse shows of the board. */
    public SoundScene build(PulseSight sight, BoardShow show) {
        SoundingList heard = new SoundingList(sight.time(), this.world.getBoard());
        EnemyMob[] enemies = this.world.enemies().getEnemies();
        FallWait falls = FallWait.at(enemies, sight.time());
        BossSoundings bosses = new BossSoundings(enemies, this.bossCues, this.bossReaders, sight.standstill(), heard);
        new RoundSoundings(this.world, sight.round(), falls, heard).list();
        new PlaceSoundings(this.world, sight.round(), show, this.ambience, heard).list();
        // After a loss what still flies and burns goes on unheard, and nothing is built, bought or sold.
        if (sight.round().ending() != Ending.LOST) {
            new TowerSoundings(this.world.waves().clock(), heard).list(this.world.towers().all());
            new ZoneSoundings(this.world.zones(), this.ground, heard).list();
            new TowerActSoundings(this.world.towers(), this.spells, falls, heard).list();
            new TowerStopSoundings(this.world.waves().clock(), this.world.towerFreezes(), this.world.phaseTurn(), heard)
                    .list(this.world.towers().all());
            new LevelSpellSoundings(this.world.levelSpells(), this.world.spells().bar(), this.world.waves().clock(), falls, heard).list();
            bosses.list();
        }
        new EnemySoundings(enemies, this.voices, bosses, sight.round(), heard).list();
        TwinsFightReader twins = new TwinsFightReader(this.world.enemies(), this.world.phaseTurn(), heard);
        if (sight.round().ending() != Ending.LOST) {
            twins.list();
        }
        return SoundScene.of(sight.game(), new SituationReader(this.world, enemies, twins).read(sight, show), heard.all());
    }
}
