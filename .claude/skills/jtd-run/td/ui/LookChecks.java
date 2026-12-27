package td.ui;

import td.ui.board.PhaseFloor;
import td.ui.enemy.EnemyCoats;

import td.ui.paint.EffectLooks;
import td.ui.paint.RoleColors;
import td.ui.paint.SceneLight;
import td.ui.paint.Tones;
import td.ui.paint.TowerLooks;

import td.board.BoardGround;
import td.board.Darkness;
import td.level.BuiltInLevelCatalog;
import td.level.LevelDefinition;
import td.ui.render.EffectLook;
import td.ui.render.EnemyLook;
import td.ui.render.ZoneLook;
import td.ui.render.TowerLook;
import td.ui.tower.TowerArtGame;

import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.image.BufferedImage;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.function.Consumer;
import java.util.function.ToDoubleFunction;
import java.util.stream.Collectors;
import java.util.stream.IntStream;

/**
 * The checkable part of the board's look (docs/UI.md, "The board's look"), printed as a report rather than kept as a
 * test: what stands must read on every level's floor under that level's light, what persists stays in the saturation
 * band, and sibling identities stay apart. After the checks comes what only measures and fails nothing: the same in every
 * boss's phase, how much of each tower's painted body reads, and the tones of effects that sink. Run with the art sheets ({@code TowerArtSheets docs/art looks}).
 */
public final class LookChecks {

    private static final double READABLE = 3.0;
    private static final double SIBLING_DISTANCE = 10.0;
    /** A lane's moving chevron, painted at its alpha over the floor, reads as a mark on the ground. */
    private static final double LANE_READABLE = 2.5;
    private static final int CHEVRON_ALPHA = 210;
    /** Tower identities are the band's ceiling: nothing that persists is more saturated than the most saturated one. */
    private static final List<TowerLook> IDENTITIES = List.of(TowerLook.SNIPER, TowerLook.BURST,
            TowerLook.STORMCALLER, TowerLook.HEXER, TowerLook.MORTAR, TowerLook.SCORCHER, TowerLook.AERIE,
            TowerLook.OBELISK, TowerLook.BEACON);
    private static final int TIERS = 5;
    /** Pixels a cell a body is measured at: enough that its soft edges, left out, are a small part of it. */
    private static final int MEASURED_CELL = 128;
    private static final List<ZoneLook> FIELDS = List.of(ZoneLook.BURNING, ZoneLook.TAR, ZoneLook.FROST,
            ZoneLook.FALLOUT, ZoneLook.FLARE, ZoneLook.HEALING, ZoneLook.HARDENING, ZoneLook.RAIN, ZoneLook.HASTE,
            ZoneLook.WARD, ZoneLook.PARCEL, ZoneLook.BLINDING, ZoneLook.JAMMING, ZoneLook.FIELD, ZoneLook.FIELD_AGES, ZoneLook.FIELD_STILLNESS,
            ZoneLook.FIELD_SHADOW);

    private LookChecks() {
    }

    public static void main(String[] args) {
        System.out.println(report());
    }

    /** The whole report; its last line says how many checks failed. */
    public static String report() {
        StringBuilder out = new StringBuilder();
        int failures = 0;
        double band = IDENTITIES.stream().mapToDouble(look -> chroma(TowerLooks.color(look))).max().orElseThrow();
        out.append(String.format(Locale.ROOT, "Saturation band: OKLCH chroma <= %.3f (the most saturated tower)%n", band));
        for (LevelDefinition level : new BuiltInLevelCatalog().levels()) {
            failures += readability(out, level);
        }
        failures += saturation(out, band);
        failures += distances(out);
        measures(out);
        out.append(failures == 0 ? "All look checks pass." : failures + " look check(s) fail.");
        return out.toString();
    }

    private static int readability(StringBuilder out, LevelDefinition level) {
        BoardGround ground = level.ground();
        PhaseFloor.Lightest lightest = PhaseFloor.lightest(level, Darkness.NONE, LookChecks::luminance);
        out.append(String.format(Locale.ROOT, "%n%s: floor #%06X, far #%06X, lightest tone #%06X, under its lanes #%06X%n", level.name(),
                ground.floorRgb(), ground.farFloorRgb(), lightest.anywhere().getRGB() & 0xFFFFFF, lightest.underLanes().getRGB() & 0xFFFFFF));
        Reading reading = Reading.of(level, lightest);
        out.append(String.format(Locale.ROOT, "  weakest tower %.2f, weakest enemy %.2f (body or lit rim, need %.1f)%n",
                reading.tower(), reading.enemy(), READABLE));
        out.append(String.format(Locale.ROOT, "  weakest lane chevron %.2f (need %.1f)%n", reading.lane(), LANE_READABLE));
        reading.failing().forEach(line -> out.append("  FAIL ").append(line).append('\n'));
        return reading.failing().size();
    }

    /** How the weakest of what stands or lies on {@code level} reads on a floor, and each that reads too little. */
    private record Reading(double tower, double enemy, double lane, List<String> failing) {

        static Reading of(LevelDefinition level, PhaseFloor.Lightest lightest) {
            Color floor = lightest.anywhere();
            SceneLight light = SceneLight.of(level.ground().light());
            List<String> failing = new ArrayList<>();
            double weakestTower = Double.MAX_VALUE;
            for (TowerLook look : IDENTITIES) {
                Color body = TowerLooks.color(look);
                double best = Math.max(contrast(body, floor), contrast(light.on(Tones.of(body)).highlight(), floor));
                weakestTower = Math.min(weakestTower, best);
                if (best < READABLE) {
                    failing.add(String.format(Locale.ROOT, "tower %s %.2f", look, best));
                }
            }
            double weakestEnemy = Double.MAX_VALUE;
            for (EnemyLook look : EnemyLook.values()) {
                Tones tones = light.on(Tones.of(EnemyCoats.coatOf(look)));
                double best = Math.max(contrast(tones.body(), floor), contrast(tones.highlight(), floor));
                weakestEnemy = Math.min(weakestEnemy, best);
                if (best < READABLE) {
                    failing.add(String.format(Locale.ROOT, "enemy %s %.2f", look, best));
                }
            }
            double weakestLane = Double.MAX_VALUE;
            for (var path : level.paths()) {
                Color lane = new Color(path.color().r(), path.color().g(), path.color().b());
                double c = contrast(over(lane, CHEVRON_ALPHA, lightest.underLanes()), lightest.underLanes());
                weakestLane = Math.min(weakestLane, c);
                if (c < LANE_READABLE) {
                    failing.add(String.format(Locale.ROOT, "lane #%06X %.2f", lane.getRGB() & 0xFFFFFF, c));
                }
            }
            return new Reading(weakestTower, weakestEnemy, weakestLane, failing);
        }
    }

    // ---- measures: a report, never a failure -------------------------------------------------------------------

    /** A level's floor in the level's own light or in a boss's phase, at its lightest stop. */
    private record Floor(LevelDefinition level, Darkness darkness, PhaseFloor.Lightest tones) {

        Color lightest() {
            return this.tones.anywhere();
        }

        static List<Floor> all() {
            return new BuiltInLevelCatalog().levels().stream().flatMap(level -> Arrays.stream(Darkness.values())
                    .map(darkness -> new Floor(level, darkness, PhaseFloor.lightest(level, darkness, LookChecks::luminance))))
                    .toList();
        }
    }

    /** A line of a table: a figure a floor, and what else is said of it at its end. */
    private record Row(String name, double[] figures, String note) {

        static Row of(String name, List<Floor> floors, ToDoubleFunction<Floor> figure, String note) {
            return new Row(name, floors.stream().mapToDouble(figure).toArray(), note);
        }

        double least() {
            return Arrays.stream(this.figures).min().orElseThrow();
        }
    }

    private static void measures(StringBuilder out) {
        List<Floor> floors = Floor.all();
        out.append("\nMeasured, not checked: on each level's lightest floor stop in its own light, then in a boss's phase\n")
                .append("(dim, dark, black), where only the ground darkens. Nothing below fails.\n");
        Map<Floor, Reading> readings = new LinkedHashMap<>();
        floors.forEach(floor -> readings.put(floor, Reading.of(floor.level(), floor.tones())));
        out.append(String.format(Locale.ROOT, "%nThe checks above in every phase (contrast, need %.1f; a lane %.1f):%n", READABLE,
                LANE_READABLE));
        table(out, floors, 1, List.of(
                Row.of("weakest tower", floors, floor -> readings.get(floor).tower(), ""),
                Row.of("weakest enemy", floors, floor -> readings.get(floor).enemy(), ""),
                Row.of("weakest chevron", floors, floor -> readings.get(floor).lane(), "")));
        readings.forEach((floor, reading) -> {
            if (floor.darkness() != Darkness.NONE) {
                reading.failing().forEach(line -> out.append(String.format(Locale.ROOT, "  under it: %s on %s, %s%n", line,
                        floor.level().name(), floor.darkness().name().toLowerCase(Locale.ROOT))));
            }
        });
        bodies(out, floors);
        effects(out, floors);
        out.append('\n');
    }

    /** Of each tower's painted body, at every tier it can stand at, how much reads on each floor. */
    private static void bodies(StringBuilder out, List<Floor> floors) {
        out.append(String.format(Locale.ROOT, "%nPainted bodies: %% of a tower's opaque pixels at %.0f:1 or more, footing and all, the mean of its%n"
                + "tiers. At the end what stands on the footing alone, on the floor where it is least: the mean, then tier by tier:%n",
                READABLE));
        List<Row> rows = new ArrayList<>();
        for (TowerLook look : TowerLook.values()) {
            List<Body> tiers = IntStream.range(TowerArtGame.firstTier(look), TIERS).mapToObj(tier -> Body.of(look, tier, floors)).toList();
            double[] whole = IntStream.range(0, floors.size()).mapToDouble(floor -> tiers.stream()
                    .mapToDouble(body -> body.whole()[floor]).average().orElseThrow()).toArray();
            double above = IntStream.range(0, floors.size()).mapToDouble(floor -> tiers.stream()
                    .mapToDouble(body -> body.above()[floor]).average().orElseThrow()).min().orElseThrow();
            rows.add(new Row(look.name(), whole, String.format(Locale.ROOT, "%3.0f:  ", above) + tiers.stream()
                    .map(body -> String.format(Locale.ROOT, "T%d %.0f", body.tier(), Arrays.stream(body.above()).min().orElseThrow()))
                    .collect(Collectors.joining("  "))));
        }
        table(out, floors, 0, rows);
    }

    /** How much of a tower's body at one tier reads, in % of its opaque pixels, on each floor: all of it, and what is no footing. */
    private record Body(int tier, double[] whole, double[] above) {

        static Body of(TowerLook look, int tier, List<Floor> floors) {
            double[] whole = new double[floors.size()];
            double[] above = new double[floors.size()];
            for (int i = 0; i < whole.length; i++) {
                Floor floor = floors.get(i);
                SceneLight light = SceneLight.of(floor.level().ground().light());
                int[] body = pixels(g -> TowerArtGame.paintBody(g, look, tier, MEASURED_CELL, light));
                int[] footing = pixels(g -> TowerArtGame.paintFooting(g, look, tier, MEASURED_CELL, light));
                whole[i] = share(IntStream.of(body), floor);
                above[i] = share(IntStream.range(0, body.length).filter(at -> body[at] != footing[at]).map(at -> body[at]), floor);
            }
            return new Body(tier, whole, above);
        }

        private static double share(IntStream pixels, Floor floor) {
            return 100 * pixels.filter(argb -> argb >>> 24 == 255)
                    .mapToDouble(argb -> contrast(new Color(argb), floor.lightest()) >= READABLE ? 1 : 0).average().orElseThrow();
        }

        private static int[] pixels(Consumer<Graphics2D> paint) {
            int side = MEASURED_CELL * 3;
            BufferedImage image = new BufferedImage(side, side, BufferedImage.TYPE_INT_ARGB);
            Graphics2D g = image.createGraphics();
            g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g.translate(side / 2, side * 2 / 3);
            paint.accept(g);
            g.dispose();
            return image.getRGB(0, 0, side, side, null, 0, side);
        }
    }

    /** The tones of what towers and enemies send and leave, a see-through one as it shows on the floor. */
    private static void effects(StringBuilder out, List<Floor> floors) {
        List<Row> tones = new ArrayList<>();
        for (EffectLook look : EffectLook.values()) {
            Color own = EffectLooks.color(look);
            Map<Color, String> named = new LinkedHashMap<>();
            named.put(own, look.name());
            for (int step = 0; step < EffectLooks.TONE_STEPS; step++) {
                Color tone = EffectLooks.tone(look, step);
                if ((tone.getRGB() & 0xFFFFFF) != (own.getRGB() & 0xFFFFFF)) {
                    named.putIfAbsent(tone, look.name() + " step " + step);
                }
            }
            named.forEach((tone, name) -> tones.add(Row.of(name, floors, floor ->
                    contrast(over(tone, tone.getAlpha(), floor.lightest()), floor.lightest()), String.format(Locale.ROOT, "#%06X%s",
                    tone.getRGB() & 0xFFFFFF, tone.getAlpha() < 255 ? " at alpha " + tone.getAlpha() : ""))));
        }
        List<Row> sinking = tones.stream().filter(row -> row.least() < READABLE).toList();
        out.append(String.format(Locale.ROOT, "%nEffects' tones (contrast): %d of %d are under %.0f:1 on some floor. A dark side beside a light one is%n"
                + "among them, so a line here is a place to look, not a fault:%n", sinking.size(), tones.size(), READABLE));
        table(out, floors, 1, sinking);
    }

    /** {@code rows} with a column a floor, the worst first. */
    private static void table(StringBuilder out, List<Floor> floors, int decimals, List<Row> rows) {
        int wide = rows.stream().mapToInt(row -> row.name().length()).max().orElse(0);
        String margin = "  " + " ".repeat(wide);
        int moods = Darkness.values().length;
        out.append(margin);
        for (int i = 0; i < floors.size(); i += moods) {
            out.append(String.format(Locale.ROOT, "  %-" + moods * 5 + "s", floors.get(i).level().name()));
        }
        out.append('\n').append(margin);
        for (int i = 0; i < floors.size(); i++) {
            String mood = switch (floors.get(i).darkness()) {
                case NONE -> "own";
                case DIM -> "dim";
                case DARK -> "dark";
                case BLACK -> "blk";
            };
            out.append(i % moods == 0 ? "  " : "").append(String.format(Locale.ROOT, "%5s", mood));
        }
        out.append('\n');
        rows.stream().sorted(Comparator.comparingDouble(Row::least)).forEach(row -> {
            out.append(String.format(Locale.ROOT, "  %-" + wide + "s", row.name()));
            for (int i = 0; i < row.figures().length; i++) {
                out.append(i % moods == 0 ? "  " : "").append(String.format(Locale.ROOT, "%5." + decimals + "f", row.figures()[i]));
            }
            out.append(row.note().isEmpty() ? "" : "   " + row.note()).append('\n');
        });
    }

    private static int saturation(StringBuilder out, double band) {
        out.append("\nSaturation of what persists:\n");
        int failures = 0;
        for (EnemyLook look : EnemyLook.values()) {
            double c = chroma(EnemyCoats.coatOf(look));
            if (c > band + 1e-3) {
                out.append(String.format(Locale.ROOT, "  FAIL enemy %s chroma %.3f%n", look, c));
                failures++;
            }
        }
        for (ZoneLook field : FIELDS) {
            double c = chroma(RoleColors.colorFor(field));
            if (c > band + 1e-3) {
                out.append(String.format(Locale.ROOT, "  FAIL field %s chroma %.3f%n", field, c));
                failures++;
            }
        }
        if (failures == 0) {
            out.append("  every enemy body and field is in the band\n");
        }
        return failures;
    }

    private static int distances(StringBuilder out) {
        out.append("\nSibling distance (CIEDE2000, need 10):\n");
        int failures = 0;
        for (int i = 0; i < IDENTITIES.size(); i++) {
            for (int j = i + 1; j < IDENTITIES.size(); j++) {
                double d = deltaE(TowerLooks.color(IDENTITIES.get(i)), TowerLooks.color(IDENTITIES.get(j)));
                if (d < SIBLING_DISTANCE) {
                    out.append(String.format(Locale.ROOT, "  FAIL towers %s / %s %.1f%n", IDENTITIES.get(i),
                            IDENTITIES.get(j), d));
                    failures++;
                }
            }
        }
        if (failures == 0) {
            out.append("  every pair of towers is apart\n");
        }
        return failures;
    }

    // ---- colour maths -------------------------------------------------------------------------------------------

    private static Color over(Color top, int alpha, Color under) {
        float a = alpha / 255f;
        return new Color(Math.round(top.getRed() * a + under.getRed() * (1 - a)),
                Math.round(top.getGreen() * a + under.getGreen() * (1 - a)),
                Math.round(top.getBlue() * a + under.getBlue() * (1 - a)));
    }

    static double contrast(Color a, Color b) {
        double la = luminance(a);
        double lb = luminance(b);
        return (Math.max(la, lb) + 0.05) / (Math.min(la, lb) + 0.05);
    }

    static double luminance(Color c) {
        return 0.2126 * linear(c.getRed()) + 0.7152 * linear(c.getGreen()) + 0.0722 * linear(c.getBlue());
    }

    private static double linear(int channel) {
        double v = channel / 255.0;
        return v <= 0.04045 ? v / 12.92 : Math.pow((v + 0.055) / 1.055, 2.4);
    }

    static double chroma(Color c) {
        double[] lab = oklab(c);
        return Math.hypot(lab[1], lab[2]);
    }

    private static double[] oklab(Color c) {
        double r = linear(c.getRed());
        double g = linear(c.getGreen());
        double b = linear(c.getBlue());
        double l = Math.cbrt(0.4122214708 * r + 0.5363325363 * g + 0.0514459929 * b);
        double m = Math.cbrt(0.2119034982 * r + 0.6806995451 * g + 0.1073969566 * b);
        double s = Math.cbrt(0.0883024619 * r + 0.2817188376 * g + 0.6299787005 * b);
        return new double[] {0.2104542553 * l + 0.7936177850 * m - 0.0040720468 * s,
                1.9779984951 * l - 2.4285922050 * m + 0.4505937099 * s,
                0.0259040371 * l + 0.7827717662 * m - 0.8086757660 * s};
    }

    private static double[] cielab(Color c) {
        double r = linear(c.getRed());
        double g = linear(c.getGreen());
        double b = linear(c.getBlue());
        double x = (0.4124 * r + 0.3576 * g + 0.1805 * b) / 0.95047;
        double y = 0.2126 * r + 0.7152 * g + 0.0722 * b;
        double z = (0.0193 * r + 0.1192 * g + 0.9505 * b) / 1.08883;
        double fx = f(x);
        double fy = f(y);
        double fz = f(z);
        return new double[] {116 * fy - 16, 500 * (fx - fy), 200 * (fy - fz)};
    }

    private static double f(double t) {
        return t > 216.0 / 24389 ? Math.cbrt(t) : (24389.0 / 27 * t + 16) / 116;
    }

    static double deltaE(Color c1, Color c2) {
        double[] a = cielab(c1);
        double[] b = cielab(c2);
        double cBar = (Math.hypot(a[1], a[2]) + Math.hypot(b[1], b[2])) / 2;
        double g = 0.5 * (1 - Math.sqrt(Math.pow(cBar, 7) / (Math.pow(cBar, 7) + Math.pow(25, 7))));
        double a1 = (1 + g) * a[1];
        double a2 = (1 + g) * b[1];
        double c1p = Math.hypot(a1, a[2]);
        double c2p = Math.hypot(a2, b[2]);
        double h1 = Math.toDegrees(Math.atan2(a[2], a1)) % 360;
        double h2 = Math.toDegrees(Math.atan2(b[2], a2)) % 360;
        h1 = h1 < 0 ? h1 + 360 : h1;
        h2 = h2 < 0 ? h2 + 360 : h2;
        double dL = b[0] - a[0];
        double dC = c2p - c1p;
        double dh = c1p * c2p == 0 ? 0 : Math.abs(h2 - h1) <= 180 ? h2 - h1 : h2 - h1 > 180 ? h2 - h1 - 360 : h2 - h1 + 360;
        double dH = 2 * Math.sqrt(c1p * c2p) * Math.sin(Math.toRadians(dh / 2));
        double lBar = (a[0] + b[0]) / 2;
        double cBarP = (c1p + c2p) / 2;
        double hBar = c1p * c2p == 0 ? h1 + h2
                : Math.abs(h1 - h2) <= 180 ? (h1 + h2) / 2 : h1 + h2 < 360 ? (h1 + h2 + 360) / 2 : (h1 + h2 - 360) / 2;
        double t = 1 - 0.17 * Math.cos(Math.toRadians(hBar - 30)) + 0.24 * Math.cos(Math.toRadians(2 * hBar))
                + 0.32 * Math.cos(Math.toRadians(3 * hBar + 6)) - 0.20 * Math.cos(Math.toRadians(4 * hBar - 63));
        double sl = 1 + 0.015 * Math.pow(lBar - 50, 2) / Math.sqrt(20 + Math.pow(lBar - 50, 2));
        double sc = 1 + 0.045 * cBarP;
        double sh = 1 + 0.015 * cBarP * t;
        double rt = -2 * Math.sqrt(Math.pow(cBarP, 7) / (Math.pow(cBarP, 7) + Math.pow(25, 7)))
                * Math.sin(Math.toRadians(60 * Math.exp(-Math.pow((hBar - 275) / 25, 2))));
        return Math.sqrt(Math.pow(dL / sl, 2) + Math.pow(dC / sc, 2) + Math.pow(dH / sh, 2)
                + rt * (dC / sc) * (dH / sh));
    }
}
