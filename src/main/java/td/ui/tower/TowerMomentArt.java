package td.ui.tower;

import td.tower.Tower;
import td.ui.being.BeingPoint;
import td.ui.being.BeingStamps;
import td.ui.paint.Easing;
import td.ui.paint.EffectLooks;
import td.ui.paint.MomentLength;
import td.ui.paint.SceneLight;
import td.ui.paint.Wind;
import td.ui.render.CasingDraw;
import td.ui.render.EffectLook;
import td.ui.render.EmbersDraw;
import td.ui.render.FootDustDraw;
import td.ui.render.LoadedShell;
import td.ui.render.MuzzleBlastDraw;
import td.ui.render.PumpSteamDraw;
import td.ui.render.ShellCarryDraw;
import td.ui.render.StandingMotif;
import td.ui.render.SteamDraw;

import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.Stroke;
import java.awt.geom.Ellipse2D;
import java.awt.geom.Line2D;

/**
 * A tower's moments on the tick clock, in the beings' hand: a brass casing tumbling from a rifle, steam off a nozzle, a
 * shell carried in the loader's arm into a mortar, a mortar's spit, the dust at its feet and the steam off its pump, a
 * frenzied turret's ember flecks. Each is a few kept {@link BeingStamps} placed by its draw's progress, so nothing is
 * kept between frames and nothing is filled live but a shadow and the loader's arm.
 */
final class TowerMomentArt {

    /** A spent cartridge flies for this long, and steam is let off for this long once a reload starts. */
    static final MomentLength CASING_LENGTH = MomentLength.SHORT;
    static final MomentLength STEAM_LENGTH = MomentLength.LONG;
    /**
     * A mortar's moments, in ticks: the smoke off its mouth after a shot (the flash shows on the first of them), the
     * dust at its feet from the slam, and a puff of steam off its pump.
     */
    static final int MUZZLE_SMOKE_TICKS = MomentLength.SHORT.ticks();
    static final int FOOT_DUST_TICKS = MomentLength.BLINK.ticks();
    static final int PUMP_STEAM_TICKS = MomentLength.BLINK.ticks();

    private static final int LAST_TONE = EffectLooks.TONE_STEPS - 1;
    /** How far a full gust carries what drifts over its life, in cells. */
    private static final double WIND_DRIFT = 0.25;

    /** The casing flies this share of its moment, then lies still, fading over the last share. */
    private static final double CASING_FLIGHT = 0.6;
    private static final double CASING_FADE = 0.2;
    private static final double CASING_OUT = 0.3;
    private static final double CASING_AHEAD = 0.8;
    private static final double CASING_HOP = 0.22;
    private static final float CASING_LENGTH_CELLS = 0.12f;
    private static final int CASING_TURNS = 3;

    private static final int STEAM_PUFFS = 5;

    /** A carried shell rises this far (cells) above the higher of its two ends. */
    private static final double MORTAR_ARC_PEAK = 0.26;
    /** A volley's shells each fly a quarter of the reload, a single load its middle half. */
    private static final double VOLLEY_SHARE = 0.25;
    /** The loader's shoulder on the Strider's near flank, in cells round its ground centre over the footing. */
    private static final BeingPoint LOADER_SHOULDER = new BeingPoint(0.2, 0.14, 0.2);
    private static final double LOADER_ARM_CELLS = 0.025;
    private static final Color LOADER_ARM = new Color(0x5a5048);

    private static final int MUZZLE_PUFFS = 3;
    private static final Color SHADOW = Color.BLACK;

    private static final int FRENZY_EMBERS = 5;
    private static final double FRENZY_EMBER_SECONDS = 0.9;
    private static final double FRENZY_EMBER_RISE = 0.7;

    private TowerMomentArt() {
    }

    /** The one gust's lean over {@code tower}, which its smoke, steam, embers and dust drift with. */
    static float windOver(Tower tower, int scale, double seconds) {
        return Wind.at(tower.getX() / (float) scale, tower.getY() / (float) scale, seconds);
    }

    /** Kicked out ahead and to the rifle's right, tumbling up and over, lying a moment where it lands, gone. */
    static void casing(Graphics2D g2, CasingDraw casing, int scale, SceneLight light) {
        double progress = casing.progress();
        if (progress < 0 || progress >= 1) {
            return;
        }
        double heading = casing.headingRadians();
        double side = heading + Math.PI / 2;
        double flown = Math.min(1, progress / CASING_FLIGHT);
        double out = CASING_OUT * Easing.out(flown);
        double ahead = CASING_AHEAD * flown;
        double high = casing.breechCells() * (1 - flown) + CASING_HOP * Math.sin(Math.PI * flown);
        float x = (float) (casing.centerX() + (Math.cos(side) * out + Math.cos(heading) * ahead) * scale);
        float groundY = (float) (casing.centerY() + (Math.sin(side) * out + Math.sin(heading) * ahead) * scale);
        float alpha = (float) Math.min(1, (1 - progress) / CASING_FADE);
        g2.setColor(TowerLifeArt.faded(SHADOW, 0.3 * alpha));
        g2.fill(new Ellipse2D.Double(x - scale * 0.03, groundY - scale * 0.012, scale * 0.06, scale * 0.024));
        int pose = flown < 1 ? (int) (flown * CASING_TURNS * BeingStamps.POSES) % BeingStamps.POSES : 0;
        BeingStamps.paint(g2, StandingMotif.SLIVER, EffectLook.CASING_BRASS, 0, x,
                (float) (groundY - TowerAnchors.LIFT * high * scale), CASING_LENGTH_CELLS, scale, light, alpha, pose);
    }

    /** Puffs that leave one after another, rise, drift, swell, grey and thin out. */
    static void steam(Graphics2D g2, SteamDraw steam, int scale, SceneLight light) {
        double progress = steam.progress();
        if (progress < 0 || progress >= 1) {
            return;
        }
        for (int i = 0; i < STEAM_PUFFS; i++) {
            double age = (progress - i * 0.11) / 0.55;
            if (age <= 0 || age >= 1) {
                continue;
            }
            double px = steam.x() + scale * (0.035 * Math.sin(i * 2.4 + age * 3)
                    + (TowerLifeArt.hash(steam.seed(), i) - 0.5) * 0.06);
            double py = steam.y() - scale * (0.03 + 0.30 * age);
            puff(g2, EffectLook.STEAM, age, px, py, 0.04 + 0.06 * age, scale, light,
                    0.7 * (1 - age) * Math.min(1, age * 6), i, steam.wind());
        }
    }

    /**
     * A shell lifted off its kind's place on the rack, or out of the hopper, and swung in the loader's arm on a smooth
     * arc into the turned mouth, its small shadow running under it. A volley's shells go in back to front, so the one
     * fired first goes in last.
     */
    static void shellCarry(Graphics2D g2, ShellCarryDraw carry, int scale) {
        double reload = carry.reload();
        boolean volley = carry.volley();
        double length = volley ? VOLLEY_SHARE : 2 * VOLLEY_SHARE;
        double from = volley ? Math.floor(reload / VOLLEY_SHARE) * VOLLEY_SHARE : VOLLEY_SHARE;
        int slot = (int) Math.floor(reload / VOLLEY_SHARE);
        if (carry.load().isEmpty() || reload < from || reload >= from + length
                || (volley && slot >= carry.load().size())) {
            return;
        }
        LoadedShell kind = volley ? carry.load().get(carry.load().size() - 1 - slot) : carry.load().getFirst();
        int tier = carry.tier();
        double s = Easing.inOut((reload - from) / length);
        BeingPoint a = carry.quickLoads() ? MortarWorks.hopperAt(tier)
                : MortarWorks.rackAt(tier, Math.max(0, carry.stock().indexOf(kind)), carry.stock().size());
        double reach = MortarWorks.mouthReach(tier, carry.longBarrel());
        double endX = Math.cos(carry.headingRadians()) * reach;
        double endY = Math.sin(carry.headingRadians()) * reach;
        double endZ = MortarWorks.mouthHeight(tier, carry.longBarrel()) + MortarWorks.RACK_SHELL * 0.4;
        double x = a.x() + (endX - a.x()) * s;
        double y = a.y() + (endY - a.y()) * s;
        double peak = Math.max(a.z(), endZ) + MORTAR_ARC_PEAK;
        double z = (1 - s) * (1 - s) * a.z() + 2 * (1 - s) * s * (2 * peak - (a.z() + endZ) / 2) + s * s * endZ;
        double radius = MortarWorks.RACK_SHELL * scale;
        double floor = MortarWorks.floor(tier);
        double cx = carry.centerX();
        double cy = carry.centerY();
        g2.setColor(TowerLifeArt.faded(SHADOW, 0.30 * (1 - 0.5 * Math.sin(Math.PI * s))));
        g2.fill(new Ellipse2D.Double(cx + x * scale - radius,
                cy + (y - TowerAnchors.LIFT * floor) * scale - radius * 0.45, radius * 2, radius * 0.9));
        float shellX = (float) (cx + x * scale);
        float shellY = (float) (cy + (y - TowerAnchors.LIFT * z) * scale);
        Stroke stroke = g2.getStroke();
        g2.setStroke(new BasicStroke((float) (LOADER_ARM_CELLS * scale), BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
        g2.setColor(LOADER_ARM);
        g2.draw(new Line2D.Double(cx + LOADER_SHOULDER.x() * scale,
                cy + (LOADER_SHOULDER.y() - TowerAnchors.LIFT * (floor + LOADER_SHOULDER.z())) * scale, shellX, shellY));
        g2.setStroke(stroke);
        TowerSprites.paintShell(g2, kind, shellX, shellY, (float) radius);
    }

    /**
     * A mortar's spit: a warm flash over the mouth on the shot's first tick, then three puffs of smoke leaving it, fresh,
     * rising and thinning.
     */
    static void muzzleBlast(Graphics2D g2, MuzzleBlastDraw blast, int scale, SceneLight light) {
        double age = blast.progress();
        if (age < 0 || age >= 1) {
            return;
        }
        float x = blast.x();
        float y = blast.y();
        double lift = TowerAnchors.LIFT * scale;
        if (age < 1.0 / MUZZLE_SMOKE_TICKS) {
            BeingStamps.paint(g2, StandingMotif.FLASH, EffectLook.EMBER, 0, x, (float) (y - lift * 0.04), 0.12f,
                    scale, light, 0.95f);
        }
        for (int i = 0; i < MUZZLE_PUFFS; i++) {
            double own = Math.clamp(age * (1 + 0.25 * i) - 0.08 * i, 0, 1);
            if (own <= 0 || own >= 1) {
                continue;
            }
            double px = x + scale * (0.04 * (i - 1) + 0.05 * own * (i - 1));
            double py = y - lift * (0.03 * i + 0.45 * Math.sqrt(own));
            puff(g2, EffectLook.SMOKE, own, px, py, 0.05 + 0.035 * i + 0.05 * own, scale, light,
                    0.8 * (1 - own) * Math.min(1, own * 8), i, blast.wind());
        }
    }

    /** Dust kicked up at every foot of a Strider as it slams down, spreading outward and settling. */
    static void footDust(Graphics2D g2, FootDustDraw dust, int scale, SceneLight light) {
        double age = dust.progress();
        if (age < 0 || age >= 1) {
            return;
        }
        for (int i = 0; i < MortarWorks.FEET; i++) {
            BeingPoint foot = MortarWorks.footAt(dust.tier(), i);
            double bearing = MortarWorks.footBearing(i);
            double x = foot.x() + Math.cos(bearing) * 0.06 * age;
            double y = foot.y() + Math.sin(bearing) * 0.05 * age - TowerAnchors.LIFT * foot.z();
            puff(g2, EffectLook.TOWER_DUST, age, dust.centerX() + x * scale, dust.centerY() + y * scale,
                    0.04 + 0.05 * age, scale, light, 0.7 * (1 - age), i, dust.wind());
        }
    }

    /** One puff of steam drifting up and away east from the foot of a pump, swelling, greying and fading. */
    static void pumpSteam(Graphics2D g2, PumpSteamDraw steam, int scale, SceneLight light) {
        double age = steam.progress();
        if (age < 0 || age >= 1) {
            return;
        }
        puff(g2, EffectLook.STEAM, age, steam.x() + scale * (0.03 + 0.04 * age),
                steam.y() - scale * TowerAnchors.LIFT * (0.03 + 0.12 * age), 0.04 + 0.04 * age, scale, light,
                0.8 * (1 - age), 0, steam.wind());
    }

    /** A few ember flecks that leave the turret one after another, rise, cool and go out. */
    static void embers(Graphics2D g2, EmbersDraw embers, int scale, SceneLight light) {
        int seed = embers.seed();
        for (int i = 0; i < FRENZY_EMBERS; i++) {
            double t = embers.seconds() / FRENZY_EMBER_SECONDS + (double) i / FRENZY_EMBERS
                    + TowerLifeArt.hash(seed, i) * 0.3;
            long life = (long) Math.floor(t);
            double age = t - life;
            double bearing = TowerLifeArt.hash(life * 13 + i, seed) * 2 * Math.PI;
            double out = scale * 0.16 * (0.4 + 0.6 * TowerLifeArt.hash(life * 7 + i, seed + 3L));
            double px = embers.x() + Math.cos(bearing) * out + Math.sin(age * 7 + i) * scale * 0.025
                    + embers.wind() * WIND_DRIFT * age * scale;
            double py = embers.y() + Math.sin(bearing) * out * 0.5
                    - TowerAnchors.LIFT * FRENZY_EMBER_RISE * age * scale;
            float alpha = (float) (Math.min(1, age * 5) * (1 - age));
            BeingStamps.paint(g2, StandingMotif.BEAD, EffectLook.EMBER, (int) Math.round(age * LAST_TONE),
                    (float) px, (float) py, (float) (0.028 * (1 - 0.4 * age)), scale, light, alpha);
        }
    }

    /** A painted puff {@code age} through its life: its tone walks the ramp as it ages, and it drifts with {@code wind}. */
    private static void puff(Graphics2D g2, EffectLook tone, double age, double x, double y, double sizeCells, int scale,
                             SceneLight light, double alpha, int pose, float wind) {
        BeingStamps.paint(g2, StandingMotif.PUFF, tone, (int) Math.round(age * LAST_TONE),
                (float) (x + wind * WIND_DRIFT * age * scale), (float) y,
                (float) sizeCells, scale, light, (float) alpha, pose % 2);
    }
}
