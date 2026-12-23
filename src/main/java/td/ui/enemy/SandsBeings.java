package td.ui.enemy;

import td.ui.being.Being;
import td.ui.being.BeingSketch;
import td.ui.being.Face;
import td.ui.render.EnemyLook;
import td.ui.render.RankLook;

import java.awt.Color;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/**
 * The natives of the sands, made of the hour itself: warm sand, brass, and pale blue glass, with the same dark eyes;
 * each holds sand in glass or sheds it as it goes. Its members: {@link EnemyLook#SANDLING}, {@link EnemyLook#TIMEKEEPER},
 * {@link EnemyLook#GLASS_SENTINEL}, {@link EnemyLook#REAVER}, {@link EnemyLook#KEEPER}.
 */
final class SandsBeings {

    private static final Color SAND = new Color(225, 190, 120);
    private static final Color SAND_DEEP = new Color(190, 150, 88);
    private static final Color SAND_PALE = new Color(250, 226, 170);
    /** The Keeper's sand, and the level top of it. */
    private static final Color SAND_GOLD = new Color(232, 180, 90);
    private static final Color SAND_LEVEL = new Color(255, 217, 138);
    private static final Color BRASS = new Color(205, 170, 95);
    private static final Color BRASS_DEEP = new Color(150, 112, 56);
    private static final Color BRASS_PALE = new Color(238, 210, 142);
    private static final Color CASE = new Color(176, 136, 70);
    private static final Color DIAL = new Color(250, 248, 238);
    private static final Color GLASS = new Color(170, 228, 240);
    private static final Color GLASS_LIGHT = new Color(236, 250, 255);
    private static final Color GLASS_DEEP = new Color(92, 158, 184);
    private static final Color GLASS_DARK = new Color(52, 104, 130);
    private static final Color FLAME = new Color(255, 240, 190);
    private static final Color HIDE = new Color(205, 146, 66);
    private static final Color HIDE_LIT = new Color(222, 168, 88);
    private static final Color HIDE_DEEP = new Color(146, 96, 44);
    private static final Color MANE = new Color(228, 180, 106);
    private static final Color HIDE_PALE = new Color(244, 214, 152);
    private static final Color HORN = new Color(228, 198, 132);
    private static final Color GOLD = new Color(240, 200, 90);
    /** The sands' eyes, the same on every native. */
    private static final Color EYES = new Color(48, 34, 26);
    private static final Color GLINT = new Color(255, 255, 255);
    /** The way the Timekeeper's dial looks: up to the eye and a little ahead, so that it is a clock from behind too. */
    private static final double[] LOOKS = {0.42, 0, 0.907};
    private static final int EYE_CORNERS = 12;
    /** How high the waist of the Keeper's glass is, and how many grains are on their way through it. */
    private static final double WAIST = 2;
    private static final int GRAINS = 3;

    private SandsBeings() {
    }

    static Map<EnemyLook, WalkingDesign> designs() {
        return Map.of(
                EnemyLook.SANDLING, new WalkingDesign(SandsBeings::sandling, Gait.of(1.2, 0.14)),
                EnemyLook.TIMEKEEPER, new WalkingDesign(SandsBeings::timekeeper, Gait.of(1.4, 0.16).fine()),
                EnemyLook.GLASS_SENTINEL, new WalkingDesign(SandsBeings::sentinel, Gait.of(1.4, 0.12).fine()),
                EnemyLook.REAVER, new WalkingDesign(SandsBeings::reaver, Gait.of(1.6, 0.16).fine()),
                EnemyLook.KEEPER, new WalkingDesign(SandsBeings::keeper, Gait.of(1.2, 0.12).fine()));
    }

    private static Face sandsFace(BeingPose pose, double size, double spread, double lift) {
        return Face.bare(Face.Eyes.dark(size, spread, lift, EYES).narrowed(pose.atLeast(RankLook.VETERAN)));
    }

    /** A grain of {@code r} falling from {@code (x, y, z)} to the ground, {@code phase} of the way, drifting {@code drift} on it. */
    private static void grain(BeingSketch b, double phase, double x, double y, double z, double drift, double r, Color color) {
        double fall = phase % 1;
        b.shed(fall, grain -> grain.ball(x + drift * fall, y, Math.max(r, z * (1 - fall * fall)), r, color));
    }

    /** Glass broken into shards round {@code (0, 0, z)}, flung {@code reach} out and fallen as it goes. */
    private static void shards(BeingSketch b, double gone, double z, double reach, int count, double size) {
        double fall = Math.min(1, 1.8 * gone);
        for (int i = 0; i < count; i++) {
            double a = 2 * Math.PI * (i + 0.3 * (i % 3)) / count + 0.4;
            double far = reach * (0.3 + 0.7 * fall) * (0.8 + 0.25 * (i % 3));
            double up = Math.max(size * 0.5, z * (0.5 + 0.25 * (i % 3)) * (1 - fall));
            double x = far * Math.cos(a);
            double y = far * Math.sin(a);
            double turn = a + 1.4 + 0.9 * (i % 2);
            double piece = size * (0.7 + 0.2 * (i % 2));
            double tipX = x + 2.6 * piece * Math.cos(turn);
            double tipY = y + 2.6 * piece * Math.sin(turn);
            double wideX = -piece * Math.sin(turn);
            double wideY = piece * Math.cos(turn);
            b.facet(i % 2 == 0 ? GLASS : GLASS_LIGHT, true, x, y, up - 1, List.of(new double[] {x + wideX, y + wideY, up},
                    new double[] {x - 0.6 * wideX, y - 0.6 * wideY, up}, new double[] {tipX, tipY, up + piece * 0.4 * (1 - fall)}));
        }
    }

    /**
     * A small crown round {@code (x, y, z)}, {@code reach} wide, open over the brow, its points
     * {@code point} thick at their feet.
     */
    private static void crown(BeingSketch b, double x, double y, double z, double reach, double point, Color color) {
        for (int i = 1; i < 4; i++) {
            double a = 2 * Math.PI * i / 5 + Math.PI / 5;
            double c = Math.cos(a);
            double s = Math.sin(a);
            b.limb(x + reach * c, y + reach * s, z, point, x + (reach + point) * c, y + (reach + point) * s, z + point * 3,
                    point * 0.25, color);
        }
    }

    /**
     * A tiny heap of loose sand with two eyes and a crest blown back off its top, running over its own spilling foot and
     * shedding grains. Its rank heaps more sand there: a mound with a pale top, then a higher and wider one and
     * narrowed eyes. It dies by slumping into a pile.
     */
    private static Being sandling(BeingPose pose) {
        double gone = pose.death();
        BeingSketch b = BeingSketch.smooth();
        double sway = 0.05 * pose.step();
        double bob = 0.06 * Math.abs(pose.step());
        double low = 1 - 0.62 * gone;
        double wide = 1 + 0.35 * gone;
        b.seated(0, 0, 0.5, on -> {
            for (int side = -1; side <= 1; side += 2) {
                BeingPose.Foot foot = pose.foot(side > 0 ? 0 : 0.5);
                on.ball(0.12 + foot.ahead() * (1 - gone), side * 0.36, 0.14 + foot.up(), 0.2, SAND_DEEP);
            }
            on.limb(-0.24, -0.4 * wide, 0.2, 0.36, -0.24, 0.4 * wide, 0.2, 0.36, SAND_DEEP).ball(-0.6 * wide, -0.12, 0.2, 0.3, SAND_DEEP);
            crest(on, pose, sway, bob, low);
            on.head(0.08, sway * 0.4, (0.68 + bob) * low, 0.6 * wide, SAND, sandsFace(pose, 0.17, 0.46, 1));
            AffixLooks.onBack(on, pose, new double[] {-0.46, sway, (1.2 + bob) * low}, 0.5, 0.3, 0.32);
            AffixLooks.onHead(on, pose, -0.2, sway * 0.4, (0.94 + bob) * low, 0.46);
        });
        if (gone == 0) {
            // Short of its bar, which hangs close behind one that walks up the screen.
            grain(b, pose.gait(), -0.68, 0.46, 0.5, -0.12, 0.14, SAND);
            grain(b, pose.gait() + 0.5, -0.68, -0.4, 0.5, -0.12, 0.14, SAND);
        }
        return b.shadow(0.78 + 0.3 * gone).done();
    }

    /** What the wind blows back off its top: one slumped drift of loose sand, or the heap of a higher rank. */
    private static void crest(BeingSketch b, BeingPose pose, double sway, double bob, double low) {
        double thick = pose.ranked(0, 0.33, 0.42, 0.42, 0.42);
        if (thick > 0) {
            heap(b, thick, pose.ranked(0, 0.34, 0.44, 0.44, 0.44), sway, (pose.ranked(0, 0.98, 1.16, 1.16, 1.16) + bob) * low, low);
            return;
        }
        b.bend(new double[] {-0.2, sway * 0.4, (0.8 + bob) * low, 0.46}, new double[] {-0.52, sway, (0.8 + bob) * low, 0.32},
                new double[] {-0.96, sway * 2, (0.6 + bob) * low, 0.18}, SAND, 0, SAND);
    }

    /**
     * Sand piled up behind the head, {@code thick} through, {@code wide} to either side and up to {@code top}: one blunt mound,
     * pale on top and unlike on its two sides, for two alike would be ears; its back edge slips in clods and grains leave it.
     */
    private static void heap(BeingSketch b, double thick, double wide, double sway, double top, double low) {
        double back = -0.6 - 0.9 * thick;
        b.ball(-0.52, sway + 1.15 * wide, top - 0.5 * low, 0.85 * thick, SAND)
                .bend(new double[] {-0.3, sway - 1.2 * wide, top - 0.45 * low, 0.9 * thick}, new double[] {-0.5, sway - 0.2 * wide, top - 0.14 * low, 1.15 * thick},
                        new double[] {back, sway + 0.45 * wide, top - 0.5 * low, 0.8 * thick}, SAND, 0, SAND)
                .ball(back + 0.06, sway - 0.7 * wide, top - 0.46 * low, 0.5 * thick, SAND)
                .bend(new double[] {-0.36, sway - 0.8 * wide, top - 0.2 * low, 0.6 * thick}, new double[] {-0.5, sway - 0.1 * wide, top + 0.02, 0.88 * thick},
                        new double[] {back + 0.1, sway + 0.4 * wide, top - 0.26 * low, 0.58 * thick}, SAND_PALE, 0, SAND_PALE)
                .ball(-0.6, sway + 1.1 * wide, top - 0.3 * low, 0.36 * thick, SAND_PALE)
                .ball(back - 0.12, sway + 1.2 * wide, top - 0.3 * low, 0.085, SAND_PALE).ball(back, sway - 1.3 * wide, top - 0.3 * low, 0.075, SAND_PALE);
    }

    /**
     * A little clockwork figure whose head is a brass alarm clock: its dial is its face, with two dark eyes on it,
     * tilted up to the eye; its hands ticking with the stride and spinning back as it winds up a rewind; a
     * winding key turns on its back. Its rank grows the clock's bells: small ones, larger ones over narrowed eyes, then great
     * ones spread to its sides, clear of its badge, with a hammer between them, gold on a Champion.
     */
    private static Being timekeeper(BeingPose pose) {
        double cast = pose.cast();
        double bob = 0.05 * Math.abs(pose.step()) + 0.1 * cast;
        BeingSketch b = BeingSketch.smooth();
        double turn = pose.phase(1) / 2 - 2 * Math.PI * cast;
        double kz = 1.3 + bob;
        b.seated(0, 0, 1.3, on -> {
            on.flow(-0.4, 0, kz, 0.08, -0.7, 0, kz, 0.07, BRASS_DEEP).plate(-0.82, 0, kz, new double[] {0, 0.22 * Math.cos(turn), 0.22 * Math.sin(turn)},
                    new double[] {-0.12, 0, 0}, 0.8, BRASS_PALE, BRASS_PALE);
            for (int side = -1; side <= 1; side += 2) {
                BeingPose.Foot foot = pose.foot(side > 0 ? 0 : 0.5);
                on.ball(0.06 + foot.ahead(), side * 0.3, 0.17 + foot.up(), 0.2, BRASS_DEEP);
            }
            on.ball(-0.02, 0, 0.56 + bob, 0.46, CASE);
            clock(on, pose, 1.2 + bob);
        });
        if (cast > 0) {
            b.halo(0.3, 0, 1.5 + bob, 0.6 + 0.9 * cast, GLASS, 0.3 + 0.35 * cast);
        }
        return b.shadow(0.7).sinking(pose.death());
    }

    /** The clock that is the Timekeeper's head, its middle {@code z} up. */
    private static void clock(BeingSketch b, BeingPose pose, double z) {
        for (int side = -1; side <= 1; side += 2) {
            bell(b, pose, side, z);
        }
        b.ball(0, 0, z, 0.6, BRASS);
        AffixLooks.onBack(b, pose, new double[] {-0.52, 0, z + 0.4}, 0.85, 0.26, 0.36);
        disc(b, dial(z, 0, 0, 0.3), 0.66, BRASS_DEEP);
        disc(b, dial(z, 0, 0, 0.33), 0.55, DIAL);
        // Both hang below the eyes: up between them they would be one dark star with them.
        double tick = 0.3 * Math.sin(pose.phase(1)) - 4 * Math.PI * pose.cast();
        hand(b, z, 0.34 * tick + 2.3, 0.24, 0.045);
        hand(b, z, tick + 3.9, 0.36, 0.035);
        boolean fierce = pose.atLeast(RankLook.VETERAN);
        for (int side = -1; side <= 1; side += 2) {
            eye(b, z, side, fierce);
        }
        // Over the top of the dial, its brim short of the eyes: further back it is a thing stuck on the clock, not worn.
        double[] brow = dial(z, 0, 0.36, 0);
        AffixLooks.onHead(b, pose, brow[0], 0, brow[2], 0.52);
    }

    /** An eye laid on the dial, so that it narrows with it as the clock turns away; a fierce one is cut flat along its slanted lid. */
    private static void eye(BeingSketch b, double z, int side, boolean fierce) {
        double slant = fierce ? 0.5 * side : 0;
        double lid = fierce ? 0.03 : 1;
        spot(b, z, side, slant, lid, new double[] {0, 0, 0.14, 0.17}, EYES);
        spot(b, z, side, slant, lid, new double[] {-0.05, -0.02, 0.045, 0.045}, GLINT);
    }

    /** A round of an eye at {@code place} (aside, up, half its width, half its height) of its middle, none of it over {@code lid}. */
    private static void spot(BeingSketch b, double z, int side, double slant, double lid, double[] place, Color color) {
        List<double[]> edge = new ArrayList<>(EYE_CORNERS);
        for (int i = 0; i < EYE_CORNERS; i++) {
            double a = 2 * Math.PI * i / EYE_CORNERS;
            double x = place[0] + place[2] * Math.cos(a);
            double y = Math.min(lid, place[1] + place[3] * Math.sin(a));
            edge.add(dial(z, side * 0.29 + x * Math.cos(slant) - y * Math.sin(slant), 0.12 + x * Math.sin(slant) + y * Math.cos(slant), 0.36));
        }
        b.facet(color, true, 0, 0, z, edge);
    }

    private static void bell(BeingSketch b, BeingPose pose, int side, double z) {
        double size = pose.ranked(0, 0.17, 0.23, 0.26, 0.29);
        if (size == 0) {
            return;
        }
        double risen = pose.ranked(0, 0.56, 0.6, 0.32, 0.28);
        double aside = pose.ranked(0, 0.46, 0.48, 0.68, 0.7);
        double[] root = dial(z, side * 0.5 * aside, 0.5 * risen, -0.1);
        double[] at = dial(z, side * aside, risen, -0.1);
        double[] nut = dial(z, side * (aside + aside * size), risen + risen * size, -0.1);
        b.flow(root[0], root[1], root[2], 0.07, at[0], at[1], at[2], 0.07, BRASS_DEEP).ball(at[0], at[1], at[2], size, BRASS_PALE)
                .ball(nut[0], nut[1], nut[2], 0.34 * size, BRASS_DEEP);
        if (pose.atLeast(RankLook.ELITE) && side > 0) {
            double[] foot = dial(z, 0, 0.5, -0.1);
            double[] top = dial(z, 0, 0.74, -0.1);
            b.flow(foot[0], foot[1], foot[2], 0.05, top[0], top[1], top[2], 0.05, BRASS_DEEP)
                    .ball(top[0], top[1], top[2], 0.13, pose.atLeast(RankLook.CHAMPION) ? GOLD : BRASS_DEEP);
        }
    }

    /** A place on the clock whose middle is {@code z} up: {@code right} and {@code up} its dial and {@code out} before it. */
    private static double[] dial(double z, double right, double up, double out) {
        return new double[] {LOOKS[0] * out - LOOKS[2] * up, right, z + LOOKS[2] * out + LOOKS[0] * up};
    }

    private static void disc(BeingSketch b, double[] at, double r, Color color) {
        b.plate(at[0], at[1], at[2], new double[] {0, r, 0}, new double[] {-LOOKS[2] * r, 0, LOOKS[0] * r}, 1, color, color);
    }

    /** One hand of the clock whose middle is {@code z} up, {@code angle} from its twelve and {@code half} wide either side. */
    private static void hand(BeingSketch b, double z, double angle, double length, double half) {
        double s = Math.sin(angle);
        double c = Math.cos(angle);
        b.facet(CASE, true, 0, 0, z, List.of(dial(z, half * (c - s), -half * (s + c), 0.35), dial(z, half * (-c - s), half * (s - c), 0.35),
                dial(z, length * s - half * c, length * c + half * s, 0.35), dial(z, length * s + half * c, length * c - half * s, 0.35)));
    }

    /**
     * A standing guard of pale blue glass, broad in the shoulder, a light held in its chest, two dark eyes in a round
     * head. Its rank grows a fan of cut glass off its shoulders: two short blades, four, then long ones standing up behind its
     * head; a Champion's light is gold. It dies by breaking into shards.
     */
    private static Being sentinel(BeingPose pose) {
        double gone = pose.death();
        BeingSketch b = BeingSketch.smooth();
        Color light = pose.atLeast(RankLook.CHAMPION) ? GOLD : FLAME;
        if (gone > 0) {
            shards(b, gone, 1.2, 1.0, 9, 0.24);
            b.lamp(0, 0, Math.max(0.2, 1.05 * (1 - 1.6 * gone)), 0.24 * (1 - 0.5 * gone), light);
            double fallen = Math.min(1, 1.6 * gone);
            AffixLooks.onShoulders(b, pose, new double[] {-0.1 - 0.3 * gone, 0, 1.68 - 1.5 * fallen}, 0.64 + 0.3 * gone, 0.24, 0.2);
            AffixLooks.onHead(b, pose, 0.4 * gone, 0, 2.2 - 1.9 * fallen, 0.42);
            return b.shadow(0.9).done();
        }
        double sway = 0.04 * pose.step();
        double bob = 0.04 * Math.abs(pose.step());
        b.seated(0, 0, 1, on -> {
            for (int side = -1; side <= 1; side += 2) {
                BeingPose.Foot foot = pose.foot(side > 0 ? 0 : 0.5);
                on.limb(0, side * 0.26, 0.6, 0.2, 0.04 + foot.ahead(), side * 0.32, 0.22 + foot.up(), 0.25, GLASS_DEEP);
            }
            fan(on, pose, sway, bob);
            for (int side = -1; side <= 1; side += 2) {
                double swing = 0.14 * pose.step() * side;
                on.cut(0, side * 0.6 + sway, 1.34 + bob, 0.18, 0.2 - swing, side * 0.68 + sway, 0.62 + bob, 0.15, 5, GLASS);
            }
            on.cut(new double[] {0, 0, 0.45 + bob}, new double[] {0, sway, 1.4 + bob}, new double[] {0.48, 0.6}, new double[] {0.42, 0.46}, 8, GLASS_DEEP);
            // Two hard planes of light, one ahead and one behind on the other side, so that each side shows one.
            for (int side = -1; side <= 1; side += 2) {
                on.facet(GLASS_LIGHT, true, 0, 0, 0.9, List.of(new double[] {side * 0.36, side * 0.2, 0.5 + bob}, new double[] {side * 0.22, side * 0.4, 0.5 + bob},
                        new double[] {side * 0.24, side * 0.52 + sway, 1.4 + bob}, new double[] {side * 0.42, side * 0.26 + sway, 1.4 + bob}));
            }
            for (int side = -1; side <= 1; side += 2) {
                on.cut(-0.06, sway + side * 0.1, 1.42 + bob, 0.27, -0.06, sway + side * 0.72, 1.32 + bob, 0.18, 5, GLASS_DEEP);
            }
            on.ball(0.3, sway * 0.6, 0.86 + bob, 0.27, GLASS_DARK).flow(0.34, sway * 0.6, 0.78 + bob, 0.17, 0.22, sway * 0.6, 1.3 + bob, 0.03, light);
            // Its light shines through its back too.
            on.facet(light, true, 0, 0, 0.9, List.of(new double[] {-0.44, 0, 0.62 + bob}, new double[] {-0.44, 0.17, 0.86 + bob}, new double[] {-0.36, 0, 1.36 + bob},
                    new double[] {-0.44, -0.17, 0.86 + bob}));
            AffixLooks.onShoulders(on, pose, new double[] {-0.04, sway, 1.68 + bob}, 0.64, 0.24, 0.2);
            on.head(-0.02, sway * 1.4, 2.16 + bob, 0.46, GLASS,
                    sandsFace(pose, 0.14, 0.5, 0.36));
            on.facet(GLASS_LIGHT, true, -0.02, sway * 1.4, 2.16 + bob, List.of(onRound(sway * 1.4, bob, 0.9, 0.86), onRound(sway * 1.4, bob, 1.1, 1.3),
                    onRound(sway * 1.4, bob, 2.5, 1.3), onRound(sway * 1.4, bob, 2.2, 0.86)));
            AffixLooks.onHead(on, pose, -0.04, sway * 1.4, 2.2 + bob, 0.42);
        });
        return b.shadow(0.8).done();
    }

    /** A place on the Sentinel's round head, {@code yaw} round from its face and {@code lift} up. */
    private static double[] onRound(double y, double bob, double yaw, double lift) {
        double r = 0.45;
        return new double[] {-0.02 + r * Math.cos(yaw) * Math.cos(lift), y + r * Math.sin(yaw) * Math.cos(lift), 2.16 + bob + r * Math.sin(lift)};
    }

    /** The blades of cut glass that stand off the Sentinel's shoulders. */
    private static void fan(BeingSketch b, BeingPose pose, double sway, double bob) {
        for (int side = -1; side <= 1; side += 2) {
            blade(b, side * 0.86, pose.ranked(0, 0.88, 1, 1.2, 1.4), sway, bob);
            blade(b, side * 0.4, pose.ranked(0, 0, 1.1, 1.5, 1.85), sway, bob);
        }
    }

    private static void blade(BeingSketch b, double aside, double length, double sway, double bob) {
        if (length == 0) {
            return;
        }
        double[] root = fanned(aside, 0.2, sway, bob);
        double[] waist = fanned(aside, 0.66 * length, sway, bob);
        double[] tip = fanned(aside, length, sway, bob);
        b.cut(root[0], root[1], root[2], 0.08, waist[0], waist[1], waist[2], 0.17, 4, GLASS)
                .cut(waist[0], waist[1], waist[2], 0.17, tip[0], tip[1], tip[2], 0.01, 4, GLASS);
    }

    /** A place in the fan: {@code out} from its root, {@code aside} radians off straight up, so that it stands up from before and from behind. */
    private static double[] fanned(double aside, double out, double sway, double bob) {
        return new double[] {-0.15 - 0.05 * out, sway + out * Math.sin(aside), 1.4 + bob + out * Math.cos(aside)};
    }

    /**
     * A round beast of packed sand, one hump from its tail to a low snout that carries the barbed arrowhead it once was, its
     * tail shedding sand as it runs. Its rank grows it: a pale mane, a broader one over narrowed eyes, then the horn long
     * and wide in its barbs, gold at its point on a Champion. It crouches and winds up its shield as sand rising round
     * it, and falls apart into a heap and two handfuls of sand.
     */
    private static Being reaver(BeingPose pose) {
        double gone = pose.death();
        double cast = pose.cast();
        double alive = 1 - gone;
        double low = 1 - 0.6 * gone;
        double wide = 1 + 0.18 * gone;
        double z = 0.05 * Math.abs(pose.step()) - 0.12 * cast;
        double swish = 0.12 * pose.step();
        BeingSketch b = BeingSketch.smooth();
        b.seated(0, 0, 0.7, on -> {
            for (int side = -1; side <= 1; side += 2) {
                BeingPose.Foot front = pose.foot(side > 0 ? 0 : 0.5);
                BeingPose.Foot back = pose.foot(side > 0 ? 0.5 : 0);
                on.ball(0.3 + front.ahead() * alive, side * (0.42 + 0.6 * gone), 0.15 + front.up(), 0.19 + 0.12 * gone, HIDE_DEEP)
                        .ball(-0.4 + back.ahead() * alive, side * 0.42, 0.15 + back.up(), 0.19, HIDE_DEEP);
            }
            on.bend(new double[] {-0.6, 0, (0.7 + z) * low, 0.26}, new double[] {-1, swish * 0.5, (0.86 + z) * low, 0.16},
                            new double[] {-1.22, swish, (1.2 + z) * low, 0.04}, HIDE, 0, HIDE)
                    .limb(-0.3, 0, (0.66 + z) * low, 0.6 * wide, 0.16, 0, (0.8 + z) * low, 0.52 * wide, HIDE);
            AffixLooks.onBack(on, pose, new double[] {-0.4, 0, (1.24 + z) * low}, 0.2, 0.3, 0.38);
            mane(on, pose, z, low);
            double hx = 0.56 + 0.1 * gone;
            double hz = (0.7 + z) * low;
            horn(on, pose, hx, hz);
            on.head(hx, 0, hz, 0.44, HIDE_LIT, sandsFace(pose, 0.19, 0.72, 0.8));
            AffixLooks.onHead(on, pose, hx - 0.14, 0, hz + 0.14, 0.4);
        });
        if (gone == 0) {
            grain(b, pose.gait(), -1.1, swish, 0.8, -0.2, 0.1, HIDE_LIT);
            grain(b, pose.gait() + 0.5, -1.1, swish, 0.8, -0.2, 0.1, HIDE_LIT);
        }
        if (cast > 0) {
            for (int i = 0; i < 6; i++) {
                double a = 2 * Math.PI * i / 6;
                b.ball(0.95 * Math.cos(a), 0.95 * Math.sin(a), 0.15 + 0.9 * cast, 0.1 + 0.05 * (i % 3), SAND);
            }
            b.halo(0, 0, 0.7, 0.9 + 0.5 * cast, GLASS, 0.3 * cast);
        }
        return b.shadow(0.8 + 0.2 * gone).done();
    }

    /** Tufts of sand, pale at their ends, behind the Reaver's head, two on either side. */
    private static void mane(BeingSketch b, BeingPose pose, double z, double low) {
        double wide = pose.ranked(0, 0.4, 0.52, 0.52, 0.52);
        for (int side = -1; side <= 1 && wide > 0; side += 2) {
            b.bend(new double[] {0.16, side * 0.1, (1.06 + z) * low, 0.24}, new double[] {-0.02, side * 0.62 * wide, (1.06 + z) * low, 0.17},
                            new double[] {-0.4, side * wide, (1.02 + z) * low, 0.06}, MANE, 0.2, HIDE_PALE)
                    .bend(new double[] {0.3, side * 0.1, (1.02 + z) * low, 0.26}, new double[] {0.26, side * 0.8 * wide, (0.88 + z) * low, 0.19},
                            new double[] {0.02, side * (wide + 0.2), (0.8 + z) * low, 0.06}, MANE, 0.2, HIDE_PALE);
        }
    }

    /** The barbed arrowhead that grows out of the snout of a head at ({@code x}, 0, {@code z}), wholly before its eyes. */
    private static void horn(BeingSketch b, BeingPose pose, double x, double z) {
        double length = pose.ranked(0.44, 0.48, 0.54, 0.66, 0.8);
        double barb = pose.ranked(0.24, 0.26, 0.28, 0.3, 0.34);
        double root = x + 0.36;
        double neck = root + 0.34 * length;
        for (int side = -1; side <= 1; side += 2) {
            b.horn(new double[] {neck + 0.06 * length, side * 0.05, z + 0.06}, 0.11, new double[] {root - 0.02, side * barb, z + 0.08}, 0.03, 4, HORN, 0, HORN);
        }
        b.cut(root - 0.14, 0, z, 0.24, neck, 0, z + 0.05, 0.15, 6, HIDE)
                .horn(new double[] {neck, 0, z + 0.05}, 0.15, new double[] {root + length, 0, z + 0.12}, 0.02, 6, HORN, pose.atLeast(RankLook.CHAMPION) ? 0.45 : 0, GOLD);
    }

    /**
     * The Keeper of Hours: a tall hourglass that walks on small brass feet, two glass bulbs between brass rings, its eyes
     * two lit slits in the upper bulb and a crown on the upper ring, grains falling through its waist with every stride. Its
     * sand is its fight ({@link KeeperPoses}): the upper bulb full while it walks, emptying as its middle phase wears on; held
     * out of time, its grains hang still in the waist and its eyes are all but shut; once the glass turns it is full again,
     * its eyes and its foot gold. As it winds up a rewind its sand runs back up. It dies by breaking, its sand spilling into a heap.
     */
    private static Being keeper(BeingPose pose) {
        double gone = pose.death();
        Color crownColor = pose.atLeast(RankLook.CHAMPION) ? GOLD : BRASS;
        BeingSketch b = BeingSketch.smooth();
        if (gone > 0) {
            shards(b, gone, 2.0, 1.1, 10, 0.26);
            double low = 0.3 * (1 - gone);
            ring(b, 0, 0, 0.24 * (1 - gone) + 0.06, 0.54, 0.06, BRASS);
            for (int i = 0; i < 3; i++) {
                double a = 2 * Math.PI * i / 3 + 0.5;
                double far = 0.12 + 0.3 * gone;
                b.ball(far * Math.cos(a), far * Math.sin(a), 0.18 + low, 0.34, SAND_GOLD);
            }
            double top = Math.max(0.12, 3.85 * (1 - 1.6 * gone));
            ring(b, -0.6 * gone, 0.4 * gone, top, 0.3, 0.06, BRASS);
            crown(b, -0.6 * gone, 0.4 * gone, top + 0.05, 0.3, 0.08, crownColor);
            return b.shadow(1.0).done();
        }
        double lean = 0.05 * pose.step();
        double cast = pose.cast();
        KeeperPoses glass = KeeperPoses.numbered(pose.body());
        boolean turned = glass.glass() == 2;
        double upper = glass.upper() + (0.95 - glass.upper()) * cast;
        // Its grains fall before all of it.
        b.seated(0, 0, 0.3, on -> {
            for (int side = -1; side <= 1; side += 2) {
                BeingPose.Foot foot = pose.foot(side > 0 ? 0 : 0.5);
                on.ball(0.14 + foot.ahead(), side * 0.42, 0.14 + foot.up(), 0.18, BRASS_DEEP);
            }
            // Turned over, its foot is lit as its eyes are, which tells the phase from behind too.
            if (turned) {
                on.lamp(0, 0, 0.24, 0.63, GOLD);
            } else {
                ring(on, 0, 0, 0.24, 0.56, 0.07, BRASS);
            }
            bulb(on, lean, 0.3, 0.56, 1 - upper);
            bulb(on, lean, 3.3, 0.56, upper);
            on.ball(0, lean * WAIST, WAIST, 0.14, turned ? SAND_LEVEL : BRASS);
            eyes(on, lean, 0.165, EYES);
            eyes(on, lean, glass.held() ? 0.04 : 0.08, turned ? GOLD : GLASS_LIGHT);
            ring(on, 0, lean * 3.85, 3.85, 0.3, 0.06, BRASS);
            crown(on, 0, lean * 3.85, 3.9, 0.3, 0.08, crownColor);
        });
        for (int i = 0; i < GRAINS; i++) {
            double fall = glass.held() ? (i + 0.5) / GRAINS : (pose.gait() + (double) i / GRAINS) % 1;
            b.shed(fall, grain -> grain.ball(0, lean * WAIST, WAIST - 1.5 * fall, 0.085, SAND_LEVEL));
        }
        if (cast > 0) {
            b.halo(0, lean * 2.2, 2.2, 1.0 + 0.6 * cast, GLASS, 0.2 + 0.3 * cast);
        }
        return b.shadow(0.9).done();
    }

    /** The Keeper's two slits in the upper bulb, {@code size} wide: once dark, and once lit inside that, so each is seen on pale sand. */
    private static void eyes(BeingSketch b, double lean, double size, Color color) {
        b.sheerHead(0, lean * 3.3, 3.3, 0.56, GLASS, 0.05, Face.bare(Face.Eyes.glowing(size, 0.62, 0.4, color).narrowed(true)));
    }

    /** One bulb of the Keeper's glass, from its waist to an end {@code r} wide at {@code z}, sand lying level in it {@code full} deep. */
    private static void bulb(BeingSketch b, double lean, double z, double r, double full) {
        b.limb(0, lean * WAIST, WAIST, 0.1, 0, lean * z, z, r, GLASS_DARK);
        boolean over = z > WAIST;
        double from = over ? WAIST : z;
        double to = over ? WAIST + (z - WAIST) * full : z + (WAIST - z) * 0.8 * full;
        double wide = 0.86 * r;
        double foot = over ? 0.08 : wide;
        double top = 0.08 + (wide - 0.08) * Math.abs(to - WAIST) / Math.abs(z - WAIST);
        if (full > 0.06) {
            b.limb(0, lean * from, from, foot, 0, lean * to, to, top, SAND_GOLD).lamp(0, lean * to, to + 0.02, top * 0.8, SAND_LEVEL);
        }
        b.sheerLimb(0, lean * WAIST, WAIST, 0.1, 0, lean * z, z, r, GLASS, 0.05);
    }

    /**
     * A flat ring round {@code (x, y, z)}, {@code reach} wide and {@code thick} through: a level circle shows true in plan,
     * so a ball with its middle bitten out draws it.
     */
    private static void ring(BeingSketch b, double x, double y, double z, double reach, double thick, Color color) {
        b.crescent(x, y, z, reach + thick, x, y, z, reach - thick, color);
    }
}
