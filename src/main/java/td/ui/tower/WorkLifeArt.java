package td.ui.tower;

import td.ui.being.Being;
import td.ui.being.BeingPainter;
import td.ui.being.BeingPart;
import td.ui.being.BeingSketch;
import td.ui.being.BeingStamps;
import td.ui.being.Placement;
import td.ui.paint.ColorAlpha;
import td.ui.paint.RoleColors;
import td.ui.paint.SceneLight;
import td.ui.render.EffectLook;
import td.ui.render.Palette;
import td.ui.render.StandingMotif;
import td.ui.render.TowerLife;
import td.ui.render.TowerPose;
import td.ui.render.TowerSpriteDraw;

import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.geom.Ellipse2D;
import java.util.ArrayList;
import java.util.List;

/**
 * The life a work shows round its kept pictures, all of it stamps: its lamps breathing awake and low asleep, brighter as
 * it gathers and on its act's beat, guttering while it is jammed; the dust of a tower placed or a tier bought; the glint
 * over the part a node changed; a shot's flash at the muzzle.
 */
final class WorkLifeArt {

    private static final double LIFT = TowerAnchors.LIFT;
    /**
     * A lamp asleep, at its lowest step that still shows; how bright it is awake, how far it breathes awake, and Tier
     * IV's brighter lamp.
     */
    private static final double LAMP_ASLEEP = 1.0 / (LampArt.STRENGTH_STEPS - 1);
    private static final double LAMP_AWAKE = 0.4;
    private static final double LAMP_BREATH = 0.06;
    private static final double LAMP_BREATH_RATE = 2.1;
    private static final double LAMP_GREAT = 0.15;
    /** Over the last part of its reload an awake work gathers: its lamp brightens by up to this much. */
    private static final double GATHER_FROM = 0.75;
    private static final double GATHER = 0.3;
    private static final double ACT = 0.3;
    /** On its act's beat a lamp burns this far toward white. */
    private static final double ACT_WHITE = 0.75;
    private static final double RISE_FLARE = 0.5;
    /** A tier open and not bought beats the lamp twice, slowly, once a cycle of this many seconds. */
    private static final double OPEN_CYCLE_SECONDS = 4;
    private static final double OPEN_BEAT_SECONDS = 0.6;
    private static final double OPEN_SECOND_BEAT_AT = 0.8;
    private static final double OPEN_BEAT = 0.25;
    /** How strong the same beat is on a lamp that is dark between. */
    private static final double CALL = 0.75;
    /** A jammed lamp burns this much lower, short of out; now and then it flares back up by this share of its loss. */
    private static final double GUTTER = 0.7;
    private static final double GUTTER_FLARE = 0.7;
    private static final double GUTTER_CYCLE_SECONDS = 2.9;
    private static final double GUTTER_FLARE_SECONDS = 0.45;
    private static final float BLINDED_DRAIN = 0.6f;
    /** Dust puffs round a work landing on its cell or into a tier, spreading from its footprint out by this share. */
    private static final int PUFFS = 5;
    private static final double PUFF_SPREAD = 0.6;
    private static final float PUFF_CELLS = 0.12f;
    private static final float PUFF_ALPHA = 0.55f;
    private static final double PUFF_SQUASH = 0.55;
    /** The light that runs once round the ring in the footing as Tier IV opens, and the trail it draws behind it. */
    private static final double RING_REACH = 0.14;
    private static final Color RING = WorkFooting.GOLD;
    private static final int RING_TRAIL = 3;
    private static final double RING_TRAIL_STEP = 0.35;
    /** A node's glint: a star this wide, running over the part from one end to the other. */
    private static final double GLINT_REACH = 0.16;
    private static final double GLINT_STRENGTH = 0.9;
    private static final float FLASH_CELLS = 0.1f;
    /** A tower a Beacon lights wears a warm rim on its lamp, this far out and this strong; brighter as it answers. */
    private static final Color LIT_RIM = new Color(0xffd890);
    private static final double LIT_RIM_REACH = 0.17;
    private static final double LIT_RIM_STRENGTH = 0.8;
    private static final double ANSWER_REACH = 0.32;
    /** The gold glint over a light's apprentice: how far it stands over the top, its size, how it twinkles. */
    private static final Color TAUGHT = WorkFooting.GOLD;
    private static final double TAUGHT_ABOVE = 0.3;
    private static final double TAUGHT_REACH = 0.15;
    private static final double TAUGHT_LOW = 0.7;
    private static final double TAUGHT_RATE = 2.6;
    /** The faint ring of a sheltering light on the footing, a share of the footing's reach and as strong as this. */
    private static final Color SANCTUARY = new Color(0xfff0c8);
    private static final double SANCTUARY_SHARE = 1.12;
    private static final float SANCTUARY_ALPHA = 0.55f;
    private static final double SANCTUARY_HALO = 0.05;
    private static final double SANCTUARY_LINE = 0.016;
    /** The ring lies on the ground as the shadow does, seen from the south: as flat as the shadow is. */
    static final double SANCTUARY_SQUASH = 0.55;

    private WorkLifeArt() {
    }

    /** How much the part a node changed swells now: once, over its moment. */
    static float glintSwell(TowerLife life) {
        return life.glint() < 1f ? (float) Math.sin(Math.PI * life.glint()) : 0f;
    }

    /** {@code lamps} of {@code tower}'s work, a head's where {@code head} places it. */
    static void lamps(Graphics2D g2, TowerSpriteDraw tower, Work work, List<Lamp> lamps, Placement head, int scale) {
        double breathing = glow(tower);
        double held = WorkPose.stanceOf(tower) == WorkPose.Stance.ASLEEP ? asleepGlow(tower.tier()) : 0;
        double steady = tower.life().wake() * guttered(tower, 1);
        double calling = CALL * openBeat(tower);
        double heading = tower.headingRadians();
        double cos = Math.cos(heading);
        double sin = Math.sin(heading);
        for (int i = 0; i < lamps.size(); i++) {
            Lamp lamp = lamps.get(i);
            boolean glows = lamp.flame() == Lamp.Flame.GLOW;
            double strength = switch (lamp.flame()) {
                case GLOW -> breathing - (work.lamps().contains(lamp) ? held : 0);
                case STEADY -> steady;
                case CALL -> calling;
            };
            LampArt.glow(g2, glows && tower.pose().flash() ? whitened(lamp.color()) : lamp.color(),
                    lampX(tower, lamp, head, cos, sin, scale),
                    lampY(tower, lamp, head, cos, sin, scale), lamp.radius(), scale, strength);
        }
        TowerLife life = tower.life();
        if (life.lit()) {
            lit(g2, tower, work, lamps, head, scale);
        }
        if (life.taught()) {
            double twinkle = TAUGHT_LOW + (1 - TAUGHT_LOW) * Math.abs(Math.sin(tower.lifeSeconds() * TAUGHT_RATE));
            LampArt.star(g2, TAUGHT, tower.centerX(),
                    (float) (tower.centerY() - LIFT * (work.anchors().top() + TAUGHT_ABOVE) * scale), TAUGHT_REACH, scale,
                    twinkle);
        }
    }

    /** {@code colour} burnt toward white on an act's beat, as strong as it was. */
    private static Color whitened(Color colour) {
        Color white = BeingPainter.mix(colour, Color.WHITE, ACT_WHITE);
        return new Color(white.getRed(), white.getGreen(), white.getBlue(), colour.getAlpha());
    }

    /** How far out the ring a sheltering light lays round a footing {@code footprint} cells wide reaches, in cells. */
    static double sanctuaryReach(double footprint) {
        return footprint * SANCTUARY_SHARE + SANCTUARY_HALO;
    }

    /**
     * The ring a sheltering light lays on the ground round a footing {@code footprint} cells wide, in a picture at the
     * footing's centre: a hairline over a faint halo.
     */
    static void sanctuary(Graphics2D g, double footprint, int scale) {
        double r = footprint * SANCTUARY_SHARE * scale;
        Ellipse2D.Double ring = new Ellipse2D.Double(-r, -r * SANCTUARY_SQUASH, 2 * r, 2 * r * SANCTUARY_SQUASH);
        g.setStroke(new BasicStroke((float) (SANCTUARY_HALO * scale)));
        g.setColor(ColorAlpha.withAlpha(SANCTUARY, Math.round(255 * SANCTUARY_ALPHA * 0.25f)));
        g.draw(ring);
        g.setStroke(new BasicStroke((float) Math.max(1.0, SANCTUARY_LINE * scale)));
        g.setColor(ColorAlpha.withAlpha(SANCTUARY, Math.round(255 * SANCTUARY_ALPHA)));
        g.draw(ring);
    }

    private static float lampX(TowerSpriteDraw tower, Lamp lamp, Placement head, double cos, double sin, int scale) {
        return lamp.onHead() ? (float) (tower.centerX() + head.slideX() + (lamp.x() * cos - lamp.y() * sin) * scale)
                : (float) (tower.centerX() + lamp.x() * scale);
    }

    private static float lampY(TowerSpriteDraw tower, Lamp lamp, Placement head, double cos, double sin, int scale) {
        return lamp.onHead()
                ? (float) (tower.centerY() + head.slideY() + (lamp.x() * sin + lamp.y() * cos
                        - LIFT * lamp.z() * head.scaleY()) * scale)
                : (float) (tower.centerY() + (lamp.y() - LIFT * lamp.z()) * scale);
    }

    /**
     * The warm rim on the lamp of a tower a Beacon lights, at all times, on its first lamp (or its muzzle where that lamp
     * only calls), or else its top; as the tower answers a pulse, the rim brightens and the lamp blinks once.
     */
    private static void lit(Graphics2D g2, TowerSpriteDraw tower, Work work, List<Lamp> lamps, Placement head,
                            int scale) {
        float x;
        float y;
        double heading = tower.headingRadians();
        if (lamps.isEmpty()) {
            x = tower.centerX();
            y = (float) (tower.centerY() - LIFT * work.anchors().top() * scale);
        } else {
            WorkAnchors anchors = work.anchors();
            Lamp lamp = lamps.getFirst().flame() == Lamp.Flame.CALL
                    ? Lamp.glow(anchors.muzzle(), 0, anchors.muzzleHeight(), LIT_RIM_REACH, LIT_RIM).carried()
                    : lamps.getFirst();
            x = lampX(tower, lamp, head, Math.cos(heading), Math.sin(heading), scale);
            y = lampY(tower, lamp, head, Math.cos(heading), Math.sin(heading), scale);
        }
        float answer = tower.life().answer();
        double blink = answer < 1f ? Math.sin(Math.PI * answer) : 0;
        LampArt.rim(g2, LIT_RIM, x, y, LIT_RIM_REACH, scale, LIT_RIM_STRENGTH + (1 - LIT_RIM_STRENGTH) * blink);
        if (blink > 0) {
            LampArt.glow(g2, LIT_RIM, x, y, ANSWER_REACH, scale, blink);
        }
    }

    /** The moments round the work: dust as it lands, the Tier IV ring, a node's glint and a shot's flash. */
    static void moments(Graphics2D g2, TowerSpriteDraw tower, Work work, Placement head, int scale, SceneLight light) {
        float landing = Math.min(tower.buildProgress(), tower.riseProgress());
        if (landing < 1f) {
            dust(g2, tower, work, landing, scale, light);
            if (tower.riseProgress() < 1f && tower.tier() == WorkPose.TIERS - 1) {
                ringRound(g2, tower, scale);
            }
        }
        TowerLife life = tower.life();
        if (life.glint() < 1f) {
            glint(g2, tower, work, head, life, scale);
        }
        TowerPose pose = tower.pose();
        if (pose.flash() && work.anchors().muzzle() > 0) {
            double heading = tower.headingRadians();
            double along = work.anchors().muzzle();
            BeingStamps.paint(g2, StandingMotif.FLASH, EffectLook.LIGHT_HIGH, 0,
                    (float) (tower.centerX() + head.slideX() + Math.cos(heading) * along * scale),
                    (float) (tower.centerY() + head.slideY() + (Math.sin(heading) * along
                            - LIFT * work.anchors().muzzleHeight()) * scale), FLASH_CELLS, scale, light,
                    Math.clamp(pose.recoil(), 0f, 1f));
        }
    }

    /**
     * {@code work} asleep at {@code tier} with its breathing lamps' low glow painted into its pictures, so a sleeping
     * tower places no stamp for it; each glow as strong as the stamp it stands for.
     */
    static Work glowingAsleep(Work work, int tier) {
        BeingSketch body = new BeingSketch();
        BeingSketch head = new BeingSketch();
        double strength = asleepGlow(tier);
        for (Lamp lamp : work.lamps()) {
            if (lamp.flame() == Lamp.Flame.GLOW) {
                double steps = LampArt.STRENGTH_STEPS - 1;
                double share = Math.round(strength * lamp.color().getAlpha() / 255.0 * steps) / steps;
                (lamp.onHead() && work.head().isPresent() ? head : body).halo(lamp.x(), lamp.y(), lamp.z(),
                        lamp.radius(), lamp.color(), share);
            }
        }
        Work lit = work.withBody(withParts(work.body(), body.done()));
        return work.head().map(turning -> lit.withHead(withParts(turning, head.done()), work.headFacings())).orElse(lit);
    }

    private static Being withParts(Being being, Being more) {
        List<BeingPart> parts = new ArrayList<>(being.parts());
        parts.addAll(more.parts());
        return new Being(parts, being.hover(), being.shadow());
    }

    /** How strong a sleeping work's breathing lamp burns at {@code tier}, its pictures holding it. */
    private static double asleepGlow(int tier) {
        return LAMP_ASLEEP + (tier == WorkPose.TIERS - 1 ? LAMP_GREAT : 0);
    }

    /** How strong a work's breathing lamp burns now, 0..1. */
    private static double glow(TowerSpriteDraw tower) {
        TowerLife life = tower.life();
        TowerPose pose = tower.pose();
        double wake = life.wake();
        double s = tower.lifeSeconds();
        double glow = LAMP_ASLEEP + (LAMP_AWAKE - LAMP_ASLEEP) * wake + LAMP_BREATH * wake * Math.sin(s * LAMP_BREATH_RATE)
                + (tower.tier() == WorkPose.TIERS - 1 ? LAMP_GREAT : 0);
        if (wake > 0.5 && pose.reload() > GATHER_FROM && pose.reload() < 1f) {
            glow += GATHER * (pose.reload() - GATHER_FROM) / (1 - GATHER_FROM);
        }
        if (pose.flash()) {
            glow += ACT;
        }
        glow += RISE_FLARE * (1 - tower.riseProgress());
        glow += OPEN_BEAT * openBeat(tower);
        return Math.clamp(guttered(tower, glow), 0, 1);
    }

    /** How far into a beat a lamp is that calls for a tier open and unbought, 0 to 1; 0 while none waits. */
    private static double openBeat(TowerSpriteDraw tower) {
        if (!tower.life().tierWaiting()) {
            return 0;
        }
        double phase = tower.lifeSeconds() % OPEN_CYCLE_SECONDS;
        double beat = phase < OPEN_BEAT_SECONDS ? phase : phase - OPEN_SECOND_BEAT_AT;
        return beat >= 0 && beat < OPEN_BEAT_SECONDS ? Math.sin(Math.PI * beat / OPEN_BEAT_SECONDS) : 0;
    }

    /** {@code strength} as a jam or blinding leaves it: low, flaring back up now and then. */
    private static double guttered(TowerSpriteDraw tower, double strength) {
        TowerLife life = tower.life();
        double drained = Math.max(life.drained(), life.blinded() ? BLINDED_DRAIN : 0f);
        if (drained <= 0) {
            return strength;
        }
        double phase = tower.lifeSeconds() % GUTTER_CYCLE_SECONDS;
        double flare = phase < GUTTER_FLARE_SECONDS ? Math.sin(Math.PI * phase / GUTTER_FLARE_SECONDS) : 0;
        return strength * (1 - GUTTER * drained * (1 - GUTTER_FLARE * flare));
    }

    /**
     * The light running once round the ring in the footing as Tier IV opens, from the footing's back round its front,
     * a fading trail behind it.
     */
    private static void ringRound(Graphics2D g2, TowerSpriteDraw tower, int scale) {
        float risen = tower.riseProgress();
        double reach = WorkFooting.ringReach();
        double y = tower.centerY() - LIFT * WorkFooting.ringTop() * scale;
        for (int i = 0; i < RING_TRAIL; i++) {
            double a = -Math.PI / 2 + 2 * Math.PI * risen - i * RING_TRAIL_STEP;
            LampArt.glow(g2, RING, (float) (tower.centerX() + Math.cos(a) * reach * scale),
                    (float) (y + Math.sin(a) * reach * scale), RING_REACH, scale, Math.sin(Math.PI * risen) / (1 + i));
        }
    }

    private static void dust(Graphics2D g2, TowerSpriteDraw tower, Work work, float landing, int scale,
                             SceneLight light) {
        double ring = work.footprint() * (1 + PUFF_SPREAD * landing) * scale;
        float alpha = PUFF_ALPHA * (1f - landing);
        for (int i = 0; i < PUFFS; i++) {
            double bearing = 2 * Math.PI * (i + 0.5) / PUFFS;
            BeingStamps.paint(g2, StandingMotif.PUFF, EffectLook.STONE, 0,
                    (float) (tower.centerX() + Math.cos(bearing) * ring),
                    (float) (tower.centerY() + Math.sin(bearing) * ring * PUFF_SQUASH), PUFF_CELLS, scale, light, alpha,
                    i % BeingStamps.POSES);
        }
    }

    /**
     * A glint in the node's slot colour running over the part it changed: round the footing's front, up the body, out
     * along the head to its muzzle (up it, for a head that has none), up over the lamp.
     */
    private static void glint(Graphics2D g2, TowerSpriteDraw tower, Work work, Placement head, TowerLife life, int scale) {
        WorkAnchors anchors = work.anchors();
        double run = life.glint();
        double footing = WorkFooting.top(tower.tier());
        double x = 0;
        double y = 0;
        double z = 0;
        switch (life.glintPart()) {
            case FOOTING -> {
                double a = Math.PI * (1 - run);
                double reach = WorkFooting.footprint(tower.tier());
                x = Math.cos(a) * reach;
                y = Math.sin(a) * reach;
                z = footing;
            }
            case BODY -> z = footing + (anchors.pivotHeight() - footing) * run;
            case HEAD -> {
                double along = anchors.muzzle() * run;
                x = head.slideX() / scale + Math.cos(tower.headingRadians()) * along;
                y = head.slideY() / scale + Math.sin(tower.headingRadians()) * along;
                z = anchors.muzzle() > 0 ? anchors.pivotHeight() + (anchors.muzzleHeight() - anchors.pivotHeight()) * run
                        : anchors.pivotHeight() + (anchors.top() - anchors.pivotHeight()) * run;
            }
            case LAMP -> z = anchors.top() * (0.8 + 0.3 * run);
        }
        LampArt.star(g2, slotColour(life.glintPart()), (float) (tower.centerX() + x * scale),
                (float) (tower.centerY() + (y - LIFT * z) * scale), GLINT_REACH, scale,
                GLINT_STRENGTH * Math.sin(Math.PI * run));
    }

    /** The colour of the slot a part's nodes sit in: Base the footing, Head the head, Core the body, Special the lamp. */
    private static Color slotColour(TowerLife.GlintPart part) {
        return RoleColors.colorFor(switch (part) {
            case FOOTING -> Palette.TOWER_UPGRADE_TIER_0;
            case HEAD -> Palette.TOWER_UPGRADE_TIER_1;
            case LAMP -> Palette.TOWER_UPGRADE_TIER_2;
            case BODY -> Palette.TOWER_UPGRADE_TIER_3;
        });
    }
}
