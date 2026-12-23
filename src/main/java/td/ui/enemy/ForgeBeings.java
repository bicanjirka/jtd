package td.ui.enemy;

import td.ui.being.Being;
import td.ui.being.BeingPainter;
import td.ui.being.BeingPoint;
import td.ui.being.BeingSketch;
import td.ui.being.Face;
import td.ui.render.EnemyLook;
import td.ui.render.RankLook;

import java.awt.Color;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/**
 * The natives of the forge, in iron and fire: dark cast iron, furnace orange and a white-hot heart, dark eyes on
 * whatever burns. Its members: {@link EnemyLook#COLOSSUS}, {@link EnemyLook#MOLTEN_CORE}, {@link EnemyLook#EMBER}.
 */
final class ForgeBeings {

    /**
     * The giant's iron, which what it leaves on the board is cut from too: the light one plane of a piece takes, and its walls
     * from the one in the light to the one in the shade.
     */
    static final Color IRON_TOP = new Color(0xA0958E);
    static final Color IRON_LEFT = new Color(0x5E575B);
    static final Color IRON_MIDDLE = new Color(0x4C464C);
    static final Color IRON_RIGHT = new Color(0x36323A);
    static final Color IRON_HOLLOW = new Color(0x17141A);
    /** The ground plan of a forged block: a square with its corners cut, ahead and across of its middle. */
    private static final double[][] BLOCK = {{1, -0.62}, {1, 0.62}, {0.62, 1}, {-0.62, 1}, {-1, 0.62}, {-1, -0.62}, {-0.62, -1}, {0.62, -1}};
    /** A helm's, its front broad and flat, {@link #FRONT} of its whole breadth. */
    private static final double FRONT = 0.9;
    private static final double[][] HELM = {{1, -FRONT}, {1, FRONT}, {0.7, 1}, {-0.6, 1}, {-1, 0.5}, {-1, -0.5}, {-0.6, -1}, {0.7, -1}};
    private static final int STEAM_PUFFS = 4;
    /** How far up its ball the Core's face looks, in radians: high enough that the board's eye sees both of its eyes from the side. */
    private static final double FACE_UP = 0.74;
    private static final int FACE_CORNERS = 18;
    /** The fire inside the iron, where it shows through the seam of the shell. */
    private static final Color EMBER_SEAM = new Color(200, 84, 36);
    private static final Color FURNACE = new Color(255, 140, 40);
    private static final Color FURNACE_LOW = new Color(150, 66, 34);
    private static final Color WHITE_HOT = new Color(255, 244, 196);
    private static final Color CRUST = new Color(46, 28, 28);
    private static final Color SOOT = new Color(50, 28, 24);
    private static final Color STEAM = new Color(206, 204, 214);

    private ForgeBeings() {
    }

    static Map<EnemyLook, WalkingDesign> designs() {
        return Map.of(
                EnemyLook.COLOSSUS, new WalkingDesign(ForgeBeings::colossus, Gait.of(1.7, 0.14).fine()),
                EnemyLook.MOLTEN_CORE, new WalkingDesign(ForgeBeings::moltenCore, Gait.of(2.4, 0).fine()),
                EnemyLook.EMBER, new WalkingDesign(ForgeBeings::ember, Gait.of(2.4, 0)));
    }

    /**
     * A giant cast in plates of iron: boots, a broad chest over a glowing seam, heavy square fists, a helm whose face is a wide
     * flat mouth of furnace fire, steam off its shoulders. As it stands open its fists spread and the door in its chest swings
     * aside from a hard white-hot opening. Each stop it spends leaves its seam hotter and sheds embers from it as it walks.
     * Emptied, its mouth is dark, two broad cracks glow in its iron and its helm is knocked askew. It dies by giving way to its
     * core, which bursts out of it: nothing of it is left to draw.
     */
    private static Being colossus(BeingPose pose) {
        // What the core bursts out of is drawn where it stands, by the core.
        if (pose.death() > 0) {
            return BeingSketch.smooth().shadow(0.05).done();
        }
        double step = pose.step();
        double sway = 0.06 * step;
        double bob = 0.04 * Math.abs(step);
        ColossusPoses worn = ColossusPoses.numbered(pose.body());
        double cast = Math.max(pose.cast(), worn.open());
        boolean emptied = worn.emptied();
        double spent = emptied ? 1 : (double) worn.spent() / ColossusPoses.MOST_SPENT;
        Color seam = emptied ? FURNACE : BeingPainter.mix(EMBER_SEAM, FURNACE, Math.max(cast, spent));
        BeingSketch b = BeingSketch.smooth();
        b.seated(0, 0, 1, on -> {
            for (int side = -1; side <= 1; side += 2) {
                boot(on, pose.foot(side > 0 ? 0 : 0.5), side);
            }
            forged(on, new double[] {0, sway * 0.5, 0.46 + bob, 0.5, 0.62}, new double[] {0, sway * 0.5, 0.86 + bob, 0.5, 0.66}, IRON_RIGHT, IRON_RIGHT);
            on.cut(new double[] {0, sway * 0.7, 0.84 + bob}, new double[] {0, sway * 0.7, 0.98 + bob}, new double[] {0.76, 0.76},
                    new double[] {0.62, 0.62}, 8, seam);
            forged(on, new double[] {0.12, sway, 0.96 + bob, 0.74, 0.82}, new double[] {-0.12, sway, 1.62 + bob, 0.54, 0.66}, IRON_MIDDLE, tone(0.3));
            // The seam where the plate of its back is riveted to the one of its chest.
            on.facet(IRON_RIGHT, true, 0, 0, 0, List.of(new double[] {-0.4, -0.6 + sway, 1.62 + bob}, new double[] {-0.32, -0.6 + sway, 1.62 + bob},
                    new double[] {-0.32, 0.6 + sway, 1.62 + bob}, new double[] {-0.4, 0.6 + sway, 1.62 + bob}));
            if (!emptied) {
                door(on, cast, sway, bob);
            }
            for (int side = -1; side <= 1; side += 2) {
                arm(on, side, new double[] {0.42 - side * 0.24 * step + 0.2 * cast, 0.92 + 0.22 * cast, 0.92 + bob + 0.7 * cast}, sway, bob);
                if (emptied) {
                    crack(on, side, sway, bob);
                }
            }
            helm(on, emptied, cast, sway, bob);
        });
        for (int i = 0; i < STEAM_PUFFS; i++) {
            double rise = (pose.gait() + (double) i / STEAM_PUFFS) % 1;
            double y = (i % 2 == 0 ? 0.3 : -0.24) + sway;
            b.shed(rise, steam -> steam.halo(-0.62 - 0.7 * rise, y * (1 + 0.6 * rise), 1.8 + 1.2 * rise, 0.3 + 0.3 * rise, STEAM, 0.55 - 0.4 * rise));
        }
        if (spent > 0) {
            for (int side = -1; side <= 1; side += 2) {
                // Where each ember is follows the stride, not a clock.
                double fall = (pose.gait() + (side + 1) * 0.37) % 1;
                double ey = side * 0.3;
                b.shed(fall, ember -> ember.beam(0.74, ey, 0.95 - 0.85 * fall, 0.74, ey, 0.8 - 0.85 * fall, 0.07, WHITE_HOT));
            }
        }
        return b.shadow(1.05).done();
    }

    /** The iron of a plane {@code light} of the way from a lit wall to the lightest top. */
    private static Color tone(double light) {
        return BeingPainter.mix(IRON_LEFT, IRON_TOP, light);
    }

    /**
     * A forged block, upright: its foot and its top as {@code ahead, across, up} of their middle and half how long and how wide
     * they are. Its walls are {@code wall}, those behind darker, its top one light plane.
     */
    private static void forged(BeingSketch b, double[] foot, double[] top, Color wall, Color light) {
        forged(b, BLOCK, foot, top, wall, light);
    }

    private static void forged(BeingSketch b, double[][] plan, double[] foot, double[] top, Color wall, Color light) {
        List<double[]> roof = new ArrayList<>(plan.length);
        double[] middle = {(foot[0] + top[0]) / 2, (foot[1] + top[1]) / 2, (foot[2] + top[2]) / 2};
        for (int i = 0; i < plan.length; i++) {
            double[] here = plan[i];
            double[] next = plan[(i + 1) % plan.length];
            roof.add(on(top, here));
            b.facet(here[0] + next[0] < 0 ? BeingPainter.mix(wall, IRON_RIGHT, 0.6) : wall, true, middle[0], middle[1], middle[2],
                    List.of(on(foot, here), on(foot, next), on(top, next), roof.get(i)));
        }
        b.facet(light, true, middle[0], middle[1], middle[2], roof);
    }

    private static double[] on(double[] level, double[] corner) {
        return new double[] {level[0] + corner[0] * level[3], level[1] + corner[1] * level[4], level[2]};
    }

    /** The Colossus's boot: a dark sole and ankle, its broad cap over the toes the lighter. */
    private static void boot(BeingSketch b, BeingPose.Foot foot, double side) {
        double x = foot.ahead();
        double y = side * 0.42;
        double z = foot.up();
        forged(b, new double[] {x - 0.12, y, z, 0.24, 0.24}, new double[] {x - 0.12, y, z + 0.5, 0.2, 0.22}, IRON_RIGHT, IRON_MIDDLE);
        forged(b, new double[] {x + 0.15, y, z, 0.29, 0.27}, new double[] {x + 0.13, y, z + 0.24, 0.25, 0.24}, IRON_MIDDLE, tone(0.5));
    }

    /** The Colossus's arm, its square fist at {@code fist} (ahead, out and up), and the plate over its shoulder. */
    private static void arm(BeingSketch b, double side, double[] fist, double sway, double bob) {
        double y = side * fist[1] + sway;
        double x = fist[0];
        double z = fist[2];
        b.cut(0, side * 0.8 + sway, 1.4 + bob, 0.2, x - 0.04, y, z + 0.1, 0.17, 6, IRON_RIGHT);
        forged(b, new double[] {x, y, z - 0.26, 0.26, 0.25}, new double[] {x, y, z + 0.24, 0.3, 0.28}, IRON_LEFT, tone(0.6));
        // The knuckles, cut across the fist.
        b.facet(IRON_MIDDLE, true, 0, 0, 0, List.of(new double[] {x + 0.07, y - 0.27, z + 0.24}, new double[] {x + 0.13, y - 0.27, z + 0.24},
                new double[] {x + 0.13, y + 0.27, z + 0.24}, new double[] {x + 0.07, y + 0.27, z + 0.24}));
        forged(b, new double[] {-0.1, side * 0.82 + sway, 1.34 + bob, 0.38, 0.28}, new double[] {-0.12, side * 0.76 + sway, 1.68 + bob, 0.33, 0.22},
                IRON_LEFT, tone(0.6));
    }

    /**
     * The Colossus's helm: a block whose front slopes, so that its mouth of furnace fire, right across it, is a wide one from the
     * side and from the front alike; emptied, dark and knocked askew.
     */
    private static void helm(BeingSketch b, boolean emptied, double cast, double sway, double bob) {
        double x = 0.16;
        double y = sway * 1.3 + (emptied ? 0.12 : 0);
        double z = 1.6 + bob - (emptied ? 0.06 : 0);
        double[] foot = {x + 0.12, y, z, 0.44, 0.44};
        double[] top = {x - 0.12, y, z + 0.52, 0.26, 0.38};
        forged(b, HELM, foot, top, IRON_LEFT, IRON_TOP);
        brow(b, foot, top, new double[] {0.12, 0.8 + 0.1 * cast}, 0.94, emptied ? IRON_HOLLOW : FURNACE);
        if (!emptied) {
            brow(b, foot, top, new double[] {0.28 - 0.06 * cast, 0.64 + 0.1 * cast}, 0.74, WHITE_HOT);
        }
    }

    /** A band across the sloping front of a helm, between two shares of its height, {@code wide} of its breadth. */
    private static void brow(BeingSketch b, double[] foot, double[] top, double[] between, double wide, Color color) {
        List<double[]> corners = new ArrayList<>(4);
        for (double[] corner : new double[][] {{0, -1}, {0, 1}, {1, 1}, {1, -1}}) {
            double up = between[(int) corner[0]];
            double[] low = on(foot, new double[] {1, corner[1] * wide * FRONT});
            double[] high = on(top, new double[] {1, corner[1] * wide * FRONT});
            corners.add(new double[] {low[0] + up * (high[0] - low[0]) + 0.01, low[1] + up * (high[1] - low[1]), low[2] + up * (high[2] - low[2]) + 0.01});
        }
        b.facet(color, true, foot[0] - 1, foot[1], foot[2], corners);
    }

    /** The door in the Colossus's chest: shut, or {@code open} and swung aside from a white-hot opening in an orange frame. */
    private static void door(BeingSketch b, double open, double sway, double bob) {
        if (open <= 0) {
            panel(b, 0.42, new double[] {1.06, 1.56}, sway, bob, IRON_RIGHT);
            panel(b, 0.34, new double[] {1.12, 1.5}, sway, bob, IRON_LEFT);
            return;
        }
        panel(b, 0.54, new double[] {0.98, 1.56}, sway, bob, FURNACE);
        panel(b, 0.4, new double[] {1.08, 1.5}, sway, bob, WHITE_HOT);
        double[][] leaf = {{0.9, 0.54 + sway, 1.02 + bob}, {0.9 + 0.3 * open, 1.04 + sway, 1.02 + bob}, {0.5 + 0.3 * open, 1.04 + sway, 1.66 + bob},
            {0.5, 0.54 + sway, 1.66 + bob}};
        b.facet(tone(0.6), true, 0, 2, 1, List.of(leaf)).facet(IRON_RIGHT, true, 2, 0, 1, List.of(leaf));
    }

    /** A flat piece on the slope of the chest, {@code half} wide to either side, between two heights. */
    private static void panel(BeingSketch b, double half, double[] between, double sway, double bob, Color color) {
        List<double[]> corners = new ArrayList<>(4);
        for (double[] corner : new double[][] {{-half, between[0]}, {half, between[0]}, {half, between[1]}, {-half, between[1]}}) {
            corners.add(new double[] {1.53 - 0.667 * corner[1], corner[0] + sway, corner[1] + bob});
        }
        b.facet(color, true, 0, 0, 1, corners);
    }

    /** A broad jagged crack across the plate over the shoulder of its {@code side}, from the chest to the plate's outer edge, glowing. */
    private static void crack(BeingSketch b, double side, double sway, double bob) {
        // Ahead, out and up of the body's middle, and how wide it gapes there.
        double[][] path = {{0.16, 0.42, 1.63, 0.02}, {-0.06, 0.62, 1.69, 0.1}, {-0.02, 0.8, 1.69, 0.11}, {-0.24, 0.96, 1.69, 0.08}, {-0.2, 1.08, 1.36, 0.02}};
        for (int i = 0; i + 1 < path.length; i++) {
            double[] p = path[i];
            double[] q = path[i + 1];
            b.facet(FURNACE, true, 0, 0, 0, List.of(new double[] {p[0] - p[3], side * p[1] + sway, p[2] + bob}, new double[] {q[0] - q[3], side * q[1] + sway, q[2] + bob},
                    new double[] {q[0] + q[3], side * q[1] + sway, q[2] + bob}, new double[] {p[0] + p[3], side * p[1] + sway, p[2] + bob}));
        }
    }

    /**
     * What the Colossus melts into: a white-hot heart with two slanted cuts for eyes in a dark crust, three tall tongues of
     * flame out of its crown that lean back the faster its hurt drives it. The crust breaks away plate by plate as it is hurt, and
     * the fire under it shows. It dies by going out: the flames sink and it cools to dark crust as it settles.
     */
    private static Being moltenCore(BeingPose pose) {
        double gone = pose.death();
        MoltenCorePoses worn = MoltenCorePoses.numbered(pose.body());
        double live = 1 - gone;
        double lean = 0.12 + 0.5 * worn.leaning();
        Color fire = BeingPainter.mix(BeingPainter.mix(new Color(229, 123, 64), new Color(254, 177, 67), worn.leaning()), CRUST, gone);
        Color flame = BeingPainter.mix(new Color(244, 146, 67), CRUST, gone);
        Color tip = BeingPainter.mix(new Color(255, 216, 112), CRUST, gone);
        Color heart = BeingPainter.mix(WHITE_HOT, FURNACE_LOW, gone);
        double z = 0.96;
        double r = 0.78;
        BeingSketch b = BeingSketch.smooth();
        b.seated(0, 0, z, on -> {
            // Its dark rim parts the hot face from a pool as hot, whichever way it walks.
            on.lamp(0, 0, z, r + 0.07, CRUST)
                    .head(0, 0, z, r, fire, Face.hooded(heart, 0.72, Face.Eyes.glowing(0, 0, 1.1, SOOT)));
            crust(on, z, r + 0.02, live > 0.5 ? worn.lean() : 0);
            features(on, z, r + 0.01, heart);
            on.lamp(-0.4, 0, z + 0.34, 0.36 * live, flame);
            // Each tongue: where it rises from (x, y, height over the middle), where its point leans to, how tall it stands, its phase
            // in the flicker. No two rise or lean the same way, so that they stand apart from wherever they are seen.
            double[][] tongues = {{-0.2, 0.32, 0.5, 0.3, 0.26, 1.2, 0.33}, {-0.26, -0.34, 0.5, 0.08, -0.36, 1.35, 0.66}, {-0.5, 0.02, 0.4, -0.24, 0.1, 1.7, 0}};
            for (double[] t : tongues) {
                double flicker = Math.sin(2 * Math.PI * (pose.gait() + t[6]));
                double tall = (t[5] + 0.12 * flicker) * live;
                flame(on, new double[] {t[0], t[1], z + t[2], 0.32}, new double[] {t[0] + (t[3] - lean * tall) * live, t[1] + t[4] + 0.12 * flicker, z + t[2] + tall},
                        new Color[] {flame, tip});
            }
        });
        return b.shadow(0.9).sinking(gone);
    }

    /**
     * The Core's face on a ball of {@code r} at {@code z}: a whole oval of its {@code heart}, over what crust reaches there, and two broad
     * cuts in it for eyes, slanted down to its middle and pointed as no round eye is.
     */
    private static void features(BeingSketch b, double z, double r, Color heart) {
        List<double[]> oval = new ArrayList<>(FACE_CORNERS);
        for (int i = 0; i < FACE_CORNERS; i++) {
            double a = 2 * Math.PI * i / FACE_CORNERS;
            oval.add(onBall(z, r, new double[] {0, FACE_UP}, 0.58 * Math.cos(a), 0.44 * Math.sin(a)));
        }
        b.facet(heart, true, 0, 0, z, oval);
        for (int side = -1; side <= 1; side += 2) {
            List<double[]> cut = new ArrayList<>(4);
            for (double[] corner : new double[][] {{0.07, -0.12}, {0.28, -0.08}, {0.41, 0.15}, {0.19, 0.12}}) {
                cut.add(onBall(z, r, new double[] {0, FACE_UP}, side * corner[0], corner[1]));
            }
            b.facet(SOOT, true, 0, 0, z, cut);
        }
    }

    /** A place on a ball of {@code r} at {@code z}: {@code across} and {@code rise}, in its radii, of the point {@code at} radians round it and up it. */
    private static double[] onBall(double z, double r, double[] at, double across, double rise) {
        double ahead = Math.sqrt(Math.max(0, 1 - across * across - rise * rise));
        double level = ahead * Math.cos(at[1]) - rise * Math.sin(at[1]);
        return new double[] {r * (level * Math.cos(at[0]) - across * Math.sin(at[0])), r * (level * Math.sin(at[0]) + across * Math.cos(at[0])),
            z + r * (ahead * Math.sin(at[1]) + rise * Math.cos(at[1]))};
    }

    /** The plates of crust on a ball of {@code r} at {@code z}, but for those {@code hurt} steps of hurt broke off. */
    private static void crust(BeingSketch b, double z, double r, int hurt) {
        // Each plate: where it lies round the ball and up it, in degrees, how large, and the hurt that breaks it off.
        double[][] plates = {{84, 24, 0.48, 2}, {-84, 24, 0.48, 1}, {128, 22, 0.46, 1}, {-128, 22, 0.46, 3}, {180, 20, 0.5, 2}, {92, 66, 0.44, 3},
            {-92, 66, 0.44, 2}, {150, 58, 0.36, 3}, {-150, 58, 0.36, 9}, {84, -8, 0.42, 9}, {-84, -8, 0.42, 9}, {150, -14, 0.44, 9}, {-150, -14, 0.44, 9}};
        double[] uneven = {1, 0.84, 1.06, 0.9, 1.04, 0.8};
        for (double[] plate : plates) {
            if (hurt >= plate[3]) {
                continue;
            }
            double[] at = {Math.toRadians(plate[0]), Math.toRadians(plate[1])};
            List<double[]> corners = new ArrayList<>(uneven.length);
            for (int i = 0; i < uneven.length; i++) {
                double a = 2 * Math.PI * i / uneven.length + plate[0];
                corners.add(onBall(z, r, at, plate[2] * uneven[i] * Math.cos(a), plate[2] * uneven[i] * Math.sin(a)));
            }
            b.flatFacet(CRUST, new BeingPoint(0, 0, z), corners);
        }
    }

    /**
     * A tiny flame with a hot pale face, its tongue swept up and back behind it as it darts. Its rank feeds it: a hotter collar to
     * either side, a wider one and narrowed eyes, then a tongue that rears up and licks over, its end a hot gold on a Champion. It
     * dies by going out.
     */
    private static Being ember(BeingPose pose) {
        double gone = pose.death();
        double live = 1 - 0.6 * gone;
        double wave = Math.sin(pose.phase(1));
        Color ash = new Color(78, 68, 66);
        Color body = BeingPainter.mix(new Color(249, 160, 64), ash, gone);
        Color flame = BeingPainter.mix(new Color(225, 115, 71), ash, gone);
        Color hot = BeingPainter.mix(new Color(255, 224, 130), ash, gone);
        double z = 0.5;
        BeingSketch b = BeingSketch.smooth().hover(pose.hover());
        b.seated(0, 0, z, on -> {
            if (pose.atLeast(RankLook.SOLDIER)) {
                double out = pose.ranked(0, 0.44, 0.58, 0.58, 0.58);
                double thick = pose.ranked(0, 0.24, 0.3, 0.3, 0.3) * live;
                on.limb(-0.1, -out, z, thick, -0.1, out, z, thick, hot);
            }
            on.head(0.12, 0, z, 0.58 * (1 - 0.3 * gone), body, Face.hooded(hot, 0.78,
                    Face.Eyes.dark(0.18, 0.5, 0.4, SOOT).narrowed(pose.atLeast(RankLook.VETERAN))));
            tongue(on, pose, z, live, wave, new Color[] {flame, hot});
            AffixLooks.onBack(on, pose, new double[] {-0.42, 0, z + 0.42}, 0.6, 0.26, 0.36);
            AffixLooks.onHead(on, pose, 0.1, 0, z + 0.08, 0.5);
        });
        return b.shadow(0.34 * live).done();
    }

    /** The Ember's tongue of flame behind its head, its tip flicking from side to side. */
    private static void tongue(BeingSketch b, BeingPose pose, double z, double live, double wave, Color[] tones) {
        double high = pose.ranked(1.1, 1.1, 1.1, 1.65, 2.5) * live;
        if (pose.atLeast(RankLook.ELITE)) {
            for (int side = -1; side <= 1; side += 2) {
                flame(b, new double[] {-0.26, side * 0.26, z + 0.2, 0.28 * live}, new double[] {-0.62, side * (0.74 + 0.1 * wave), z + 0.62 * high}, tones);
            }
        }
        flame(b, new double[] {-0.18, 0, z + 0.18, 0.44 * live}, new double[] {-0.98, 0.2 * wave, z + high}, tones);
    }

    /** A tongue of flame from {@code root}, thick there, bowing back to its point, a hotter one in it. */
    private static void flame(BeingSketch b, double[] root, double[] point, Color[] tones) {
        double[] bow = {root[0] + 0.7 * (point[0] - root[0]), root[1] + 0.36 * (point[1] - root[1]), root[2] + 0.44 * (point[2] - root[2])};
        b.bend(root, new double[] {bow[0], bow[1], bow[2], 0.62 * root[3]}, new double[] {point[0], point[1], point[2], 0.01}, tones[0], 0, tones[0])
                .flow(root[0] + 0.2 * (bow[0] - root[0]), root[1] + 0.2 * (bow[1] - root[1]), root[2] + 0.2 * (bow[2] - root[2]), 0.32 * root[3],
                        bow[0], bow[1], bow[2], 0.03, tones[1]);
    }
}
