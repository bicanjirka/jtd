package td.ui.tower;

import td.ui.being.Being;
import td.ui.being.BeingPainter;
import td.ui.being.BeingPoint;
import td.ui.being.BeingSketch;
import td.ui.being.BeingStamps;
import td.ui.paint.Easing;
import td.ui.paint.EffectLooks;
import td.ui.paint.FlatShapes;
import td.ui.paint.SceneLight;
import td.ui.paint.Stamps;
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
import td.ui.render.TowerCue;
import td.ui.render.TowerPose;

import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.Stroke;
import java.awt.geom.Ellipse2D;
import java.awt.geom.Line2D;
import java.awt.geom.Path2D;
import java.util.List;

/**
 * A tower's moments on the tick clock, in the beings' hand: a brass casing tumbling from a rifle, steam off a nozzle, a
 * shell carried in the loader's arm into a mortar, a mortar's spit, the dust at its feet and the steam off its pump, a
 * frenzied turret's ember flecks. Each is a few kept {@link BeingStamps} placed by its draw's progress, so nothing is
 * kept between frames and nothing is filled live but a shadow and the loader's arm.
 */
final class TowerMomentArt {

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

    /** A carried shell rises out of its store over this share of its way, and sinks into the barrel over the last. */
    private static final double SHELL_RISES = 0.18;
    private static final double SHELL_SINKS = 0.22;
    /** How many steps of what shows of it are kept to its radius, how many of its size, and how far its picture reaches. */
    private static final double SHOWING_STEPS = 6;
    private static final double SIZE_STEPS_PER_CELL = 100;
    private static final double SHELL_REACH = 3.2;
    /** A carried shell rises this far (cells) above the higher of its two ends. */
    private static final double MORTAR_ARC_PEAK = 0.26;
    /** The loader's shoulder on the Strider's near flank, in cells round its ground centre over the footing. */
    private static final BeingPoint LOADER_SHOULDER = new BeingPoint(0.06, 0.2, 0.06);
    private static final double LOADER_ARM_CELLS = 0.045;
    /** How far up what shows of a shell the arm holds it. */
    private static final double ARM_GRIPS = 0.3;
    private static final Color LOADER_ARM = new Color(0x4a5060);

    private static final Beat FIRE_LEAPS = new Beat(-0.12, 0.12);
    private static final Beat FIRE_DROPS = new Beat(0.1, 0.42);
    private static final int WISPS = 3;
    private static final int WISP_STEPS = 14;
    private static final Color SHADOW = Color.BLACK;

    private static final int FRENZY_EMBERS = 5;
    private static final double FRENZY_EMBER_SECONDS = 0.9;
    private static final double FRENZY_EMBER_RISE = 0.7;

    private TowerMomentArt() {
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
     * A shell that rises out of the crate, or out of Quick Load's case, and is swung in the loader's arm on a smooth arc
     * to the turned mouth, where it sinks in as far as the barrel then holds it; it grows on the way to the size of the
     * barrel it goes into. The arm reaches out for it and draws back as it sinks. A volley's shells go in back to front, so the one fired first goes in last,
     * each in the later half of its turn, once the volley before it is out.
     */
    static void shellCarry(Graphics2D g2, ShellCarryDraw carry, int scale, SceneLight light) {
        TowerPose pose = carry.pose();
        MortarBattery battery = MortarBattery.of(pose);
        List<LoadedShell> load = pose.load();
        double reload = pose.reload();
        boolean volley = battery != MortarBattery.SINGLE;
        double length = volley ? MortarPump.VOLLEY_SHARE - MortarPump.VOLLEY_LIFT : 2 * MortarPump.VOLLEY_SHARE;
        int slot = volley ? (int) Math.floor(reload / MortarPump.VOLLEY_SHARE) : 0;
        double from = volley ? slot * MortarPump.VOLLEY_SHARE + MortarPump.VOLLEY_LIFT : MortarPump.VOLLEY_SHARE;
        if (slot >= load.size() || reload < from || reload >= from + length) {
            return;
        }
        LoadedShell kind = load.get(load.size() - 1 - slot);
        int tier = carry.tier();
        double way = (reload - from) / length;
        double s = Easing.inOut(Math.clamp((way - SHELL_RISES) / (1 - SHELL_RISES - SHELL_SINKS), 0.0, 1.0));
        double risen = Math.min(1, way / SHELL_RISES);
        double above = Math.min(1, (1 - way) / SHELL_SINKS);
        MortarBody.Store store = MortarBody.storeOf(tier, pose, kind);
        BeingPoint a = store.at();
        double hidden = risen < 1 ? store.standing() ? 0 : (1 - risen) * MortarShells.WHOLE
                : (1 - above) * (MortarShells.WHOLE - MortarShells.leftShowing(kind));
        double showing = MortarShells.WHOLE - hidden;
        List<MortarBattery.Barrel> barrels = battery.barrels(MortarStrider.of(tier, pose.has(TowerCue.LONG_BARREL)));
        MortarBattery.Barrel barrel = barrels.get(Math.min(slot, barrels.size() - 1));
        BeingPoint mouth = barrel.mouth();
        double cos = Math.cos(carry.headingRadians());
        double sin = Math.sin(carry.headingRadians());
        double endX = mouth.x() * cos - mouth.y() * sin;
        double endY = mouth.x() * sin + mouth.y() * cos;
        double endZ = mouth.z();
        double x = a.x() + (endX - a.x()) * s;
        double y = a.y() + (endY - a.y()) * s;
        double peak = Math.max(a.z(), endZ) + MORTAR_ARC_PEAK;
        double z = (1 - s) * (1 - s) * a.z() + 2 * (1 - s) * s * (2 * peak - (a.z() + endZ) / 2) + s * s * endZ;
        double held = barrel.wide() * MortarWorks.SHELL_TOP * MortarShells.wideOf(kind);
        double round = MortarShells.WIDE + (held - MortarShells.WIDE) * s;
        double radius = round * scale;
        double floor = WorkFooting.top(tier);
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
        double reach = Math.min(risen, above);
        double shoulderX = cx + LOADER_SHOULDER.x() * scale;
        double shoulderY = cy + (LOADER_SHOULDER.y() - TowerAnchors.LIFT * (floor + LOADER_SHOULDER.z())) * scale;
        double gripY = shellY - TowerAnchors.LIFT * ARM_GRIPS * showing * radius;
        g2.draw(new Line2D.Double(shoulderX, shoulderY, shoulderX + (shellX - shoulderX) * reach,
                shoulderY + (gripY - shoulderY) * reach));
        g2.setStroke(stroke);
        int showingSteps = (int) Math.round(showing * SHOWING_STEPS);
        if (showingSteps > 0) {
            ShellLook look = new ShellLook(new CarriedShell(kind, (int) Math.round(round * SIZE_STEPS_PER_CELL),
                    showingSteps), scale, light);
            Stamps.paint(g2, look, shellX, shellY, SHELL_REACH * radius + 1, look::paint);
        }
    }

    /** A carried shell, its size and how much of it shows each in steps. */
    private record CarriedShell(LoadedShell kind, int size, int showing) {

        Being being() {
            BeingSketch shell = new BeingSketch();
            MortarShells.standing(shell, this.kind, 0, 0, 0, this.size / SIZE_STEPS_PER_CELL,
                    this.showing / SHOWING_STEPS);
            return WorkFooting.finished(shell);
        }
    }

    /** The picture a carried shell is kept as. */
    private record ShellLook(CarriedShell shell, int scale, SceneLight light) {

        void paint(Graphics2D g) {
            BeingPainter.paint(g, this.shell.being(), 0, this.scale, this.light, 0);
        }
    }

    /**
     * A mortar's spit, all of it at its mouth so the shell leaves it alone, drawn for a plain barrel and as much larger
     * or smaller as its own: a crown of fire that leaps and drops back, and a few wisps of smoke that roll out round the mouth and thin to nothing.
     */
    static void muzzleBlast(Graphics2D g2, MuzzleBlastDraw blast, int scale) {
        double f = blast.progress();
        if (f < 0 || f >= 1) {
            return;
        }
        int kind = Math.floorMod(Float.hashCode(blast.x()) + Float.hashCode(blast.y()) * 3, 11);
        BlastPen.round(g2, blast.x(), blast.y(), scale * blast.wide() / MortarStrider.PLAIN_BARREL, pen -> {
            collar(pen, f, blast.wind(), kind, 0.018, 1, EffectLook.MUZZLE_SMOKE_DARK);
            collar(pen, f, blast.wind(), kind, -0.01, 0.62, EffectLook.MUZZLE_SMOKE);
            double fire = FIRE_LEAPS.thrown(f) * FIRE_DROPS.left(f);
            pen.glow(0, -0.1, 0.36 * fire, EffectLook.BLAST_FIRE_HOT, 0.4);
            if (fire > 0) {
                FlatPieces.flame(pen, 0, 0.02, 0.15 * Math.sqrt(fire), 0.42 * fire, 0, f * 9 + kind, 0.6);
            }
        });
    }

    /**
     * One tone of the smoke at a mouth: wisps of uneven length lying round it, open between them, each rolling
     * outward and carried off by the wind as it thins to nothing, {@code thick} of their whole thickness.
     */
    private static void collar(BlastPen pen, double f, float wind, int kind, double down, double thick, EffectLook tone) {
        Path2D.Double wisps = new Path2D.Double(Path2D.WIND_NON_ZERO);
        for (int i = 0; i < WISPS; i++) {
            double late = 0.12 * TowerLifeArt.hash(kind, i + 20);
            double g = Math.clamp((f - late) / (0.7 + 0.3 * TowerLifeArt.hash(kind, i + 40)), 0, 1);
            double out = 0.15 + 0.13 * Easing.out(g);
            double from = 2 * Math.PI * (i + 0.5 * TowerLifeArt.hash(kind, i)) / WISPS;
            double span = (0.9 + 0.8 * TowerLifeArt.hash(kind, i + 60)) * (1 - 0.75 * g);
            double full = 0.13 * thick * (0.6 + 0.6 * TowerLifeArt.hash(kind, i + 80)) * Easing.out(g * 5) * Math.pow(1 - g, 0.8);
            double x = (wind * 0.12 + 0.03) * g;
            double y = down - 0.05 * g;
            for (int step = 0; step <= WISP_STEPS * 2; step++) {
                int at = step <= WISP_STEPS ? step : WISP_STEPS * 2 - step;
                double u = (double) at / WISP_STEPS;
                double swell = full * Math.sqrt(Math.sin(Math.PI * u)) * (1 - 0.45 * u) * (0.7 + 0.45 * Math.abs(Math.sin(2.5 * Math.PI * u + 0.4)));
                double r = out + (step <= WISP_STEPS ? swell : -swell * 0.5);
                double angle = from + span * u;
                if (step == 0) {
                    wisps.moveTo(x + Math.cos(angle) * r, y + Math.sin(angle) * r * 0.5);
                } else {
                    wisps.lineTo(x + Math.cos(angle) * r, y + Math.sin(angle) * r * 0.5);
                }
            }
            wisps.closePath();
        }
        pen.fill(wisps, tone, 1);
    }

    /**
     * Dust kicked up at every foot of a Strider that shows before it as it slams down, spreading outward and
     * settling.
     */
    static void footDust(Graphics2D g2, FootDustDraw dust, int scale) {
        double age = dust.progress();
        if (age < 0 || age >= 1) {
            return;
        }
        for (int i = 0; i < MortarBody.FEET; i++) {
            BeingPoint foot = MortarBody.footAt(dust.tier(), i);
            if (foot.y() < 0) {
                continue;
            }
            double bearing = MortarBody.bearing(i);
            double x = foot.x() + Math.cos(bearing) * 0.06 * age + dust.wind() * 0.05 * age;
            double y = foot.y() + Math.sin(bearing) * 0.05 * age - TowerAnchors.LIFT * foot.z();
            double wide = (0.05 + 0.09 * Easing.out(age)) * Math.sqrt(1 - age);
            int kind = i;
            BlastPen.round(g2, dust.centerX() + x * scale, dust.centerY() + y * scale, scale, pen ->
                    pen.fill(BlastShapes.heap(wide * 0.8, wide * 0.25, 0.4, 6, age * 2, kind), EffectLook.TOWER_DUST, 1));
        }
    }

    /**
     * One puff of steam hissing up and away east from the foot of a pump: a thin blade that shoots out and is gone
     * after its tip.
     */
    static void pumpSteam(Graphics2D g2, PumpSteamDraw steam, int scale) {
        double age = steam.progress();
        if (age < 0 || age >= 1) {
            return;
        }
        double out = Easing.out(age);
        double back = Easing.inOut(0.2, 1, age);
        double east = 0.24 + 0.08 * steam.wind();
        BlastPen.round(g2, steam.x(), steam.y(), scale, pen -> pen.fill(FlatShapes.sliver(east * 0.85 * back, -0.14 * back, east * out, -0.17 * out,
                0.05 * (1 - age)), EffectLook.STEAM, 1));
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
