package td.ui.enemy;

import td.ui.paint.Stamps;
import td.ui.render.BossLightDraw;
import td.ui.render.BossWaveDraw;
import td.ui.render.EnemyLook;

import java.awt.AlphaComposite;
import java.awt.Composite;
import java.awt.Graphics2D;
import java.util.Map;

/** What one boss's light looks like on the ground, and what it sends out over it in the moments of its fight. */
interface BossAura {

    /** By boss. */
    Map<EnemyLook, BossAura> OF = Map.ofEntries(
            Map.entry(EnemyLook.TALOS, new TalosAura()),
            Map.entry(EnemyLook.THUNDER, new StormAura(EnemyLook.THUNDER)),
            Map.entry(EnemyLook.LIGHTNING, new StormAura(EnemyLook.LIGHTNING)),
            Map.entry(EnemyLook.PILGRIMAGE, new PilgrimageAura()),
            Map.entry(EnemyLook.LONG_WINTER, new LongWinterAura()),
            Map.entry(EnemyLook.CALDERA, new CalderaAura()),
            Map.entry(EnemyLook.CITADEL, new CitadelAura()),
            Map.entry(EnemyLook.LANDSLIDE, new LandslideAura()),
            Map.entry(EnemyLook.UNTOUCHABLE, new UntouchableAura()),
            Map.entry(EnemyLook.VIGIL, new VigilAura()),
            Map.entry(EnemyLook.GRANDMASTER, new GrandmasterAura()),
            Map.entry(EnemyLook.REGROWTH, new RegrowthAura()),
            Map.entry(EnemyLook.LAST_LAP, new LastLapAura()),
            Map.entry(EnemyLook.HAUNTING, new HauntingAura()),
            Map.entry(EnemyLook.BLACKOUT, new BlackoutAura()),
            Map.entry(EnemyLook.IMMACULATE, new ImmaculateAura()),
            Map.entry(EnemyLook.MINOTAUR, new MinotaurAura()),
            Map.entry(EnemyLook.KEEPER, new KeeperAura()),
            Map.entry(EnemyLook.MONOLITH, new MonolithAura()),
            Map.entry(EnemyLook.COLOSSUS, new ColossusAura()),
            Map.entry(EnemyLook.MOLTEN_CORE, new MoltenCoreAura()),
            Map.entry(EnemyLook.WARDEN, new WardenAura()));

    /** The light's size steps by this share of a cell, so that a board growing darker walks through few pictures of it. */
    int STEPS_PER_CELL = 6;

    /** What lies still in its light, {@code radius} in board pixels. */
    record Lying(EnemyLook look, double radius, boolean last, int stage) {
    }

    static void paintLight(Graphics2D g2, BossLightDraw light, int cell) {
        BossAura aura = OF.get(light.look());
        int steps = Math.round(light.radius() * STEPS_PER_CELL / cell);
        if (steps > 0) {
            double r = (double) steps * cell / STEPS_PER_CELL;
            Lying lying = new Lying(light.look(), r, light.last(), Math.round(light.stage() * 100));
            Composite before = g2.getComposite();
            g2.setComposite(AlphaComposite.SrcOver.derive(shows(light)));
            Stamps.paint(g2, lying, light.x(), light.y(), r * aura.lies(), g -> aura.lying(g, r, light.last(), light.stage()));
            g2.setComposite(before);
            aura.stirring(g2, light, shows(light));
        }
    }

    static void paintWave(Graphics2D g2, BossWaveDraw wave, int cell) {
        OF.get(wave.look()).wave(g2, wave, cell);
    }

    /** How whole its light is drawn: even at its least it is told apart from the ground. */
    private static float shows(BossLightDraw light) {
        return Math.min(1f, light.strength() * 1.25f + 0.2f * Math.min(1f, light.strength() * 4f));
    }

    /**
     * What lies still in its light, drawn once round the origin at its full strength and within {@code r} of it;
     * {@code stage} from 0 in a fight's first phase to 1 in its last.
     */
    void lying(Graphics2D g2, double r, boolean last, double stage);

    /** How far out what lies in its light reaches, as a share of the light's radius: its kept picture is no larger. */
    default double lies() {
        return 1.1;
    }

    /** What stirs in its light, every frame anew: small things only. {@code shows} from 0 to 1. */
    default void stirring(Graphics2D g2, BossLightDraw light, double shows) {
    }

    /** One moment of its fight; nothing for a moment its own effects tell. */
    void wave(Graphics2D g2, BossWaveDraw wave, int cell);
}
