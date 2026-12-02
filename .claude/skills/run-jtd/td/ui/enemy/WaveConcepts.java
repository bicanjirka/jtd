package td.ui.enemy;

import td.ui.being.*;
import td.ui.enemy.EffectConceptSheets.Place;
import td.ui.enemy.SignConcepts.Detail;
import td.ui.enemy.SignConcepts.Sign;
import td.ui.enemy.SignConcepts.Status;
import td.ui.enemy.TowerConcepts.Pick;
import td.ui.enemy.TowerConcepts.Pose;
import td.ui.paint.SceneLight;
import td.ui.render.EnemyLook;
import td.ui.render.RankLook;

import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.Shape;
import java.awt.geom.AffineTransform;
import java.awt.image.BufferedImage;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.function.Function;

import static td.ui.enemy.EffectConceptSheets.CELL;
import static td.ui.enemy.EffectConceptSheets.HIVE;
import static td.ui.enemy.EffectConceptSheets.IRON;
import static td.ui.enemy.EffectConceptSheets.canvas;
import static td.ui.enemy.EffectConceptSheets.label;
import static td.ui.enemy.EffectConceptSheets.mix;
import static td.ui.enemy.EffectConceptSheets.pen;
import static td.ui.enemy.EffectConceptSheets.title;

/**
 * A busy late wave at play size: two levels' boards with the proposed towers at mixed tiers, every family of effect at
 * once (shots, a stream, a blast, a chain, grounds, casts, statuses, signals), to judge whether the board stays legible.
 * Lab code.
 */
final class WaveConcepts {

    private WaveConcepts() {
    }

    /** A tower on a cell: its look, its tier, its picks, and where it aims (NaN: at the nearest enemy). */
    private record Stand(int col, int row, Function<Pose, Being> design, int tier, double aim, Pick... picks) {
    }

    /** An enemy on the board, and everything it carries or does this frame. */
    private static final class Foe {
        final EnemyLook look;
        final RankLook rank;
        final double radius;
        final double x;
        final double y;
        final double heading;
        List<Sign> signs = List.of();
        double health = 1;
        double shield;
        double heat;
        double windUp;
        Color castColor = AbilityConcepts.HEAL;
        int affixes;
        boolean selected;
        /** How far through its Doom's bite (no bite: below 0), and that Doom's strength. */
        double bite = -1;
        double biteStrength;

        Foe(EnemyLook look, RankLook rank, double radius, double[] at) {
            this.look = look;
            this.rank = rank;
            this.radius = radius;
            this.x = at[0];
            this.y = at[1];
            this.heading = at[2];
        }

        Foe with(Status... statuses) {
            List<Sign> all = new ArrayList<>();
            for (Status s : statuses) {
                all.add(Sign.of(s));
            }
            this.signs = all;
            return this;
        }

        Foe signs(Sign... signs) {
            this.signs = List.of(signs);
            return this;
        }

        Foe hurt(double health) {
            this.health = health;
            return this;
        }

        /** Its Doom's head {@code progress} through its life, at {@code strength}; its aura goes out with the bite. */
        Foe biting(double progress, double strength) {
            this.bite = progress;
            this.biteStrength = strength;
            List<Sign> kept = new ArrayList<>(this.signs.stream().filter(s -> s.status() != Status.DOOM).toList());
            if (progress < SignConcepts.BITE) {
                kept.add(Sign.of(Status.DOOM, (int) Math.max(1, Math.round(strength * 3))));
            }
            this.signs = SignConcepts.underBite(kept, progress, false);
            return this;
        }
    }

    /** One level's board this frame: its lanes, towers, enemies and what is happening on it. */
    private static final class Wave {
        final Place place;
        final int cols;
        final int rows;
        final List<double[][]> lanes;
        final List<Stand> stands = new ArrayList<>();
        final List<Foe> foes = new ArrayList<>();
        /** What lies on the ground, under everything that stands. */
        final List<Layer> ground = new ArrayList<>();
        /** What happens over the board once what stands is drawn. */
        final List<Layer> over = new ArrayList<>();
        /** The towers standing in a blinding field, as {col, row}: their lamps gutter. */
        final List<int[]> blinded = new ArrayList<>();
        /** Where the fire its burning enemies stand in comes from, in cells. */
        double fromX;
        double fromY;

        Wave(Place place, int cols, int rows, List<double[][]> lanes) {
            this.place = place;
            this.cols = cols;
            this.rows = rows;
            this.lanes = lanes;
        }

        Foe foe(EnemyLook look, RankLook rank, double radius, double[] at) {
            Foe foe = new Foe(look, rank, radius, at);
            this.foes.add(foe);
            return foe;
        }

        double[] on(int lane, double share) {
            return along(this.lanes.get(lane), share);
        }
    }

    /** A layer of the frame, painted with the board's origin, its cell in pixels and its light. */
    @FunctionalInterface
    private interface Layer {
        void paint(Graphics2D g, double ox, double oy, double cell, SceneLight light, double t);
    }

    // ------------------------------------------------------------------ the sheet

    static BufferedImage wave() {
        Wave iron = iron();
        Wave hive = hive();
        BufferedImage image = canvas(1300, 1120);
        Graphics2D g = pen(image);
        title(g, "A busy late wave at 1x: towers firing, grounds burning, casters casting, signs and signals on every enemy", 20,
                26);
        label(g, "Iron Crossing, 1x (the belt as beads)", 20, 46);
        draw(g, iron, 20, 52, 1, 2.1);
        label(g, "The Amber Hive, 1x", 640, 46);
        draw(g, hive, 640, 52, 1, 3.4);
        label(g, "Iron Crossing at 2x: columns 0 to 15, rows 0 to 8 (full signs, capped)", 20, 500);
        BufferedImage big = new BufferedImage(iron.cols * CELL * 2, iron.rows * CELL * 2, BufferedImage.TYPE_INT_RGB);
        Graphics2D b = pen(big);
        draw(b, iron, 0, 0, 2, 2.1);
        b.dispose();
        g.drawImage(big.getSubimage(0, 0, 16 * CELL * 2, 9 * CELL * 2 + 16), 20, 506, null);
        g.dispose();
        return image;
    }

    // ------------------------------------------------------------------ the two boards

    private static Wave iron() {
        Wave w = new Wave(IRON, 18, 13, List.of(
                new double[][] {{-1, 1}, {15, 1}, {16, 2}, {16, 5}, {15, 6}, {3, 6}, {2, 7}, {2, 10}, {3, 11}, {18, 11}},
                new double[][] {{8, -1}, {8, 3}, {11, 8}, {11, 13}}));
        double nan = Double.NaN;
        w.stands.addAll(List.of(new Stand(3, 2, TowerConcepts::sniper, 2, nan), new Stand(5, 2, TowerConcepts::mortar, 1, nan),
                new Stand(6, 0, TowerConcepts::burst, 0, nan), new Stand(10, 2, TowerConcepts::aerie, 3, nan),
                new Stand(13, 2, p -> TowerConcepts.scorcher(p, false, false), 2, Math.atan2(-1.05, -1.3)),
                new Stand(15, 4, TowerConcepts::beacon, 3, nan), new Stand(6, 4, TowerConcepts::obelisk, 2, nan),
                new Stand(12, 4, TowerConcepts::stormcaller, 3, nan), new Stand(4, 4, TowerConcepts::sniper, 4, nan),
                new Stand(14, 3, TowerConcepts::hexer, 2, nan, Pick.DOOM), new Stand(1, 8, TowerConcepts::mortar, 3, nan),
                new Stand(4, 8, p -> TowerConcepts.scorcher(p, false, true), 3, nan), new Stand(6, 7, TowerConcepts::sniper, 1, nan, Pick.JAMMED),
                new Stand(8, 8, TowerConcepts::ruby, 3, nan), new Stand(13, 8, TowerConcepts::mortar, 4, nan),
                new Stand(15, 9, TowerConcepts::shade, 3, nan), new Stand(5, 10, TowerConcepts::beacon, 1, nan),
                new Stand(9, 10, TowerConcepts::hexer, 3, nan, Pick.BACKLASH), new Stand(13, 10, p -> TowerConcepts.scorcher(p, true, false), 3, nan),
                new Stand(16, 8, TowerConcepts::aerie, 1, nan), new Stand(7, 12, TowerConcepts::sniper, 0, nan),
                new Stand(15, 12, TowerConcepts::burst, 2, nan), new Stand(10, 4, TowerConcepts::obelisk, 4, nan)));
        // the top lane, walking east
        w.foe(EnemyLook.CIRCLE, RankLook.SOLDIER, 0.3, at(0.2, 1, 0)).with(Status.CHILLED, Status.TOLL).hurt(0.9);
        w.foe(EnemyLook.SQUARE, RankLook.SOLDIER, 0.34, at(1.3, 1, 0)).with(Status.SHIELDED, Status.SUNDERED).shield = 0.6;
        Foe templar = w.foe(EnemyLook.TEMPLAR, RankLook.VETERAN, 0.34, at(2.6, 1, 0)).with(Status.UNYIELDING, Status.EXPOSED,
                Status.VULNERABLE).hurt(0.7);
        templar.affixes = 1;
        w.foe(EnemyLook.CIRCLE, RankLook.SOLDIER, 0.3, at(3.7, 1, 0)).with(Status.POISON, Status.TOLL, Status.CRACKED).hurt(0.55);
        w.foe(EnemyLook.GOLEM, RankLook.SOLDIER, 0.42, at(5.0, 1, 0)).with(Status.TARRED, Status.SUNDERED, Status.SINGED)
                .hurt(0.8);
        w.foe(EnemyLook.CIRCLE, RankLook.VETERAN, 0.3, at(6.4, 1, 0)).with(Status.SPRINTING, Status.TOLL).hurt(0.4);
        w.foe(EnemyLook.MENDER, RankLook.SOLDIER, 0.32, at(7.9, 1, 0)).with(Status.HEALING, Status.PRIORITY).hurt(0.65);
        w.foe(EnemyLook.SQUARE, RankLook.ELITE, 0.34, at(9.3, 1, 0)).with(Status.SHIELDED, Status.DOOM, Status.TOLL,
                Status.SUNDERED).hurt(0.85).shield = 0.3;
        w.foe(EnemyLook.CIRCLE, RankLook.SOLDIER, 0.3, at(10.5, 1, 0)).with(Status.DAZED, Status.EXPOSED).hurt(0.5);
        w.foe(EnemyLook.CIRCLE, RankLook.SOLDIER, 0.3, at(11.3, 1, 0)).hurt(0.45).heat = 0.5;
        w.foe(EnemyLook.TRIANGLE, RankLook.SOLDIER, 0.3, at(12.2, 1, 0)).hurt(0.3).heat = 0.85;
        w.foe(EnemyLook.CIRCLE, RankLook.SOLDIER, 0.3, at(14.0, 1, 0)).with(Status.BURN, Status.SCORCHED).hurt(0.35);
        // down the right side and back along the middle lane, walking west
        w.foe(EnemyLook.YETI, RankLook.VETERAN, 0.4, at(16, 3.0, Math.PI / 2)).with(Status.FROZEN, Status.DOOM).hurt(0.6);
        w.foe(EnemyLook.CIRCLE, RankLook.SOLDIER, 0.3, at(16, 4.4, Math.PI / 2)).with(Status.BLEEDING, Status.UNRAVELED).hurt(0.5);
        // three Doom bites on this lane: one diving, one at full strength with its jaws open, one biting
        w.foe(EnemyLook.CIRCLE, RankLook.SOLDIER, 0.3, at(14.3, 6, Math.PI)).with(Status.SPELLPROOF, Status.DOOM, Status.TOLL)
                .hurt(0.7).biting(0.3, 0.5);
        Foe jugger = w.foe(EnemyLook.JUGGERNAUT, RankLook.ELITE, 0.4, at(12.8, 6, Math.PI)).signs(Sign.of(Status.SHIELDED),
                Sign.of(Status.BLIGHT), Sign.of(Status.TOLL, 10), Sign.of(Status.SUNDERED, 12), Sign.of(Status.RESOLVE),
                Sign.of(Status.EXPOSED, 3)).hurt(0.75);
        jugger.shield = 0.5;
        jugger.affixes = 2;
        jugger.selected = true;
        w.foe(EnemyLook.CIRCLE, RankLook.SOLDIER, 0.3, at(11.4, 6, Math.PI)).with(Status.CHILLED, Status.IRRADIATED).hurt(0.4);
        w.foe(EnemyLook.SQUARE, RankLook.SOLDIER, 0.34, at(10.2, 6, Math.PI)).with(Status.CHILLED, Status.SICKENED).hurt(0.6)
                .biting(0.7, 1);
        Foe mender = w.foe(EnemyLook.MENDER, RankLook.VETERAN, 0.32, at(8.8, 6, Math.PI)).hurt(0.8);
        mender.windUp = 0.75;
        w.foe(EnemyLook.CIRCLE, RankLook.SOLDIER, 0.3, at(7.5, 6, Math.PI)).with(Status.BURN, Status.TOLL).hurt(0.45);
        w.foe(EnemyLook.TRIANGLE, RankLook.SOLDIER, 0.3, at(6.4, 6, Math.PI)).with(Status.BURN, Status.WITHERED).hurt(0.25);
        w.foe(EnemyLook.CIRCLE, RankLook.SOLDIER, 0.3, at(5.1, 6, Math.PI)).with(Status.TARRED, Status.REVEALED).hurt(0.9)
                .biting(SignConcepts.BITE + 0.02, 0.6);
        w.foe(EnemyLook.CIRCLE, RankLook.SOLDIER, 0.3, at(3.7, 6, Math.PI)).with(Status.ANCHORED).hurt(0.7);
        // down the left and along the bottom, walking east
        w.foe(EnemyLook.CIRCLE, RankLook.SOLDIER, 0.3, at(2, 8.2, Math.PI / 2)).with(Status.HASTENED).hurt(0.9);
        w.foe(EnemyLook.SQUARE, RankLook.VETERAN, 0.34, at(2, 9.5, Math.PI / 2)).with(Status.SHIELDED).shield = 0.9;
        w.foe(EnemyLook.CIRCLE, RankLook.SOLDIER, 0.3, at(4.6, 11, 0)).with(Status.BACKLASH, Status.VULNERABLE).hurt(0.6);
        Foe warden = w.foe(EnemyLook.WARDEN, RankLook.VETERAN, 0.34, at(6.0, 11, 0)).hurt(0.9);
        w.foe(EnemyLook.CIRCLE, RankLook.SOLDIER, 0.3, at(7.3, 11, 0)).with(Status.SICKENED).hurt(0.8);
        w.foe(EnemyLook.CIRCLE, RankLook.SOLDIER, 0.3, at(9.8, 11, 0)).with(Status.FROZEN_RUBY).hurt(0.6);
        w.foe(EnemyLook.COURIER, RankLook.SOLDIER, 0.3, at(12.3, 11, 0)).with(Status.SPRINTING, Status.BLEEDING).hurt(0.5);
        w.foe(EnemyLook.CIRCLE, RankLook.SOLDIER, 0.3, at(14.6, 11, 0)).with(Status.POISON, Status.SUNDERED).hurt(0.4);
        // the second lane, down the middle
        w.foe(EnemyLook.GHOST, RankLook.SOLDIER, 0.3, at(8, 0.4, Math.PI / 2)).with(Status.INVISIBLE, Status.TOLL);
        double diagonal = Math.atan2(5, 3);
        w.foe(EnemyLook.TRIANGLE, RankLook.ELITE, 0.3, at(9.1, 4.8, diagonal)).with(Status.DOOM, Status.CRACKED, Status.EXPOSED)
                .hurt(0.55);
        w.foe(EnemyLook.MITE, RankLook.SOLDIER, 0.2, at(10.5, 7.2, diagonal)).with(Status.POISON);
        w.foe(EnemyLook.MITE, RankLook.SOLDIER, 0.2, at(10.75, 7.55, diagonal)).with(Status.POISON);
        w.foe(EnemyLook.CIRCLE, RankLook.SOLDIER, 0.3, at(11, 9.6, Math.PI / 2)).with(Status.FROZEN_SHADE, Status.SUNDERED);

        w.fromX = 13.5;
        w.fromY = 2.7;
        // the ground: a Napalm's burning patch on the middle lane, a Cryo's frost by the stones
        w.ground.add((g, ox, oy, cell, light, t) -> FireConcepts.ground(g, ox + 7.0 * cell, oy + 6.5 * cell,
                new double[][] {{-0.45, 0, 0.85}, {0.5, 0.05, 0.75}}, cell, light, FireConcepts.FLAME, t));
        w.ground.add((g, ox, oy, cell, light, t) -> ZoneConcepts.paint(g, ZoneConcepts.Zone.FROST, ox + 10.8 * cell,
                oy + 6.5 * cell, 0.9, cell, light, t));
        // a fallen Juggernaut's blinding field over the Mortar by the second lane
        w.ground.add((g, ox, oy, cell, light, t) -> ZoneConcepts.paint(g, ZoneConcepts.Zone.BLINDING, ox + 13.5 * cell,
                oy + 8.7 * cell, 1.0, cell, light, t));
        w.blinded.add(new int[] {13, 8});
        // the casts: the Mender winds up (drawn with it), a Templar's ward goes out, a Warden's aura breathes
        w.ground.add((g, ox, oy, cell, light, t) -> AbilityConcepts.release(g, AbilityConcepts.Family.WARD, AbilityConcepts.WARD,
                0.4, 1.2, ox + 3.1 * cell, oy + 1.5 * cell, cell));
        w.ground.add((g, ox, oy, cell, light, t) -> AbilityConcepts.aura(g, 0.7, false, ox + 6.5 * cell, oy + 11.5 * cell, 1.6,
                cell, AbilityConcepts.WARD));
        // what fires
        w.over.add((g, ox, oy, cell, light, t) -> {
            // the Scorcher's stream on the two at the end of the top lane
            double sx = ox + 13.5 * cell + Math.cos(Math.atan2(-1.05, -1.3)) * 0.47 * cell;
            double sy = oy + 2.7 * cell + Math.sin(Math.atan2(-1.05, -1.3)) * 0.47 * cell + EffectConcepts.up(0.64, cell);
            FireConcepts.streams(g, List.of(new FireConcepts.Jet(sx, sy, ox + 11.5 * cell, oy + 1.5 * cell, FireConcepts.FLAME,
                    0.15, FireConcepts.Bands.BARE)), cell, t, light);
        });
        w.over.add((g, ox, oy, cell, light, t) -> ImpactConcepts.paint(g, ImpactConcepts.Kind.NORMAL, 0.22, ox + 2.5 * cell,
                oy + 9.0 * cell, cell, light, 1.0, Color.WHITE));
        w.over.add((g, ox, oy, cell, light, t) -> {
            // a chain from the Stormcaller through three on the middle lane
            double[][] chain = {{12.5, 4.5, 0.9}, {13.3, 6.5, 0.35}, {11.9, 6.5, 0.3}, {10.7, 6.5, 0.3}};
            for (int i = 0; i + 1 < chain.length; i++) {
                ShotConcepts.lightning(g, ox + chain[i][0] * cell, oy + chain[i][1] * cell + EffectConcepts.up(chain[i][2], cell),
                        ox + chain[i + 1][0] * cell, oy + chain[i + 1][1] * cell + EffectConcepts.up(chain[i + 1][2], cell),
                        new Color(0x8496ff), Math.max(1.4, 0.03 * cell), 11 + i, 1);
            }
        });
        w.over.add(bullet(4.5, 4.7, 5.6, 6.5, 0.55, ShotConcepts.Round.FOURTH_SHOT));
        w.over.add(bullet(3.5, 2.7, 2.7, 1.5, 0.45, ShotConcepts.Round.PLAIN));
        w.over.add(bullet(6.5, 7.7, 6.9, 6.5, 0.5, ShotConcepts.Round.PLAIN));
        w.over.add(stone(6.5, 0.7, 7.9, 1.5, 0.6, "plain"));
        w.over.add(stone(9.5, 10.7, 9.8, 11.5, 0.55, "hard"));
        w.over.add(shell(5.5, 2.7, 8.8, 6.5, 0.6, ShotConcepts.Shell.NAPALM));
        w.over.add(shell(13.5, 8.7, 10.6, 7.6, 0.45, ShotConcepts.Shell.HEAVY));
        w.over.add(curse(14.5, 3.7, 14.8, 6.5, 0.5, ShotConcepts.Hex.DOOM));
        w.over.add(missile(10.5, 2.7, 10.5, 1.5, 0.55, "frost"));
        w.over.add(missile(8.5, 8.7, 9.6, 6.0, 0.5, "ruby"));
        w.over.add(birds(10, 2, 3, AerieConcepts.Flock.TERNS, TowerConcepts::aerieNest));
        w.over.add(birds(8, 8, 3, AerieConcepts.Flock.EMBERS, TowerConcepts::rubyNest));
        w.over.add(birds(15, 9, 3, AerieConcepts.Flock.CROWS, TowerConcepts::shadeNest));
        return w;
    }

    private static Wave hive() {
        Wave w = new Wave(HIVE, 20, 13, List.<double[][]>of(new double[][] {{-1, 10}, {2, 10}, {3, 9}, {3, 2}, {2, 1}, {1, 2},
                {1, 9}, {2, 10}, {11, 10}, {13, 11}, {15, 11}, {17, 10}, {18, 8}, {18, 6}, {17, 4}, {15, 3}, {13, 3}, {11, 4},
                {10, 6}, {10, 8}, {6, 8}, {6, 3}, {7, 2}, {11, 2}, {11, -1}}));
        double nan = Double.NaN;
        w.stands.addAll(List.of(new Stand(2, 4, TowerConcepts::sniper, 3, nan), new Stand(2, 7, TowerConcepts::burst, 1, nan),
                new Stand(4, 3, TowerConcepts::mortar, 2, nan), new Stand(5, 6, TowerConcepts::hexer, 3, nan, Pick.BLIGHT),
                new Stand(4, 9, TowerConcepts::beacon, 2, nan), new Stand(8, 4, TowerConcepts::aerie, 4, nan),
                new Stand(8, 6, p -> TowerConcepts.scorcher(p, false, false), 1, Math.PI / 2 + 0.1),
                new Stand(13, 6, TowerConcepts::stormcaller, 2, nan), new Stand(15, 6, TowerConcepts::obelisk, 3, nan),
                new Stand(14, 8, TowerConcepts::sniper, 1, nan), new Stand(16, 8, TowerConcepts::mortar, 3, nan),
                new Stand(12, 8, TowerConcepts::burst, 4, nan), new Stand(5, 12, p -> TowerConcepts.scorcher(p, false, false), 3, nan),
                new Stand(9, 12, TowerConcepts::sniper, 2, nan), new Stand(14, 12, TowerConcepts::ruby, 4, nan),
                new Stand(9, 0, TowerConcepts::beacon, 0, nan), new Stand(13, 1, TowerConcepts::mortar, 0, nan),
                new Stand(16, 1, TowerConcepts::shade, 4, nan), new Stand(19, 4, TowerConcepts::sniper, 3, nan),
                new Stand(19, 9, TowerConcepts::aerie, 2, nan), new Stand(0, 5, TowerConcepts::obelisk, 1, nan)));
        Object[][] host = {
                {EnemyLook.DRONE, RankLook.SOLDIER, 0.28, 0.035, new Status[] {Status.CHILLED, Status.TOLL}},
                {EnemyLook.DRONE, RankLook.SOLDIER, 0.28, 0.07, new Status[] {Status.POISON}},
                {EnemyLook.LARVA, RankLook.SOLDIER, 0.3, 0.13, new Status[] {Status.SHIELDED, Status.SUNDERED}},
                {EnemyLook.HIVE_GUARD, RankLook.VETERAN, 0.38, 0.2, new Status[] {Status.UNYIELDING, Status.BLIGHT, Status.TOLL}},
                {EnemyLook.DRONE, RankLook.SOLDIER, 0.28, 0.27, new Status[] {Status.SPRINTING, Status.EXPOSED}},
                {EnemyLook.NURSE, RankLook.SOLDIER, 0.34, 0.33, new Status[] {}},
                {EnemyLook.DRONE, RankLook.VETERAN, 0.28, 0.38, new Status[] {Status.BURN, Status.SCORCHED}},
                {EnemyLook.HORNET, RankLook.SOLDIER, 0.3, 0.43, new Status[] {Status.BLEEDING, Status.VULNERABLE}},
                {EnemyLook.MITE, RankLook.SOLDIER, 0.2, 0.47, new Status[] {Status.POISON}},
                {EnemyLook.MITE, RankLook.SOLDIER, 0.2, 0.485, new Status[] {Status.POISON}},
                {EnemyLook.HIVE_GUARD, RankLook.ELITE, 0.38, 0.56, new Status[] {Status.SHIELDED, Status.SPELLPROOF, Status.BLIGHT,
                        Status.SUNDERED, Status.TOLL, Status.CRACKED}},
                {EnemyLook.COCOON, RankLook.SOLDIER, 0.32, 0.625, new Status[] {Status.DAZED, Status.UNRAVELED}},
                {EnemyLook.DRONE, RankLook.SOLDIER, 0.28, 0.665, new Status[] {Status.TOLL}},
                {EnemyLook.DRONE, RankLook.SOLDIER, 0.28, 0.69, new Status[] {Status.CHILLED}},
                {EnemyLook.HORNET, RankLook.SOLDIER, 0.3, 0.72, new Status[] {Status.RESOLVE, Status.EXPOSED}},
                {EnemyLook.DRONE, RankLook.SOLDIER, 0.28, 0.778, new Status[] {}},
                {EnemyLook.DRONE, RankLook.SOLDIER, 0.28, 0.8, new Status[] {}},
                {EnemyLook.LARVA, RankLook.SOLDIER, 0.3, 0.85, new Status[] {Status.TARRED, Status.SINGED}},
                {EnemyLook.DRONE, RankLook.SOLDIER, 0.28, 0.9, new Status[] {Status.IRRADIATED, Status.PRIORITY}},
                {EnemyLook.HIVE_GUARD, RankLook.VETERAN, 0.38, 0.94, new Status[] {Status.FROZEN, Status.TOLL}},
                {EnemyLook.DRONE, RankLook.SOLDIER, 0.28, 0.985, new Status[] {Status.HASTENED}}};
        List<Foe> all = new ArrayList<>();
        for (int i = 0; i < host.length; i++) {
            Object[] h = host[i];
            Foe foe = w.foe((EnemyLook) h[0], (RankLook) h[1], (Double) h[2], w.on(0, (Double) h[3])).with((Status[]) h[4])
                    .hurt(0.3 + 0.7 * ((i * 0.37) % 1));
            all.add(foe);
        }
        all.get(2).shield = 0.7;
        all.get(10).shield = 0.4;
        all.get(10).affixes = 3;
        all.get(3).affixes = 1;
        all.get(5).windUp = 0.55;
        all.get(15).heat = 0.6;
        all.get(16).heat = 0.9;
        double[] guard = w.on(0, 0.2);
        double[] elite = w.on(0, 0.56);
        double[] blast = w.on(0, 0.475);
        double[] tar = w.on(0, 0.85);
        double[] fire = w.on(0, 0.38);
        double[] burnt = w.on(0, 0.79);
        double[][] chained = {w.on(0, 0.665), w.on(0, 0.69), w.on(0, 0.72)};
        w.fromX = 8.5;
        w.fromY = 6.7;
        w.ground.add((g, ox, oy, cell, light, t) -> FireConcepts.ground(g, ox + (fire[0] + 0.5) * cell, oy + (fire[1] + 0.5) * cell,
                0.8, cell, light, FireConcepts.FLAME, t));
        w.ground.add((g, ox, oy, cell, light, t) -> ZoneConcepts.paint(g, ZoneConcepts.Zone.TAR, ox + (tar[0] + 0.5) * cell,
                oy + (tar[1] + 0.5) * cell, 0.8, cell, light, t));
        w.ground.add((g, ox, oy, cell, light, t) -> AbilityConcepts.aura(g, 0.55, false, ox + (guard[0] + 0.5) * cell,
                oy + (guard[1] + 0.5) * cell, 1.6, cell, AbilityConcepts.BOON));
        w.ground.add((g, ox, oy, cell, light, t) -> AbilityConcepts.release(g, AbilityConcepts.Family.WARD, AbilityConcepts.WARD,
                0.45, 1.2, ox + (elite[0] + 0.5) * cell, oy + (elite[1] + 0.5) * cell, cell));
        w.over.add((g, ox, oy, cell, light, t) -> {
            double aim = Math.atan2(burnt[1] + 0.5 - 6.7, burnt[0] + 0.5 - 8.5);
            double sx = ox + 8.5 * cell + Math.cos(aim) * 0.47 * cell;
            double sy = oy + 6.7 * cell + Math.sin(aim) * 0.47 * cell + EffectConcepts.up(0.64, cell);
            FireConcepts.streams(g, List.of(new FireConcepts.Jet(sx, sy, ox + (burnt[0] + 0.5) * cell, oy + (burnt[1] + 0.7) * cell,
                    FireConcepts.FLAME, 0.2, FireConcepts.Bands.CORE)), cell, t, light);
        });
        w.over.add((g, ox, oy, cell, light, t) -> ImpactConcepts.paint(g, ImpactConcepts.Kind.CRYO, 0.3,
                ox + (blast[0] + 0.5) * cell, oy + (blast[1] + 0.5) * cell, cell, light, 1.0, Color.WHITE));
        w.over.add((g, ox, oy, cell, light, t) -> {
            double[][] chain = {{13.5, 6.5, 0.9}, {chained[2][0] + 0.5, chained[2][1] + 0.5, 0.3},
                    {chained[1][0] + 0.5, chained[1][1] + 0.5, 0.3}, {chained[0][0] + 0.5, chained[0][1] + 0.5, 0.3}};
            for (int i = 0; i + 1 < chain.length; i++) {
                ShotConcepts.lightning(g, ox + chain[i][0] * cell, oy + chain[i][1] * cell + EffectConcepts.up(chain[i][2], cell),
                        ox + chain[i + 1][0] * cell, oy + chain[i + 1][1] * cell + EffectConcepts.up(chain[i + 1][2], cell),
                        new Color(0x8496ff), Math.max(1.4, 0.03 * cell), 21 + i, 1);
            }
        });
        w.over.add(bullet(2.5, 4.7, 1.5, 5.5, 0.5, ShotConcepts.Round.CRIT));
        w.over.add(bullet(19.5, 4.7, 18.5, 6.2, 0.5, ShotConcepts.Round.PLAIN));
        w.over.add(stone(12.5, 8.7, 13.2, 10.9, 0.55, "spiked"));
        w.over.add(stone(2.5, 7.7, 1.5, 7.2, 0.5, "plain"));
        w.over.add(shell(16.5, 8.7, 18.5, 7.0, 0.6, ShotConcepts.Shell.NORMAL));
        w.over.add(shell(4.5, 3.7, 1.6, 4.5, 0.5, ShotConcepts.Shell.CRYO));
        w.over.add(curse(5.5, 6.7, 6.5, 6.0, 0.6, ShotConcepts.Hex.BLIGHT));
        w.over.add(missile(14.5, 12.7, 13.6, 11.6, 0.5, "ruby"));
        w.over.add(birds(8, 4, 4, AerieConcepts.Flock.TERNS, TowerConcepts::aerieNest));
        w.over.add(birds(14, 12, 4, AerieConcepts.Flock.EMBERS, TowerConcepts::rubyNest));
        w.over.add(birds(16, 1, 4, AerieConcepts.Flock.CROWS, TowerConcepts::shadeNest));
        w.over.add(birds(19, 9, 2, AerieConcepts.Flock.TERNS, TowerConcepts::aerieNest));
        return w;
    }

    private static double[] at(double x, double y, double heading) {
        return new double[] {x, y, heading};
    }

    // ------------------------------------------------------------------ what flies

    /** A thing {@code s} of the way from ({@code x0}, {@code y0}) to ({@code x1}, {@code y1}), in cells. */
    private static double[] between(double x0, double y0, double x1, double y1, double s) {
        return new double[] {x0 + (x1 - x0) * s, y0 + (y1 - y0) * s};
    }

    private static Layer bullet(double x0, double y0, double x1, double y1, double s, ShotConcepts.Round round) {
        return (g, ox, oy, cell, light, t) -> {
            double[] p = between(x0, y0, x1, y1, s);
            ShotConcepts.bullet(g, round, p[0], p[1], 0.55, x1 - x0, y1 - y0, ox, oy, cell, light);
        };
    }

    private static Layer stone(double x0, double y0, double x1, double y1, double s, String kind) {
        return (g, ox, oy, cell, light, t) -> {
            double[] p = between(x0, y0, x1, y1, s);
            double z = 0.5 + 0.7 * 4 * s * (1 - s) - 0.3 * s;
            ShotConcepts.shadow(g, p[0], p[1], z, 0.05, ox, oy, cell);
            EffectConcepts.paint(g, ox, oy, cell, light, 40, 1, w -> ShotConcepts.stone(w, kind, p[0], p[1], z));
        };
    }

    private static Layer shell(double x0, double y0, double x1, double y1, double s, ShotConcepts.Shell shell) {
        return (g, ox, oy, cell, light, t) -> {
            double heading = Math.atan2(y1 - y0, x1 - x0);
            double high = 1.4;
            double[] p = between(x0, y0, x1, y1, s);
            double z = high * 4 * s * (1 - s) + 0.5 * (1 - s);
            double[] gaps = {0.07, 0.12, 0.19, 0.28};
            double[][] behind = new double[gaps.length][];
            for (int i = 0; i < gaps.length; i++) {
                double b = s - gaps[i];
                double[] q = between(x0, y0, x1, y1, b);
                behind[i] = new double[] {q[0], high * 4 * b * (1 - b) + 0.5 * (1 - b) + 0.04 * i * i, q[1]};
            }
            ShotConcepts.shadow(g, p[0], p[1], z, 0.06, ox, oy, cell);
            ShotConcepts.trail(g, shell, behind, ox, oy, cell, light, t);
            double size = shell == ShotConcepts.Shell.HEAVY || shell == ShotConcepts.Shell.NUKE ? 1.3 : 1;
            double climb = high * 4 * (1 - 2 * s) - 0.5;
            double run = Math.hypot(x1 - x0, y1 - y0);
            double uz = climb / Math.max(0.1, run);
            double len = Math.hypot(1, uz);
            EffectConcepts.paint(g, ox + p[0] * cell, oy + p[1] * cell, cell, light, 46, 1,
                    w -> w.turned(heading, h -> ShotConcepts.shell(h, shell, 0, 0, z, 1 / len, uz / len, size)));
        };
    }

    private static Layer curse(double x0, double y0, double x1, double y1, double s, ShotConcepts.Hex hex) {
        return (g, ox, oy, cell, light, t) -> {
            double[] p = between(x0, y0, x1, y1, s);
            ShotConcepts.curse(g, hex, hex.color, p[0], p[1], 0.55, Math.signum(x1 - x0), t * 2.4, 1, ox, oy, cell, light, 43);
        };
    }

    private static Layer missile(double x0, double y0, double x1, double y1, double s, String kind) {
        return (g, ox, oy, cell, light, t) -> {
            double[] p = between(x0, y0, x1, y1, s);
            double len = Math.hypot(x1 - x0, y1 - y0);
            double ux = (x1 - x0) / len;
            double uy = (y1 - y0) / len;
            Color puff = kind.equals("ruby") ? new Color(0xe8a0a8) : new Color(0xe0f4ff);
            for (int i = 3; i >= 1; i--) {
                double back = 0.18 * i;
                int k = i;
                EffectConcepts.paint(g, ox, oy, cell, light, 50 + i, 0.55 * (1 - i / 4.0), w -> EffectConcepts.puff(w,
                        p[0] - ux * back, p[1] - uy * back, 0.6, 0.03 + 0.012 * k, puff));
            }
            ShotConcepts.shadow(g, p[0], p[1], 0.6, 0.04, ox, oy, cell);
            EffectConcepts.paint(g, ox, oy, cell, light, 55, 1, w -> ShotConcepts.missile(w, kind, p[0], p[1], 0.6, ux, uy));
        };
    }

    private static Layer birds(int col, int row, int tier, AerieConcepts.Flock flock, Function<Pose, TowerConcepts.Nest> nest) {
        return (g, ox, oy, cell, light, t) -> {
            double x = ox + (col + 0.5) * cell;
            double y = oy + (row + 0.5) * cell + cell * 0.2;
            AerieConcepts.flock(g, flock, flock.count(Math.min(3, tier)), x,
                    y + EffectConcepts.up(nest.apply(Pose.at(tier)).top(), cell), y, cell, t + col);
        };
    }

    // ------------------------------------------------------------------ painting a board

    /** One board at {@code zoom} with its top left at ({@code x}, {@code y}), at time {@code t}. */
    private static void draw(Graphics2D g, Wave w, int x, int y, double zoom, double t) {
        double cell = CELL * zoom;
        SceneLight light = w.place.light();
        java.awt.Shape clip = g.getClip();
        g.clipRect(x, y, (int) (w.cols * cell), (int) (w.rows * cell));
        g.setColor(w.place.floor());
        g.fillRect(x, y, (int) (w.cols * cell), (int) (w.rows * cell));
        for (int c = 0; c < w.cols; c++) {
            for (int r = 0; r < w.rows; r++) {
                if ((c + r) % 2 == 0) {
                    g.setColor(mix(w.place.floor(), w.place.far(), 0.18));
                    g.fillRect((int) (x + c * cell), (int) (y + r * cell), (int) Math.ceil(cell), (int) Math.ceil(cell));
                }
            }
        }
        lanes(g, w, x, y, cell, t);
        for (Layer layer : w.ground) {
            layer.paint(g, x, y, cell, light, t);
        }
        for (Foe foe : w.foes) {
            if (foe.selected) {
                SignalConcepts.selectEnemy(g, x + (foe.x + 0.5) * cell, y + (foe.y + 0.5) * cell, cell);
            }
        }
        // what stands, back to front
        record Thing(double depth, Runnable paint) {
        }
        List<Thing> things = new ArrayList<>();
        List<Shape> burning = new ArrayList<>();
        List<Foe> inFire = new ArrayList<>();
        Detail detail = zoom >= 1.5 ? Detail.CAPPED : Detail.BEADS;
        for (Foe foe : w.foes) {
            double ex = x + (foe.x + 0.5) * cell;
            double ey = y + (foe.y + 0.5) * cell;
            things.add(new Thing(ey, () -> {
                if (foe.heat > 0) {
                    burning.add(body(g, foe, ex, ey, cell, light, 0, t));
                    inFire.add(foe);
                } else if (foe.windUp > 0) {
                    body(g, foe, ex, ey, cell, light, foe.windUp, t);
                    AbilityConcepts.windUp(g, ex, ey, cell, light, foe.castColor, foe.windUp, t);
                } else {
                    SignConcepts.enemy(g, foe.look, foe.rank, foe.radius, ex, ey, cell, light, foe.heading, t + foe.x, foe.signs,
                            foe.selected ? Detail.ALL : detail, List.of());
                }
            }));
        }
        int seed = 0;
        for (Stand stand : w.stands) {
            double cx = x + (stand.col() + 0.5) * cell;
            double cy = y + (stand.row() + 0.5) * cell;
            double aim = stand.aim();
            if (Double.isNaN(aim)) {
                Foe near = w.foes.stream().min(Comparator.comparingDouble(f -> Math.hypot(f.x - stand.col(), f.y - stand.row())))
                        .orElseThrow();
                aim = Math.atan2(near.y - stand.row(), near.x - stand.col());
            }
            int s = seed++;
            Pose pose = Pose.at(stand.tier()).aiming(aim).after(0.7 * s);
            boolean jammed = List.of(stand.picks()).contains(Pick.JAMMED);
            boolean blinded = w.blinded.stream().anyMatch(c -> c[0] == stand.col() && c[1] == stand.row());
            Pose picked = stand.picks().length == 0 ? pose : pose.with(stand.picks()[0], stand.picks());
            Pose shown = jammed || blinded ? SignalConcepts.guttering(picked, t + s) : picked;
            things.add(new Thing(cy + cell * 0.2, () -> {
                Being being = stand.design().apply(shown);
                AffineTransform before = g.getTransform();
                g.translate(cx, cy + cell * 0.2);
                BeingPainter.paint(g, being, 0, cell, light, 11 + s);
                g.setTransform(before);
                Shape outline = AffineTransform.getTranslateInstance(cx, cy + cell * 0.2)
                        .createTransformedShape(BeingPainter.contour(being, 0, cell, 11 + s));
                if (jammed) {
                    SignalConcepts.jammed(g, outline, cx, cell, 0.7, SignalConcepts.flare(t + s), t + s);
                } else if (blinded) {
                    SignalConcepts.gutter(g, outline, cell, SignalConcepts.flare(t + s));
                }
            }));
        }
        things.sort(Comparator.comparingDouble(Thing::depth));
        things.forEach(thing -> thing.paint().run());
        // what happens over it: the stream first, so its enemies burn over it
        for (Layer layer : w.over) {
            layer.paint(g, x, y, cell, light, t);
            if (layer == w.over.getFirst()) {
                for (int i = 0; i < burning.size(); i++) {
                    Foe foe = inFire.get(i);
                    FireConcepts.burning(g, burning.get(i), x + w.fromX * cell, y + w.fromY * cell,
                            cell, light, foe.heat, foe.heat * 0.8, FireConcepts.FLAME, true, t + i);
                }
            }
        }
        // the Doom's bites, the head as proposed: over everything round their enemies, under the signals
        for (Foe foe : w.foes) {
            if (foe.bite >= 0) {
                double ex = x + (foe.x + 0.5) * cell;
                double ey = y + (foe.y + 0.5) * cell;
                Shape outline = AffineTransform.getTranslateInstance(ex, ey).createTransformedShape(
                        SignConcepts.contour(foe.look, foe.rank, foe.radius * cell, foe.heading, t + foe.x));
                SignConcepts.doomHead(g, outline, foe.radius * cell, ex, foe.biteStrength, foe.bite, false, 1);
            }
        }
        // the signals over every enemy
        for (Foe foe : w.foes) {
            double ex = x + (foe.x + 0.5) * cell;
            double head = y + (foe.y + 0.5) * cell - foe.radius * 2.1 * cell;
            SignalConcepts.bars(g, ex, head, cell, foe.health, foe.shield, foe.windUp, foe.castColor);
            if (foe.rank.ordinal() > 0) {
                SignalConcepts.rank(g, foe.rank.ordinal(), ex - Math.max(10, 0.31 * cell) - Math.max(5, 0.1 * cell), head + 1,
                        Math.max(10, 0.2 * cell));
            }
            for (int k = 0; k < foe.affixes; k++) {
                Color[] tones = {new Color(0xe86a5a), new Color(0x6ab0e8), new Color(0x9ad86a)};
                SignalConcepts.pip(g, ex + (k - (foe.affixes - 1) / 2.0) * Math.max(6, 0.2 * cell), head - Math.max(5, 0.15 * cell),
                        Math.max(2.5, 0.07 * cell), tones[k], 1);
            }
        }
        g.setClip(clip);
    }

    /** Paints a foe's body alone and returns its outline: one in a stream, or one winding up a cast. */
    private static Shape body(Graphics2D g, Foe foe, double ex, double ey, double cell, SceneLight light, double cast, double t) {
        BeingPose pose = BeingPose.standing(foe.rank).withGait((t * 1.3 + foe.x) % 1);
        if (cast > 0) {
            pose = pose.withCast(cast);
        }
        Being being = EnemyBeings.of(foe.look).drawn(pose);
        AffineTransform before = g.getTransform();
        g.translate(ex, ey);
        BeingPainter.paint(g, being, foe.heading, foe.radius * cell, light, 77);
        g.setTransform(before);
        return AffineTransform.getTranslateInstance(ex, ey).createTransformedShape(BeingPainter.contour(being, foe.heading,
                foe.radius * cell, 77));
    }

    /** The lanes: a band of lighter ground, the dim dash trail along it and a few chevrons travelling it. */
    private static void lanes(Graphics2D g, Wave w, int x, int y, double cell, double t) {
        java.awt.BasicStroke band = new java.awt.BasicStroke((float) (cell * 0.84), java.awt.BasicStroke.CAP_ROUND,
                java.awt.BasicStroke.JOIN_ROUND);
        for (double[][] lane : w.lanes) {
            java.awt.geom.Path2D.Double line = new java.awt.geom.Path2D.Double();
            for (int i = 0; i < lane.length; i++) {
                double px = x + (lane[i][0] + 0.5) * cell;
                double py = y + (lane[i][1] + 0.5) * cell;
                if (i == 0) {
                    line.moveTo(px, py);
                } else {
                    line.lineTo(px, py);
                }
            }
            g.setStroke(band);
            g.setColor(mix(w.place.floor(), Color.WHITE, 0.07));
            g.draw(line);
            Color mark = mix(w.place.lane(), Color.WHITE, 0.25);
            for (double s = 0.005; s < 1; s += 0.5 / length(lane)) {
                double[] p = along(lane, s);
                SignalConcepts.dash(g, x + (p[0] + 0.5) * cell, y + (p[1] + 0.5) * cell, 0.2 * cell, p[2], mark, 0.3);
            }
            for (double s = (t * 0.02) % 0.08; s < 1; s += 0.08) {
                double[] p = along(lane, s);
                SignalConcepts.chevron(g, x + (p[0] + 0.5) * cell, y + (p[1] + 0.5) * cell, 0.28 * cell, p[2],
                        mix(w.place.lane(), Color.WHITE, 0.5), 0.6);
            }
        }
    }

    private static double length(double[][] lane) {
        double total = 0;
        for (int i = 1; i < lane.length; i++) {
            total += Math.hypot(lane[i][0] - lane[i - 1][0], lane[i][1] - lane[i - 1][1]);
        }
        return total;
    }

    /** The point {@code share} of the way along {@code lane}, in cells, and the heading there. */
    private static double[] along(double[][] lane, double share) {
        double left = share * length(lane);
        for (int i = 1; i < lane.length; i++) {
            double dx = lane[i][0] - lane[i - 1][0];
            double dy = lane[i][1] - lane[i - 1][1];
            double step = Math.hypot(dx, dy);
            if (left <= step) {
                return new double[] {lane[i - 1][0] + dx * left / step, lane[i - 1][1] + dy * left / step, Math.atan2(dy, dx)};
            }
            left -= step;
        }
        double[] end = lane[lane.length - 1];
        return new double[] {end[0], end[1], 0};
    }
}
