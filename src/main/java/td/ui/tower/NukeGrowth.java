package td.ui.tower;

import td.ui.being.BeingPainter;
import td.ui.paint.Easing;
import td.ui.paint.EffectLooks;
import td.ui.render.BlastDraw;
import td.ui.render.EffectLook;

import java.awt.Color;

/**
 * How far a Nuke has come at {@code f} of its life: its measures round its ground point, in pixels, how hot it is, and
 * when each of its parts comes and goes. Its fire runs out over the ground to the blast's true edge and stops there, so
 * the player sees what was hit; the cloud tears itself off the ground and climbs, heavily and ever more slowly, to the
 * end. It is as high whatever the blast.
 */
record NukeGrowth(double f, double edge, double cell) {

    /** The grown cloud's size, in cells: its cap's middle over the ground, the cap's half width, the stem's at its foot. */
    private static final double HEIGHT = 3.0;
    private static final double CAP = 0.75;
    private static final double STEM = 0.5;
    /** What a wider blast adds to the cap's half width, as a share of the blast's edge. */
    private static final double CAP_OF_EDGE = 0.2;
    /** How high the ball's middle lies before it goes up, in cells. */
    private static final double LIES = 0.5;

    // The beats of the blast. First the white heat and the force running out.
    private static final Beat FLASH_GLOWS = new Beat(0, 0.2);
    private static final Beat FRONT_RUNS = new Beat(0, 0.13);
    private static final Beat RAYS_FLY = new Beat(0, 0.14);
    private static final Beat RING_SETTLES = new Beat(0, 0.2);
    private static final Beat BALL_SWELLS = new Beat(0, 0.06);
    private static final Beat CLOUD_LIGHTS_UP = new Beat(0, 0.1);
    private static final Beat MOUND_SPREADS = new Beat(0, 0.2);
    private static final double EMBERS_FLY = 0.015;
    private static final Beat MOUND_SHOWS = new Beat(0.02, 0.08);
    private static final Beat BALL_RIM_WARMS = new Beat(0.02, 0.08);
    // Then the ball becomes the cloud, and the wall of fire burns out from behind.
    private static final Beat WALL_FRONT_COOLS = new Beat(0, 0.16);
    private static final Beat WALL_DEEP_SPREADS = new Beat(0.03, 0.39);
    private static final Beat WALL_BURNS_OUT = new Beat(0.03, 0.45);
    private static final Beat PUFFS_GATHER = new Beat(0.02, 0.1);
    private static final Beat BALL_SHRINKS = new Beat(0.045, 0.135);
    private static final double LIFTS = 0.05;
    private static final Beat PUFFS_COLOUR = new Beat(0.05, 0.17);
    private static final Beat PILLAR_SHOWS = new Beat(0.05, 0.14);
    private static final Beat WHITE_HEAT_ENDS = new Beat(0.06, 0.32);
    private static final Beat UNDERSIDE_LIT = new Beat(0.06, 0.16);
    private static final Beat WALL_FIRE_SPREADS = new Beat(0.1, 0.36);
    private static final Beat WALL_FRONT_REDDENS = new Beat(0.2, 0.4);
    private static final Beat GROUND_BLACKENS = new Beat(0.2, 0.7);
    // It climbs, rolls and cools.
    private static final Beat COOLS = new Beat(0.22, 0.88);
    private static final Beat UNDERSIDE_DIMS = new Beat(0.25, 0.7);
    private static final Beat PILLAR_GOES = new Beat(0.28, 0.5);
    private static final Beat MOUND_SINKS = new Beat(0.3, 0.7);
    private static final Beat COALS_REDDEN = new Beat(0.3, 0.7);
    private static final Beat WALL_GOES = new Beat(0.38, 0.56);
    // What stands under the cap goes first, then the cap darkens, parts and thins, and the burnt ground goes last.
    private static final Beat STEM_FOLLOWS = new Beat(0.41, 0.75);
    private static final double COALS_DIE = 0.45;
    private static final double COALS_DEAD = 0.98;
    private static final Beat HEART_GOES = new Beat(0.48, 0.64);
    private static final Beat DISC_GOES = new Beat(0.48, 0.74);
    private static final Beat MOUND_GOES = new Beat(0.5, 0.63);
    private static final Beat LIGHT_GOES = new Beat(0.55, 0.74);
    private static final Beat CLOUD_DARKENS = new Beat(0.56, 0.8);
    private static final Beat CLOUD_GLOW_GOES = new Beat(0.6, 0.95);
    private static final double CLOUD_PARTS = 0.6;
    private static final double CLOUD_THINS = 0.72;
    private static final double THINS_FOR = 0.17;
    private static final Beat GROUND_GOES = new Beat(0.9, 1);

    static NukeGrowth of(BlastDraw b) {
        return new NukeGrowth(Easing.clamp01(b.progress()), b.edge(), b.unit());
    }

    /** How far out the blast has run, all the way being its edge. */
    double front() {
        return this.edge * (0.15 + 0.85 * FRONT_RUNS.thrown(this.f));
    }

    /** How far the cloud has climbed, from 0 to 1. */
    double rise() {
        double lifted = Math.max(0, this.f - LIFTS);
        double heavy = lifted * lifted / (lifted + 0.07);
        return 0.86 * (1 - Math.exp(-4.4 * heavy)) + 0.15 * lifted;
    }

    /** How far the fire has cooled to a dull red. */
    double cool() {
        return COOLS.gone(this.f);
    }

    /** How white the first bloom still is. */
    double heat() {
        return WHITE_HEAT_ENDS.left(this.f);
    }

    /** How far the fire has rolled, from 0 to 1: fast as it goes up, slowly and more slowly after, never standing. */
    double rolled() {
        return 0.6 * (1 - Math.exp(-3.5 * this.f)) / (1 - Math.exp(-3.5)) + 0.4 * this.f;
    }

    /** How far the wind has leaned the cloud over. */
    double lean() {
        return 0.32 * Easing.out(this.f) * this.cell;
    }

    /** The cap's half width once it is grown. */
    double grownCap() {
        return CAP * this.cell + CAP_OF_EDGE * this.edge;
    }

    double capHeight() {
        return (LIES + (HEIGHT - LIES) * this.rise()) * this.cell;
    }

    double capWidth() {
        return (0.72 + 0.28 * this.rise()) * this.grownCap();
    }

    double capThickness() {
        return this.capWidth() * (0.8 - 0.14 * this.rise());
    }

    /** The stem's half width at its foot. */
    double stem() {
        return (0.6 + 0.4 * Easing.out(this.f)) * STEM * this.cell;
    }

    /** How strongly the white flash still shines over what is round it. */
    double flashGlow() {
        return FLASH_GLOWS.left(this.f);
    }

    /** How far the rays have flown, 1 being where they are gone. */
    double raysFlown() {
        return RAYS_FLY.even(this.f);
    }

    /** How far an ember has flown, 0 before and 1 after its flight; {@code lasting}, from 0 to 1, sets how long that is. */
    double emberFlown(double lasting) {
        return Easing.clamp01((this.f - EMBERS_FLY) / (0.16 + 0.14 * lasting));
    }

    /** The ball's half width: it swells, then goes back behind the puffs that come out of it. */
    double ball() {
        return this.grownCap() * (0.75 + 0.35 * BALL_SWELLS.thrown(this.f)) * BALL_SHRINKS.left(this.f);
    }

    /** How high the ball's middle is: it lies on the ground at first and goes up to where the cloud comes out of it. */
    double ballHeight() {
        return this.capHeight() - 0.6 * LIES * this.cell * BALL_SWELLS.left(this.f);
    }

    /** How warm the ball's edge is against its white middle, until the cloud hides it. */
    double ballRim() {
        return BALL_RIM_WARMS.gone(this.f) * BALL_SHRINKS.left(this.f);
    }

    /** How far the cap's puffs have come out of the ball to their places, from 0 to 1. */
    double gathered() {
        return PUFFS_GATHER.gone(this.f);
    }

    /** How much of the ball's own tone the puffs still have, which hides them before it. */
    double blank() {
        return PUFFS_COLOUR.left(this.f);
    }

    /** The glow behind the cloud, as a share of its full strength. */
    double cloudGlow() {
        return CLOUD_LIGHTS_UP.gone(this.f) * (1 - this.cool() * 0.8) * CLOUD_GLOW_GOES.left(this.f);
    }

    /** The light on the cap's underside from the fire beneath, as a share of its full strength. */
    double underside() {
        return UNDERSIDE_LIT.gone(this.f) * UNDERSIDE_DIMS.left(this.f);
    }

    double pillar() {
        return PILLAR_SHOWS.gone(this.f) * PILLAR_GOES.left(this.f);
    }

    /** How much of the fire inside the cap there still is. */
    double heart() {
        return HEART_GOES.left(this.f);
    }

    /** How much of the stem is to be seen yet: it comes out of the ball. */
    double stemmed() {
        return Easing.inOut(0.04, 0.18, this.rise());
    }

    /** How far the stem has gone up into the cap, its foot last: 1 being all of it. */
    double swallowed() {
        return STEM_FOLLOWS.gone(this.f);
    }

    /** How much of the stem there is: in the cap it is gone before the cap's pieces part and would show it. */
    double stemLeft() {
        return this.stemmed() * (1 - Easing.inOut(0.62, 0.82, this.swallowed()));
    }

    /** How strong the pale disc round the stem is: it comes as the cloud climbs through it. */
    double disc() {
        return Easing.inOut(0.4, 0.7, this.rise()) * DISC_GOES.left(this.f);
    }

    /** How far the cloud has gone from fire to dark smoke. */
    double dark() {
        return CLOUD_DARKENS.gone(this.f);
    }

    /** How far the cloud has come apart, from 0 to 1: the most of it soon, slowly and more slowly after. */
    double parted() {
        double since = Math.max(0, this.f - CLOUD_PARTS);
        return 1 - Math.exp(-8 * since * since / (since + 0.05));
    }

    /** How much of a piece of the cloud is left to see, one that thins {@code late} after the first. */
    double thinned(double late) {
        return 1 - Easing.inOut((this.f - CLOUD_THINS - late) / THINS_FOR);
    }

    /** How much of the standing mound there is: it comes out of the flash and goes with the stem. */
    double mounded() {
        return MOUND_SHOWS.gone(this.f) * MOUND_GOES.left(this.f);
    }

    /** The mound's size as a share of its widest: it spreads from the foot of the blast and sinks back there. */
    double moundSpread() {
        return MOUND_SPREADS.thrown(this.f) * (1 - 0.7 * MOUND_SINKS.gone(this.f));
    }

    /** Where the wall's white-hot front ends and its fire begins, as a share of the way out to it. */
    double wallFire() {
        return 0.82 + 0.18 * WALL_FIRE_SPREADS.thrown(this.f);
    }

    /** Where the wall's fire ends and its deep red begins. */
    double wallDeep() {
        return 0.56 + 0.44 * WALL_DEEP_SPREADS.thrown(this.f);
    }

    /** Where the wall ends: within, it has burnt out. */
    double wallBurnt() {
        return 0.98 * WALL_BURNS_OUT.thrown(this.f);
    }

    /** How much of what is left of the wall is still to be seen. */
    double wall() {
        return WALL_GOES.left(this.f);
    }

    Color wallFront() {
        return BeingPainter.mix(BeingPainter.mix(color(EffectLook.NUKE_FIRE_CORE), color(EffectLook.NUKE_FIRE_HOT),
                WALL_FRONT_COOLS.even(this.f)), color(EffectLook.NUKE_FIRE), WALL_FRONT_REDDENS.even(this.f));
    }

    /** How much wider and brighter the ring at the edge still is than it ends. */
    double ringYoung() {
        return RING_SETTLES.left(this.f);
    }

    Color ring() {
        return BeingPainter.mix(BeingPainter.mix(Color.WHITE, color(EffectLook.NUKE_FIRE_HOT), this.f / 0.25),
                color(EffectLook.NUKE_FIRE_DEEP), (this.f - 0.25) / 0.6);
    }

    Color burntGround() {
        return BeingPainter.mix(color(EffectLook.NUKE_UNDERSIDE), color(EffectLook.NUKE_SCORCH), 0.75 * GROUND_BLACKENS.gone(this.f));
    }

    /** How much of the burnt ground and its ring is left to see. */
    double ground() {
        return GROUND_GOES.left(this.f);
    }

    Color coal() {
        return BeingPainter.mix(color(EffectLook.NUKE_FIRE), color(EffectLook.NUKE_FIRE_DEEP), COALS_REDDEN.even(this.f));
    }

    /** How far a coal has died; {@code late}, from 0 to 1, sets when it begins to. */
    double coalDead(double late) {
        return Easing.inOut(COALS_DIE + 0.25 * late, COALS_DEAD, this.f);
    }

    /** The white heat of the ball, yellowing as it ends. */
    Color flash() {
        return BeingPainter.mix(Color.WHITE, color(EffectLook.NUKE_FIRE_CORE), BALL_SHRINKS.gone(this.f));
    }

    /**
     * A puff's body: fire by its height (red beneath, gold on top), white in the first bloom, dull red as it cools, dark
     * at the end. {@code fresh}, from 0 to 1, is how lately it came out of the fire's heart: the freshest cools last.
     */
    Color tone(double height, double fresh) {
        Color deep = color(EffectLook.NUKE_FIRE_DEEP);
        Color mid = color(EffectLook.NUKE_FIRE);
        Color fire = height < 0.4 ? BeingPainter.mix(deep, mid, height / 0.4)
                : BeingPainter.mix(mid, color(EffectLook.NUKE_FIRE_HOT), (height - 0.4) / 0.5);
        Color dull = BeingPainter.mix(color(EffectLook.NUKE_COOLED_FOOT), color(EffectLook.NUKE_COOLED_CROWN), height);
        Color smoke = BeingPainter.mix(color(EffectLook.NUKE_MOUND_COOLED), color(EffectLook.NUKE_COOLED_FOOT), height);
        double cooled = Easing.clamp01(this.cool() * (1.35 - 0.6 * fresh));
        Color burning = BeingPainter.mix(BeingPainter.mix(fire, color(EffectLook.NUKE_FIRE_CORE), this.heat() * 0.85), dull, cooled);
        return this.blanked(BeingPainter.mix(burning, smoke, this.dark()));
    }

    /** The light on top of what is {@code body} and stands at {@code height}: the first to go as the cloud dies. */
    Color light(Color body, double height) {
        double gone = LIGHT_GOES.gone(this.f);
        Color light = BeingPainter.mix(color(EffectLook.NUKE_FIRE_HOT), color(EffectLook.NUKE_FIRE_CORE), (height - 0.5) / 0.25);
        Color lit = BeingPainter.mix(body, light, (0.6 - 0.25 * this.cool()) * (1 - gone));
        return this.blanked(BeingPainter.mix(lit, color(EffectLook.NUKE_COOLED_CROWN), 0.3 * gone));
    }

    /** The shadowed underside of what is {@code body}: deep red, or still fire while the blast is white. */
    Color shade(Color body) {
        return this.blanked(BeingPainter.mix(body, BeingPainter.mix(color(EffectLook.NUKE_UNDERSIDE), color(EffectLook.NUKE_FIRE),
                this.heat() * 1.5), 0.45 + 0.2 * this.heat()));
    }

    private Color blanked(Color tone) {
        return BeingPainter.mix(tone, this.flash(), this.blank());
    }

    private static Color color(EffectLook look) {
        return EffectLooks.color(look);
    }

    /** A stretch of the blast's life, as shares of it, in which something comes or goes. */
    private record Beat(double from, double to) {

        /** How much of it has gone, starting and ending slowly. */
        double gone(double f) {
            return Easing.inOut(this.from, this.to, f);
        }

        double left(double f) {
            return 1 - this.gone(f);
        }

        /** How much of it has gone, for what is thrown: fast first. */
        double thrown(double f) {
            return Easing.out((f - this.from) / (this.to - this.from));
        }

        double even(double f) {
            return Easing.clamp01((f - this.from) / (this.to - this.from));
        }
    }
}
