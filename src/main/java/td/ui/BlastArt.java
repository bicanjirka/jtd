package td.ui;

import td.ui.ParticleArt.Bank;
import td.ui.ParticleArt.Puff;
import td.ui.render.BlastDraw;
import td.ui.render.BoardFlashDraw;
import td.ui.render.EnemyDraw;
import td.ui.render.ShellTrail;

import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.Shape;
import java.awt.geom.Ellipse2D;
import java.awt.geom.Path2D;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

/**
 * A Mortar's shells going off (a nuke's in {@link NukeBlastArt}). What a blast throws up stands on the board like
 * everything else: each puff of fire or smoke is lit from the top left, its side turned down the screen in shade, and
 * the nearer puffs, lower on the screen, cover the farther ones. What spreads (a shock ring, a scorch) lies flat on the
 * ground. Every particle is a function of the blast's progress and seed; nothing is stored.
 */
final class BlastArt {

    private static final Color HEAVY_SMOKE = new Color(0x6e6660);
    private static final Color SOOT = new Color(0x3a3030);
    private static final Color DIRT = new Color(0x6a5038);
    static final Color TAR_SMOKE = new Color(0x4a4256);
    private static final Color TAR_FLASH = new Color(0xb49ad8);
    private static final Color VAPOUR = new Color(0xd8eefa);
    private static final Color FROST_FLASH = new Color(0xdff6ff);

    private BlastArt() {
    }

    /** What a blast throws up, over everything that stands near it; what it lays flat is {@link #ground}. */
    static void paint(Graphics2D g2, BlastDraw blast) {
        switch (blast.look()) {
            case NORMAL -> normal(g2, blast);
            case HEAVY -> heavy(g2, blast);
            case SHRAPNEL -> shrapnel(g2, blast);
            case CONCUSSION -> concussion(g2, blast);
            case NAPALM -> napalm(g2, blast);
            case TAR -> tar(g2, blast);
            case CRYO -> cryo(g2, blast);
            case NUKE -> NukeBlastArt.paint(g2, blast);
        }
    }

    // ---- shared by the blasts --------------------------------------------------------------------------------------

    /** Where something thrown out at {@code share} of its flight is: out along the ground, up and back down. */
    private static double[] thrown(double x, double y, double angle, double reach, double height, double share) {
        double s = Easing.clamp01(share);
        return new double[] {x + Math.cos(angle) * reach * s, y + Math.sin(angle) * reach * s,
                height * 4 * s * (1 - s)};
    }

    /** The first bright moment of a blast: a glow round its core and a hot heart. */
    private static void flash(Graphics2D g2, double x, double y, double r, Color color, double share) {
        if (share >= 1) {
            return;
        }
        double fade = 1 - share;
        TowerLifeArt.glow(g2, x, y, r * (0.9 + 0.5 * share), color, 0.85 * fade);
        ParticleArt.flat(g2, x, y, r * 0.42 * fade, ParticleArt.WHITE_HOT, fade);
    }

    /** A cloud's puff number {@code i} of {@code n}: spread over a disc evenly, the first ones in the middle. */
    private static double spiral(int i, int n) {
        return Math.sqrt((i + 0.5) / n);
    }

    // ---- a Normal --------------------------------------------------------------------------------------------------

    private static final int NORMAL_PUFFS = 5;
    private static final int NORMAL_CLODS = 4;

    /** A small burst: a quick flash, a little fireball that turns to smoke as it rises, a few clods. */
    private static void normal(Graphics2D g2, BlastDraw b) {
        double p = b.progress();
        double u = b.unit();
        flash(g2, b.x(), b.y(), b.core() * 0.7, ParticleArt.YELLOW_FIRE, p / 0.35);
        double grow = Easing.outStrong(p / 0.5);
        double fade = 1 - Easing.inOut(0.5, 1, p);
        List<Puff> puffs = new ArrayList<>();
        for (int i = 0; i < NORMAL_PUFFS; i++) {
            double h = ParticleArt.hash(b.seed(), i);
            double angle = i * 2.4 + b.seed();
            double out = b.core() * 0.25 * spiral(i, NORMAL_PUFFS) * (0.5 + grow);
            double gx = b.x() + Math.cos(angle) * out;
            double gy = b.y() + Math.sin(angle) * out * 0.75;
            double rise = u * (0.06 + 0.22 * Easing.outStrong(p));
            double r = b.core() * 0.2 * (0.7 + 0.5 * ParticleArt.hash(b.seed(), 100 + i)) * (0.5 + 0.6 * grow);
            Color color = ParticleArt.ramp(1 - p * (1.4 + 0.5 * h), SOOT, HEAVY_SMOKE, ParticleArt.ORANGE_FIRE,
                    ParticleArt.YELLOW_FIRE, ParticleArt.WHITE_HOT);
            puffs.add(new Puff(gx, gy - rise, r, color, fade, gy - rise * 0.3));
        }
        clods(g2, b, NORMAL_CLODS, p * 1.2);
        ParticleArt.puffs(g2, puffs);
    }

    // ---- a Heavy ---------------------------------------------------------------------------------------------------

    private static final int HEAVY_PUFFS = 10;
    private static final int HEAVY_CLODS = 10;

    /** Brief and hard: a white flash, a shock ring, a fireball that cools to smoke as it lifts, clods of earth. */
    private static void heavy(Graphics2D g2, BlastDraw b) {
        double p = b.progress();
        double u = b.unit();
        flash(g2, b.x(), b.y(), b.core() * 1.1, ParticleArt.YELLOW_FIRE, p / 0.3);
        double grow = Easing.outStrong(p / 0.4);
        double fade = 1 - Easing.inOut(0.6, 1, p);
        List<Puff> puffs = new ArrayList<>();
        for (int i = 0; i < HEAVY_PUFFS; i++) {
            double h = ParticleArt.hash(b.seed(), i);
            double size = 0.6 + 0.7 * ParticleArt.hash(b.seed(), 100 + i);
            double angle = i * 2.4 + b.seed();
            double inner = 1 - (double) i / HEAVY_PUFFS;
            double out = b.core() * 0.32 * spiral(i, HEAVY_PUFFS) * (0.5 + grow);
            double gx = b.x() + Math.cos(angle) * out;
            double gy = b.y() + Math.sin(angle) * out * 0.75;
            double rise = u * (0.12 + (0.2 + 0.45 * inner) * Easing.outStrong(p * 1.2));
            double r = b.core() * 0.25 * size * (0.45 + 0.75 * grow) * (1 - 0.3 * Easing.inOut(0.6, 1, p));
            Color color = ParticleArt.ramp(1.05 - p * (1.3 + 0.6 * h) - 0.15 * (1 - inner), HEAVY_SMOKE,
                    ParticleArt.RED_FIRE, ParticleArt.ORANGE_FIRE, ParticleArt.YELLOW_FIRE, ParticleArt.WHITE_HOT);
            puffs.add(new Puff(gx, gy - rise, r, color, fade, gy - rise * 0.3));
        }
        clods(g2, b, HEAVY_CLODS, p * 1.3);
        ParticleArt.puffs(g2, puffs);
    }

    private static final int SHRAPNEL_SPARKS = 12;
    private static final Color SPARK = new Color(0xfff0c0);

    /** A Heavy's fireball with hot metal flying out of it to its edge, sparks that dim as they fly. */
    private static void shrapnel(Graphics2D g2, BlastDraw b) {
        heavy(g2, b);
        double flight = b.progress() / 0.6;
        if (flight >= 1) {
            return;
        }
        for (int i = 0; i < SHRAPNEL_SPARKS; i++) {
            double h = ParticleArt.hash(b.seed(), 140 + i);
            double angle = ParticleArt.hash(b.seed(), 160 + i) * 2 * Math.PI;
            double[] at = thrown(b.x(), b.y(), angle, b.edge() * (0.6 + 0.4 * h), b.unit() * 0.25 * h,
                    Easing.outStrong(flight));
            ParticleArt.glint(g2, at[0], at[1] - at[2], b.unit() * (0.08 + 0.05 * h), ParticleArt.mix(SPARK,
                    ParticleArt.ORANGE_FIRE, flight), 1 - flight);
        }
    }

    private static final int CONCUSSION_DUST = 14;

    /**
     * A Heavy's fireball with a pressure wave: a second, heavier shock ring behind the first and a wall of dust it
     * rolls out along the ground to the blast's edge.
     */
    private static void concussion(Graphics2D g2, BlastDraw b) {
        double p = b.progress();
        double u = b.unit();
        double wave = Easing.clamp01((p - 0.1) / 0.55);
        if (wave < 1) {
            double reach = b.edge() * Easing.outStrong(wave);
            List<Puff> dust = new ArrayList<>();
            for (int i = 0; i < CONCUSSION_DUST; i++) {
                double angle = i * 2 * Math.PI / CONCUSSION_DUST + ParticleArt.hash(b.seed(), 180 + i) * 0.3;
                double gx = b.x() + Math.cos(angle) * reach;
                double gy = b.y() + Math.sin(angle) * reach * 0.75;
                double r = u * (0.07 + 0.06 * ParticleArt.hash(b.seed(), 200 + i)) * (0.6 + wave);
                dust.add(new Puff(gx, gy - r * 0.4, r, DIRT, 0.8 * (1 - wave)));
            }
            ParticleArt.puffs(g2, dust);
        }
        heavy(g2, b);
    }

    /** Clods of earth thrown out over the blast, up and back down onto the ground. */
    private static void clods(Graphics2D g2, BlastDraw b, int count, double share) {
        if (share >= 1) {
            return;
        }
        for (int i = 0; i < count; i++) {
            double h = ParticleArt.hash(b.seed(), 40 + i);
            double angle = ParticleArt.hash(b.seed(), 60 + i) * 2 * Math.PI;
            double[] at = thrown(b.x(), b.y(), angle, b.edge() * (0.5 + 0.45 * h), b.unit() * (0.6 + 0.7 * h), share);
            double r = b.unit() * (0.03 + 0.03 * ParticleArt.hash(b.seed(), 80 + i));
            ParticleArt.flat(g2, at[0], at[1] - at[2], r, DIRT, 1);
            ParticleArt.flat(g2, at[0] - r * 0.3, at[1] - at[2] - r * 0.3, r * 0.45, ParticleArt.mix(DIRT,
                    Color.WHITE, 0.3), 1);
        }
    }

    // ---- napalm ----------------------------------------------------------------------------------------------------

    private static final int NAPALM_FLAMES = 14;
    private static final int NAPALM_PUFFS = 8;
    private static final int NAPALM_DROPS = 9;

    /**
     * Burning jelly thrown wide: a wall of flame that runs out across the ground, a fireball that rolls up into black
     * smoke, and burning gobs that land and burn on.
     */
    private static void napalm(Graphics2D g2, BlastDraw b) {
        double p = b.progress();
        double u = b.unit();
        double spread = Easing.outStrong(p / 0.3);
        flash(g2, b.x(), b.y(), b.core() * 1.2, ParticleArt.ORANGE_FIRE, p / 0.22);
        double burn = Math.pow(1 - p, 0.6);
        List<double[]> flames = new ArrayList<>();
        for (int i = 0; i < NAPALM_FLAMES; i++) {
            double h = ParticleArt.hash(b.seed(), i);
            double angle = i * 2.4 + h * 0.4;
            double reach = spiral(i, NAPALM_FLAMES);
            double out = b.edge() * 0.8 * reach * spread;
            flames.add(new double[] {b.x() + Math.cos(angle) * out, b.y() + Math.sin(angle) * out, h, reach, i});
        }
        flames.sort(Comparator.comparingDouble(f -> f[1]));
        List<Puff> back = new ArrayList<>();
        List<Puff> front = new ArrayList<>();
        double grow = Easing.outStrong(p / 0.45);
        for (int i = 0; i < NAPALM_PUFFS; i++) {
            double h = ParticleArt.hash(b.seed(), 20 + i);
            double size = 0.7 + 0.6 * ParticleArt.hash(b.seed(), 120 + i);
            double angle = i * 2.4 + b.seed() * 0.7;
            double inner = 1 - (double) i / NAPALM_PUFFS;
            double out = b.core() * 0.35 * spiral(i, NAPALM_PUFFS) * (0.5 + grow);
            double gx = b.x() + Math.cos(angle) * out;
            double gy = b.y() + Math.sin(angle) * out * 0.7;
            double rise = u * (0.15 + (0.6 + 0.9 * inner) * Easing.outStrong(p * 1.05));
            double r = b.core() * 0.27 * size * (0.45 + 0.8 * grow);
            Color color = ParticleArt.ramp(1 - p * (1.5 + 0.6 * h) - 0.25 * inner, SOOT, ParticleArt.RED_FIRE,
                    ParticleArt.ORANGE_FIRE, ParticleArt.YELLOW_FIRE);
            Puff puff = new Puff(gx, gy - rise, r, color, 1 - Easing.inOut(0.62, 1, p));
            (rise > u * 0.45 ? back : front).add(puff);
        }
        ParticleArt.puffs(g2, back);
        for (double[] f : flames) {
            double flicker = 0.8 + 0.2 * Math.sin(p * 37 + f[4] * 2.1 + b.seed());
            double height = u * (0.35 + 0.35 * f[2]) * (1.35 - 0.6 * f[3]) * burn * flicker;
            ParticleArt.flame(g2, f[0], f[1], u * (0.13 + 0.05 * f[2]), height, 1 - Easing.inOut(0.8, 1, p));
        }
        ParticleArt.puffs(g2, front);
        for (int i = 0; i < NAPALM_DROPS; i++) {
            double h = ParticleArt.hash(b.seed(), 40 + i);
            double angle = ParticleArt.hash(b.seed(), 60 + i) * 2 * Math.PI;
            double share = p * 2.2 / (0.8 + 0.4 * h);
            double[] at = thrown(b.x(), b.y(), angle, b.edge() * (0.6 + 0.4 * h), u * (0.5 + 0.4 * h), share);
            if (share < 1) {
                ParticleArt.flat(g2, at[0], at[1] - at[2], u * 0.055, ParticleArt.ORANGE_FIRE, 1);
                ParticleArt.flat(g2, at[0] - u * 0.012, at[1] - at[2] - u * 0.012, u * 0.03, ParticleArt.YELLOW_FIRE,
                        1);
            } else {
                double flicker = 0.8 + 0.2 * Math.sin(p * 41 + i * 1.3);
                ParticleArt.flame(g2, at[0], at[1], u * 0.06, u * 0.2 * (1 - p) * flicker, 1 - Easing.inOut(0.8, 1, p));
            }
        }
    }

    // ---- tar -------------------------------------------------------------------------------------------------------

    private static final int TAR_SPIKES = 10;
    private static final int TAR_GLOBS = 12;

    /**
     * Thick tar hitting the ground: a crown of it splashes up round the hole and falls back, gobs fly out and splat
     * flat, and a thin dirty smoke lifts off.
     */
    private static void tar(Graphics2D g2, BlastDraw b) {
        double p = b.progress();
        double u = b.unit();
        flash(g2, b.x(), b.y(), b.core() * 0.9, TAR_FLASH, p / 0.18);
        double fade = 1 - Easing.inOut(0.7, 1, p);
        double crown = Math.sin(Math.PI * Easing.clamp01(p / 0.6));
        double ringR = tarRing(b);
        List<double[]> spikes = new ArrayList<>();
        for (int i = 0; i < TAR_SPIKES; i++) {
            double h = ParticleArt.hash(b.seed(), i);
            double angle = i * 2 * Math.PI / TAR_SPIKES + h * 0.3;
            spikes.add(new double[] {b.x() + Math.cos(angle) * ringR, b.y() + Math.sin(angle) * ringR * 0.8, h,
                    Math.cos(angle)});
        }
        spikes.sort(Comparator.comparingDouble(s -> s[1]));
        for (double[] s : spikes) {
            spike(g2, s[0], s[1], u * 0.075, u * (0.4 + 0.4 * s[2]) * crown, s[3] * 0.3, fade);
        }
        for (int i = 0; i < TAR_GLOBS; i++) {
            double h = ParticleArt.hash(b.seed(), 40 + i);
            double share = p * 2.4 / (0.8 + 0.4 * h);
            if (share < 1) {
                double angle = ParticleArt.hash(b.seed(), 60 + i) * 2 * Math.PI;
                double[] at = thrown(b.x(), b.y(), angle, b.edge() * (0.5 + 0.45 * h), u * (0.5 + 0.5 * h), share);
                ParticleArt.glob(g2, at[0], at[1] - at[2], u * (0.055 + 0.035 * h), 1);
            }
        }
        double smoke = Easing.inOut(0.1, 0.4, p) * (1 - Easing.inOut(0.6, 1, p));
        List<Puff> puffs = new ArrayList<>();
        for (int i = 0; i < 4; i++) {
            double h = ParticleArt.hash(b.seed(), 90 + i);
            double gx = b.x() + (h - 0.5) * b.core() * 0.5 + Math.sin(p * 4 + i) * u * 0.05;
            puffs.add(new Puff(gx, b.y() - u * (0.35 + 0.7 * p + 0.25 * i), b.core() * (0.14 + 0.1 * p + 0.03 * i),
                    TAR_SMOKE, 0.6 * smoke, -i));
        }
        ParticleArt.puffs(g2, puffs);
    }

    /** Tar lying where it splashed: a dark pool with a gloss on its lit side. */
    static void splat(Graphics2D g2, double x, double y, double r, double alpha) {
        g2.setColor(ParticleArt.faded(ParticleArt.TAR.shade(), 0.95 * alpha));
        g2.fill(new Ellipse2D.Double(x - r, y - r * 0.75, r * 2, r * 1.5));
        g2.setColor(ParticleArt.faded(ParticleArt.TAR.highlight(), 0.5 * alpha));
        g2.fill(new Ellipse2D.Double(x - r * 0.6, y - r * 0.55, r * 0.7, r * 0.3));
    }

    /** A finger of tar splashed up: a column with a drop at its tip, lit on its left. */
    private static void spike(Graphics2D g2, double x, double y, double width, double height, double lean,
                              double alpha) {
        if (height <= 0.5) {
            return;
        }
        double tipX = x + lean * height;
        double tipY = y - height;
        g2.setColor(ParticleArt.faded(ParticleArt.TAR.shade(), alpha));
        g2.fill(column(x, y, tipX, tipY, width));
        g2.setColor(ParticleArt.faded(ParticleArt.TAR.body(), alpha));
        g2.fill(column(x - width * 0.3, y, tipX - width * 0.25, tipY, width * 0.55));
        ParticleArt.glob(g2, tipX, tipY, width * 1.25, alpha);
    }

    /** A column {@code width} wide at its foot, waisted, narrowing to its tip. */
    private static Shape column(double x, double y, double tipX, double tipY, double width) {
        Path2D.Double c = new Path2D.Double();
        c.moveTo(x - width, y);
        c.quadTo(x - width * 0.25, (y + tipY) / 2, tipX - width * 0.4, tipY);
        c.lineTo(tipX + width * 0.4, tipY);
        c.quadTo(x + width * 0.25, (y + tipY) / 2, x + width, y);
        c.closePath();
        return c;
    }

    // ---- cryo ------------------------------------------------------------------------------------------------------

    private static final int CRYO_SHARDS = 8;
    private static final int CRYO_GLINTS = 12;

    /**
     * A cryogenic burst: a cold white flash, a low bank of vapour that rolls out along the ground, spikes of ice that
     * jut up at once and melt away, and frost glinting in the air.
     */
    private static void cryo(Graphics2D g2, BlastDraw b) {
        double p = b.progress();
        double u = b.unit();
        double spread = Easing.outStrong(p / 0.5);
        double fade = 1 - Easing.inOut(0.5, 1, p);
        flash(g2, b.x(), b.y(), b.core() * 1.2, FROST_FLASH, p / 0.22);
        Bank vapour = new Bank(b, b.edge() * 0.72 * spread, u * 0.36 * (0.5 + 0.5 * spread)
                * (1 - 0.5 * Easing.inOut(0.55, 1, p)), VAPOUR, 1 - Easing.inOut(0.75, 1, p));
        ParticleArt.bank(g2, vapour, true);
        double jut = Easing.outStrong(p / 0.12) * (1 - Easing.inOut(0.7, 1, p));
        List<double[]> shards = new ArrayList<>();
        for (int i = 0; i < CRYO_SHARDS; i++) {
            double h = ParticleArt.hash(b.seed(), i);
            double angle = i * 2 * Math.PI / (CRYO_SHARDS - 1) + h;
            double out = i == 0 ? 0 : b.core() * (0.2 + 0.25 * h);
            shards.add(new double[] {b.x() + Math.cos(angle) * out, b.y() + Math.sin(angle) * out * 0.8, h,
                    i == 0 ? 0 : Math.cos(angle)});
        }
        shards.sort(Comparator.comparingDouble(s -> s[1]));
        for (double[] s : shards) {
            boolean middle = s[3] == 0 && s[0] == b.x();
            double height = u * (middle ? 0.85 : 0.4 + 0.3 * s[2]) * jut;
            ParticleArt.shard(g2, s[0], s[1], u * (middle ? 0.13 : 0.08), height, s[3] * 0.4, 1);
        }
        ParticleArt.bank(g2, vapour, false);
        for (int i = 0; i < CRYO_GLINTS; i++) {
            double h = ParticleArt.hash(b.seed(), 50 + i);
            double angle = ParticleArt.hash(b.seed(), 70 + i) * 2 * Math.PI;
            double out = b.edge() * 0.85 * h * spread;
            double twinkle = Math.max(0, Math.sin(p * 18 + i * 1.7));
            ParticleArt.glint(g2, b.x() + Math.cos(angle) * out,
                    b.y() + Math.sin(angle) * out - u * (0.2 + 0.5 * h) * p, u * 0.08 * twinkle, Color.WHITE, fade);
        }
    }

    /**
     * What a blast lays on the ground, under everything that stands: its scorch or glow, the shock ring running out
     * from it, what it splashed down.
     */
    static void ground(Graphics2D g2, BlastDraw b) {
        double p = b.progress();
        double u = b.unit();
        switch (b.look()) {
            case NORMAL -> {
                TowerLifeArt.glow(g2, b.x(), b.y(), b.core() * 0.8, ParticleArt.SCORCH,
                        0.5 * (1 - Easing.inOut(0.4, 1, p)));
                ParticleArt.ring(g2, b.x(), b.y(), b.core() * Easing.outStrong(p / 0.5), u * 0.05 * (1 - p),
                        ParticleArt.SHOCK, 0.6 * (1 - Easing.clamp01(p / 0.5)));
            }
            case HEAVY, SHRAPNEL -> heavyGround(g2, b);
            case CONCUSSION -> {
                double wave = Easing.clamp01((p - 0.1) / 0.55);
                if (wave < 1) {
                    ParticleArt.ring(g2, b.x(), b.y(), b.edge() * Easing.outStrong(wave), u * 0.14 * (1 - wave),
                            ParticleArt.SHOCK, 0.7 * (1 - wave));
                }
                heavyGround(g2, b);
            }
            case NAPALM -> TowerLifeArt.glow(g2, b.x(), b.y(), b.edge() * (0.5 + 0.5 * Easing.outStrong(p / 0.3)),
                    ParticleArt.ORANGE_FIRE, 0.5 * (1 - Easing.inOut(0.5, 1, p)));
            case TAR -> tarGround(g2, b);
            case CRYO -> {
                double spread = Easing.outStrong(p / 0.5);
                double fade = 1 - Easing.inOut(0.5, 1, p);
                TowerLifeArt.glow(g2, b.x(), b.y(), b.edge() * (0.4 + 0.7 * spread), VAPOUR, 0.4 * fade);
                ParticleArt.ring(g2, b.x(), b.y(), b.edge() * spread, u * 0.05, Color.WHITE, 0.6 * fade);
            }
            case NUKE -> NukeBlastArt.ground(g2, b);
        }
    }

    private static void heavyGround(Graphics2D g2, BlastDraw b) {
        double p = b.progress();
        TowerLifeArt.glow(g2, b.x(), b.y(), b.core() * 1.1, ParticleArt.SCORCH, 0.7 * (1 - Easing.inOut(0.5, 1, p)));
        ParticleArt.ring(g2, b.x(), b.y(), b.edge() * Easing.outStrong(p / 0.4), b.unit() * 0.08 * (1 - p),
                ParticleArt.SHOCK, 0.85 * (1 - Easing.clamp01(p / 0.4)));
    }

    /** How far out a tar shell's crown stands round the hole. */
    private static double tarRing(BlastDraw b) {
        return b.core() * (0.22 + 0.32 * Easing.outStrong(b.progress() / 0.4));
    }

    /** The tar pooled in the hole and the gobs that have come down round it. */
    private static void tarGround(Graphics2D g2, BlastDraw b) {
        double p = b.progress();
        double u = b.unit();
        double fade = 1 - Easing.inOut(0.7, 1, p);
        for (int i = 0; i < TAR_GLOBS; i++) {
            double h = ParticleArt.hash(b.seed(), 40 + i);
            double share = p * 2.4 / (0.8 + 0.4 * h);
            if (share >= 1) {
                double angle = ParticleArt.hash(b.seed(), 60 + i) * 2 * Math.PI;
                double[] at = thrown(b.x(), b.y(), angle, b.edge() * (0.5 + 0.45 * h), 0, 1);
                splat(g2, at[0], at[1], u * (0.08 + 0.05 * h), fade);
            }
        }
        splat(g2, b.x(), b.y(), tarRing(b) * 1.3, fade);
    }

    // ---- tails -----------------------------------------------------------------------------------------------------

    /** A shell's tail, head radius {@code radius}: {@link ShellTrailArt#trail}. */
    static void trail(Graphics2D g2, ShellTrail trail, double radius) {
        ShellTrailArt.trail(g2, trail, radius);
    }

    // ---- a nuke's flash --------------------------------------------------------------------------------------------

    /** A nuke's flash over the whole board: {@link NukeBlastArt#whiteOut}. */
    static void whiteOut(Graphics2D g2, BoardFlashDraw flash, List<EnemyDraw> enemies, int width, int height) {
        NukeBlastArt.whiteOut(g2, flash, enemies, width, height);
    }

}
