package td.ui.tower;

import td.ui.being.BeingStamps;
import td.ui.paint.ColorAlpha;
import td.ui.paint.Easing;
import td.ui.paint.EffectLooks;
import td.ui.paint.SceneLight;
import td.ui.paint.Stamps;
import td.ui.render.BlastDraw;
import td.ui.render.BlastLook;
import td.ui.render.EffectLook;
import td.ui.render.StandingMotif;

import java.awt.AlphaComposite;
import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Composite;
import java.awt.Graphics2D;
import java.awt.geom.Ellipse2D;

/**
 * A Mortar's shells going off (a nuke's in {@link NukeBlastArt}): a flash, a few painted puffs and thrown pieces, then a
 * flat mark; each kind its own. What a blast throws up stands on the board, lit like it; what spreads (a scorch, a field,
 * the rings of its reach) lies flat on the ground. Every piece is a kept picture placed by the blast's progress and
 * seed; nothing is stored.
 */
public final class BlastArt {

    /** A flash is kept small: past it, its picture costs more to place than the moment is worth. */
    private static final double FLASH_CELLS = 0.18;
    private static final double FLASH_HEIGHT = 0.15;
    /** How much larger a Heavy's fireball and throw are than a Normal's. */
    private static final double HEAVY_SIZE = 1.35;
    /**
     * A fireball's lumps, farthest first: across, down, height and size, each a share of the fireball, and how far down
     * its ramp the lump starts.
     */
    private static final double[][] LUMPS = {{0, 0, 1.0, 1.0, 0}, {0.65, 0.15, 0.35, 0.55, 2}, {-0.6, 0.2, 0.45, 0.62, 1}};
    private static final int CLODS = 5;
    private static final int SLIVERS = 9;
    private static final int DUST_LUMPS = 14;
    private static final int NAPALM_FIRES = 8;
    private static final int NAPALM_SMOKES = 3;
    private static final int TAR_DROPS = 6;
    private static final int CRYO_SHARDS = 7;
    private static final int CRYO_VAPOURS = 4;
    /** How flat what is thrown out over the ground lies: its depth shortened against its width. */
    private static final double THROWN_DEPTH = 0.6;
    private static final int LAST_TONE = EffectLooks.TONE_STEPS - 1;

    private BlastArt() {
    }

    /** What a blast throws up, over everything that stands near it; what it lays flat is {@link #ground}. */
    static void paint(Graphics2D g2, BlastDraw blast, SceneLight light) {
        ImpactSite site = new ImpactSite(g2, blast.x(), blast.y(), blast.unit(), light);
        switch (blast.look()) {
            case NORMAL -> fireball(site, blast, 1);
            case HEAVY -> fireball(site, blast, HEAVY_SIZE);
            case SHRAPNEL -> shrapnel(site, blast);
            case CONCUSSION -> dustWall(site, blast);
            case NAPALM -> napalm(site, blast);
            case TAR -> tar(site, blast);
            case CRYO -> cryo(site, blast);
            case NUKE -> NukeBlastArt.paint(g2, blast);
        }
    }

    /**
     * What a blast lays on the ground, under everything that stands: its scorch or field, the rings of its reach. A
     * Normal's rings are its frame's own ring draws.
     */
    public static void ground(Graphics2D g2, BlastDraw b) {
        ImpactSite site = new ImpactSite(g2, b.x(), b.y(), b.unit(), SceneLight.none());
        double p = b.progress();
        double lasting = 1 - Easing.inOut(0.7, 1, p);
        switch (b.look()) {
            case NORMAL, HEAVY -> {
                site.scorch(b.edge() * 0.55 * ImpactSite.stepped(p * 3), EffectLook.BLAST_SCORCH, 0.6 * lasting);
                if (b.look() == BlastLook.HEAVY) {
                    shockRings(site, b);
                }
            }
            case SHRAPNEL -> {
                site.scorch(b.edge() * 0.4, EffectLook.BLAST_SCORCH, 0.5 * ImpactSite.stepped(p * 3) * lasting);
                shockRings(site, b);
            }
            case CONCUSSION -> concussionGround(site, b);
            case NAPALM -> {
                site.scorch(b.edge(), EffectLooks.tone(EffectLook.NAPALM, 3), 0.35 * (1 - 0.5 * p) * lasting);
                reachRings(site, b, EffectLook.NAPALM_RING);
            }
            case TAR -> tarGround(site, b);
            case CRYO -> {
                site.field(b.edge() * ImpactSite.stepped(p * 2.5), EffectLook.CRYO_FIELD,
                        0.5 * (1 - Easing.inOut(0.8, 1, p)));
                reachRings(site, b, EffectLook.BLAST_SHOCK_RING);
            }
            case NUKE -> NukeBlastArt.ground(g2, b);
        }
    }

    /**
     * The rings of a blast's reach: a bright one round its full-damage core, a faint one round its edge, both settling
     * in quickly and fading with the blast.
     */
    static void reachRings(ImpactSite site, BlastDraw b, EffectLook look) {
        double p = b.progress();
        double settle = Math.round(Easing.out(p / 0.2) * 4) / 4.0;
        double fade = 1 - p;
        site.ring(b.core() * (0.75 + 0.25 * settle), look, 0.95 * fade);
        if (b.edge() > b.core()) {
            site.ring(b.edge() * (0.85 + 0.15 * settle), look, 0.38 * fade);
        }
    }

    /** A Heavy's shock ring running out to its core, and a fainter wave on to its edge. */
    private static void shockRings(ImpactSite site, BlastDraw b) {
        double p = b.progress();
        double toCore = Easing.clamp01(p / 0.5);
        if (toCore < 1) {
            site.ring(b.core() * ImpactSite.stepped(Easing.out(toCore)), EffectLook.BLAST_SHOCK_RING, 0.95 * (1 - toCore * 0.6));
        }
        double wave = Easing.clamp01((p - 0.1) / 0.9);
        if (wave > 0 && wave < 1 && b.edge() > b.core()) {
            site.ring(b.core() + (b.edge() - b.core()) * ImpactSite.stepped(Easing.out(wave)), EffectLook.BLAST_SHOCK_RING,
                    0.4 * (1 - wave));
        }
    }

    private static void flash(ImpactSite site, EffectLook tone, double share) {
        if (share < 1) {
            site.stand(StandingMotif.FLASH, tone, 0, 0, 0, FLASH_HEIGHT, FLASH_CELLS, 1 - share, 0);
        }
    }

    // ---- a Normal and a Heavy ---------------------------------------------------------------------------------------

    /** A flash, a fireball of puffs going grey as it rises, clods thrown out and falling back. */
    private static void fireball(ImpactSite site, BlastDraw b, double k) {
        double p = b.progress();
        double o = Easing.out(p);
        boolean heavy = k > 1;
        flash(site, heavy ? EffectLook.BLAST_SHOCK_RING : EffectLook.BLAST_FIRE, p / 0.35);
        clods(site, b, k, true);
        double grey = Math.min(1, p * 1.6);
        double alpha = Math.min(1, 1.6 * (1 - p));
        double d = (0.05 + 0.16 * o) * k;
        for (int i = 0; i < LUMPS.length; i++) {
            double[] lump = LUMPS[i];
            int step = (int) Math.round(lump[4] * (1 - grey) + LAST_TONE * grey);
            site.stand(StandingMotif.PUFF, EffectLook.BLAST_FIRE, step, lump[0] * d, lump[1] * d, 0.04 + 0.3 * o * k * lump[2],
                    (0.06 + 0.1 * o) * k * lump[3] * 1.4, alpha, i);
        }
        clods(site, b, k, false);
    }

    /** Clods of earth thrown out over the blast, up and back down: those behind the fireball, or those before it. */
    private static void clods(ImpactSite site, BlastDraw b, double k, boolean behind) {
        double p = b.progress();
        double o = Easing.out(p);
        double d = (0.1 + 0.45 * o) * k;
        double z = 0.4 * o * (1 - o) * k + 0.02;
        for (int i = 0; i < CLODS; i++) {
            double a = i * 1.26 + 0.2 + b.seed();
            if (Math.sin(a) < 0 == behind) {
                site.stand(StandingMotif.CHIP, EffectLook.BLAST_CLOD, 0, Math.cos(a) * d, Math.sin(a) * d * THROWN_DEPTH, z,
                        0.025, Math.min(1, 4 * (1 - p)), 0);
            }
        }
    }

    // ---- shrapnel --------------------------------------------------------------------------------------------------

    /** A flash and slivers of iron thrown wide, to the blast's edge. */
    private static void shrapnel(ImpactSite site, BlastDraw b) {
        double p = b.progress();
        double o = Easing.out(p);
        flash(site, EffectLook.BLAST_FIRE, p / 0.3);
        double d = 0.12 + b.edge() / b.unit() * 0.9 * o;
        for (int i = 0; i < SLIVERS; i++) {
            double a = i * Math.PI * 2 / SLIVERS + 0.2 + b.seed();
            site.stand(StandingMotif.SLIVER, EffectLook.SHRAPNEL_IRON, 0, Math.cos(a) * d, Math.sin(a) * d * THROWN_DEPTH, 0.12,
                    0.1, Math.min(1, 2 * (1 - p)), bearing(Math.atan2(Math.sin(a) * THROWN_DEPTH, Math.cos(a)), Math.PI));
        }
    }

    /** Which of a motif's kept poses lies nearest {@code angle}, its poses spread evenly over {@code turn}. */
    static int bearing(double angle, double turn) {
        return Math.floorMod((int) Math.round(angle / (turn / BeingStamps.POSES)), BeingStamps.POSES);
    }

    // ---- concussion ------------------------------------------------------------------------------------------------

    /** One low wall of dust rolling out along the ground: its lumps, the back half first. */
    private static void dustWall(ImpactSite site, BlastDraw b) {
        double p = b.progress();
        double o = Easing.out(p);
        double d = b.edge() / b.unit() * ImpactSite.stepped(0.2 + 0.75 * o);
        for (int half = 0; half < 2; half++) {
            for (int i = 0; i < DUST_LUMPS; i++) {
                double a = i * Math.PI * 2 / DUST_LUMPS;
                if (Math.sin(a) < 0 == (half == 0)) {
                    site.stand(StandingMotif.PUFF, EffectLook.CONCUSSION_DUST, 0, Math.cos(a) * d, Math.sin(a) * d, 0.005,
                            0.07 + 0.03 * o, 0.7 * (1 - p), i);
                }
            }
        }
    }

    private record DustBand(int radiusSteps, int widthSteps, int scale) {
    }

    /** Sixteenths of a cell a dust band's radius and width are kept in. */
    private static final int BAND_STEPS_PER_CELL = 16;

    /** Two rings running out and the flat band of dust the wall rolls along. */
    private static void concussionGround(ImpactSite site, BlastDraw b) {
        double p = b.progress();
        double o = Easing.out(p);
        double fade = 1 - p;
        site.ring(b.edge() * ImpactSite.stepped(0.3 + 0.7 * o), EffectLook.BLAST_SHOCK_RING, 0.8 * fade);
        site.ring(b.edge() * ImpactSite.stepped(0.15 + 0.55 * o), EffectLook.STONE_RING, 0.6 * fade);
        double u = b.unit();
        int scale = Math.max(1, (int) Math.round(u));
        int radiusSteps = (int) Math.round(b.edge() / u * ImpactSite.stepped(0.2 + 0.75 * o) * BAND_STEPS_PER_CELL);
        int widthSteps = (int) Math.round((0.12 + 0.06 * o) * BAND_STEPS_PER_CELL);
        if (radiusSteps <= 0 || fade <= 0) {
            return;
        }
        float radius = (float) radiusSteps / BAND_STEPS_PER_CELL * scale;
        float width = (float) widthSteps / BAND_STEPS_PER_CELL * scale;
        Color band = EffectLooks.tone(EffectLook.CONCUSSION_DUST, LAST_TONE);
        Graphics2D g2 = site.graphics();
        Composite composite = g2.getComposite();
        g2.setComposite(AlphaComposite.getInstance(AlphaComposite.SRC_OVER, (float) (0.6 * fade)));
        Stamps.paint(g2, new DustBand(radiusSteps, widthSteps, scale), (float) b.x(), (float) b.y(), radius + width,
                g -> {
                    g.setStroke(new BasicStroke(width, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
                    g.setColor(band);
                    g.draw(new Ellipse2D.Float(-radius, -radius, radius * 2, radius * 2));
                });
        g2.setComposite(composite);
    }

    // ---- napalm ----------------------------------------------------------------------------------------------------

    /** Fire splashes out to the edge and stands there; black smoke rolls up out of the middle. */
    private static void napalm(ImpactSite site, BlastDraw b) {
        double p = b.progress();
        double o = Easing.out(p);
        flash(site, EffectLook.BLAST_FIRE, p / 0.3);
        napalmFires(site, b, true);
        int smoke = (int) Math.round(LAST_TONE * Math.min(1, p * 2));
        double alpha = Math.min(1, 0.4 + p) * (1 - Easing.inOut(0.8, 1, p));
        for (int i = 0; i < NAPALM_SMOKES; i++) {
            double a = i * 2.1 + 0.3;
            site.stand(StandingMotif.PUFF, EffectLook.NAPALM_SMOKE, smoke, Math.cos(a) * 0.08, Math.sin(a) * 0.04 - 0.05,
                    0.2 + 0.45 * o, 0.07 + 0.07 * o, alpha, i);
        }
        napalmFires(site, b, false);
    }

    /** The fires the splash leaves standing round the blast: those behind its middle, or those before it. */
    private static void napalmFires(ImpactSite site, BlastDraw b, boolean behind) {
        double p = b.progress();
        double spread = Math.min(1, Easing.out(p) * 1.3);
        double grown = Math.min(1, p * 4);
        double alpha = 1 - Easing.inOut(0.85, 1, p);
        double reach = b.edge() / b.unit();
        for (int i = 0; i < NAPALM_FIRES; i++) {
            double a = i * Math.PI * 2 / NAPALM_FIRES + 0.25;
            if (Math.sin(a) < 0 == behind) {
                double d = reach * (i % 2 == 0 ? 0.82 : 0.45) * spread;
                site.stand(StandingMotif.FIRE, EffectLook.NAPALM, 0, Math.cos(a) * d, Math.sin(a) * d, 0,
                        (0.1 + 0.08 * (i % 2)) * grown, alpha, Math.floorMod((int) (p * 15) + i, BeingStamps.POSES));
            }
        }
    }

    // ---- tar -------------------------------------------------------------------------------------------------------

    /** A crown of tar thrown up round the hole, falling back into the pool. */
    private static void tar(ImpactSite site, BlastDraw b) {
        double p = b.progress();
        double o = Easing.out(p);
        double d = 0.12 + 0.3 * o;
        double lift = Math.max(0, 0.55 * Math.sin(Math.min(1, p * 1.4) * Math.PI));
        double alpha = 1 - Easing.inOut(0.8, 1, p);
        for (int half = 0; half < 2; half++) {
            for (int i = 0; i < TAR_DROPS; i++) {
                double a = i * Math.PI / 3 + 0.4;
                if (Math.sin(a) < 0 == (half == 0)) {
                    site.stand(StandingMotif.CHIP, EffectLook.TAR, 4, Math.cos(a) * d, Math.sin(a) * d * THROWN_DEPTH,
                            lift * (0.7 + 0.3 * (i % 2)) + 0.03, 0.05, alpha, 0);
                }
            }
        }
    }

    /** The pool spreading out to the edge, its gloss, and the rings of its reach. */
    private static void tarGround(ImpactSite site, BlastDraw b) {
        double p = b.progress();
        double lasting = 1 - Easing.inOut(0.8, 1, p);
        double pool = b.edge() * ImpactSite.stepped(p * 1.8);
        site.field(pool, EffectLook.TAR_POOL, 0.95 * lasting);
        reachRings(site, b, EffectLook.TAR_RING);
        if (p > 0.3) {
            Graphics2D g2 = site.graphics();
            Color gloss = EffectLooks.color(EffectLook.TAR_GLOSS);
            g2.setColor(ColorAlpha.withAlpha(gloss, (int) Math.round(255 * 0.45 * lasting)));
            g2.fill(new Ellipse2D.Double(site.x() - pool * 0.55, site.y() - pool * 0.42, pool * 0.6, pool * 0.16));
            g2.setColor(ColorAlpha.withAlpha(gloss, (int) Math.round(255 * 0.35 * lasting)));
            g2.fill(new Ellipse2D.Double(site.x() + pool * 0.15, site.y() - pool * 0.2, pool * 0.25, pool * 0.08));
        }
    }

    // ---- cryo ------------------------------------------------------------------------------------------------------

    /** Ice spikes up in a ring round a tall middle one, and a bank of frost vapour rolls out low. */
    private static void cryo(ImpactSite site, BlastDraw b) {
        double p = b.progress();
        double o = Easing.out(p);
        double reach = b.edge() / b.unit();
        double grown = Math.min(1, p * 3) * (1 - Math.max(0, p - 0.7) / 0.3 * 0.5);
        double alpha = 1 - Easing.inOut(0.85, 1, p);
        double d = reach * 0.6;
        for (int half = 0; half < 2; half++) {
            for (int i = 0; i < CRYO_SHARDS; i++) {
                double a = i * Math.PI * 2 / CRYO_SHARDS + 0.3;
                if (Math.sin(a) < 0 == (half == 0)) {
                    site.stand(StandingMotif.SHARD, EffectLook.FROST, LAST_TONE, Math.cos(a) * d, Math.sin(a) * d * THROWN_DEPTH,
                            0, 0.32 * grown * (0.7 + 0.3 * (i % 3)), alpha, bearing(a, Math.PI * 2));
                }
            }
            if (half == 0) {
                site.stand(StandingMotif.SHARD, EffectLook.FROST, 3, 0, 0, 0, 0.45 * Math.min(1, p * 3), alpha, 0);
            }
        }
        for (int i = 0; i < CRYO_VAPOURS; i++) {
            double a = i * 1.57 + 0.8;
            site.stand(StandingMotif.PUFF, EffectLook.FROST, 0, Math.cos(a) * reach * 0.5 * o, Math.sin(a) * reach * 0.3 * o, 0.05,
                    0.1 + 0.06 * o, 0.45 * (1 - p), i);
        }
    }
}
