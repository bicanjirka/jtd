package td.sound.listen;

import td.board.BoardMood;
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
    private final SpellCues spells = SpellCues.builtIn();
    private final ZoneLoops ground = ZoneLoops.builtIn();

    public SoundSceneBuilder(GameWorld world) {
        this.world = world;
    }

    /** The scene as {@code sight} finds it, {@code mood} being what the frame of the same pulse shows of the board. */
    public SoundScene build(PulseSight sight, BoardMood mood) {
        SoundingList heard = new SoundingList(sight.time(), this.world.getBoard());
        new RoundSoundings(this.world, sight.round(), heard).list();
        new PlaceSoundings(this.world, sight.round(), mood, this.ambience, heard).list();
        // After a loss what still flies and burns goes on unheard, and nothing is built, bought or sold.
        if (sight.round().ending() != Ending.LOST) {
            new TowerSoundings(this.world.waves().clock(), heard).list(this.world.towers().all());
            new ZoneSoundings(this.world.zones(), this.ground, heard).list();
            new TowerActSoundings(this.world.towers(), this.world.waves().clock(), this.spells, heard).list();
            new LevelSpellSoundings(this.world.spells(), heard).list();
            new BossSoundings(this.world.enemies(), heard).list();
        }
        new EnemySoundings(this.world.enemies(), this.voices, sight.round(), heard).list();
        TwinsFightReader twins = new TwinsFightReader(this.world.enemies(), this.world.phaseTurn(), heard);
        if (sight.round().ending() != Ending.LOST) {
            twins.list();
        }
        return SoundScene.of(sight.game(), new SituationReader(this.world, twins).read(sight), heard.all());
    }
}
