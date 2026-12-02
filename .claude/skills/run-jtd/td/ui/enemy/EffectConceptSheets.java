package td.ui.enemy;

import td.board.BoardLight;
import td.ui.being.*;
import td.ui.enemy.SignConcepts.Detail;
import td.ui.enemy.SignConcepts.Sign;
import td.ui.enemy.SignConcepts.Status;
import td.ui.paint.SceneLight;
import td.ui.render.EnemyLook;
import td.ui.render.RankLook;

import javax.imageio.ImageIO;
import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Font;
import java.awt.GradientPaint;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.image.BufferedImage;
import java.io.File;
import java.io.IOException;
import java.util.ArrayList;
import java.util.List;

/**
 * Renders the effects revamp's concept sheets: {@code EffectConceptSheets <outDir> [statuses] [signs] ...}. Lab code:
 * the enemies are the game's own beings; every sign and effect on them is a sketch.
 */
public final class EffectConceptSheets {

    static final Color BACK = new Color(0x0d0e10);
    static final Color TITLE = new Color(0xf0f0f0);
    static final Color LABEL = new Color(0xa8acb4);
    static final Font TITLE_FONT = new Font(Font.SANS_SERIF, Font.BOLD, 14);
    static final Font LABEL_FONT = new Font(Font.SANS_SERIF, Font.PLAIN, 11);
    static final int CELL = 32;

    /** A level's floor (near and far), its lane and its light. */
    record Place(String name, Color floor, Color far, Color lane, SceneLight light) {
    }

    static final Place IRON = new Place("Iron Crossing", new Color(0x24262a), new Color(0x2f3032),
            new Color(110, 140, 190), SceneLight.of(BoardLight.of(0xFFD8B0, 0x101828, 0x5A5650)));
    static final Place HIVE = new Place("The Amber Hive", new Color(0x33251a), new Color(0x4d3d2a),
            new Color(0xf0af28), SceneLight.of(BoardLight.of(0xFFE0A0, 0x1E1430, 0x8A7450)));

    static final double WALKER = 0.30;

    private EffectConceptSheets() {
    }

    public static void main(String[] args) throws IOException {
        File out = new File(args[0]);
        out.mkdirs();
        List<String> wanted = List.of(args).subList(1, args.length);
        if (wanted.isEmpty() || wanted.contains("statuses")) {
            ImageIO.write(statuses(), "png", new File(out, "statuses.png"));
        }
        if (wanted.isEmpty() || wanted.contains("signs")) {
            ImageIO.write(signs(), "png", new File(out, "signs.png"));
        }
        if (wanted.isEmpty() || wanted.contains("impacts")) {
            ImageIO.write(BoardSheets.impacts(), "png", new File(out, "impacts.png"));
        }
        if (wanted.isEmpty() || wanted.contains("fire")) {
            ImageIO.write(fire(), "png", new File(out, "fire.png"));
        }
        if (wanted.isEmpty() || wanted.contains("zones")) {
            ImageIO.write(BoardSheets.zones(), "png", new File(out, "zones.png"));
        }
        if (wanted.isEmpty() || wanted.contains("nuke")) {
            ImageIO.write(nuke(), "png", new File(out, "nuke.png"));
        }
        if (wanted.isEmpty() || wanted.contains("abilities")) {
            ImageIO.write(abilities(), "png", new File(out, "abilities.png"));
        }
        if (wanted.isEmpty() || wanted.contains("signals")) {
            ImageIO.write(signals(), "png", new File(out, "signals.png"));
        }
        if (wanted.isEmpty() || wanted.contains("moments")) {
            ImageIO.write(BoardSheets.moments(), "png", new File(out, "moments.png"));
        }
        if (wanted.isEmpty() || wanted.contains("birds")) {
            ImageIO.write(BoardSheets.birds(), "png", new File(out, "birds.png"));
        }
        if (wanted.isEmpty() || wanted.contains("shots")) {
            ImageIO.write(BoardSheets.shots(), "png", new File(out, "shots.png"));
        }
        if (wanted.isEmpty() || wanted.contains("wave")) {
            ImageIO.write(WaveConcepts.wave(), "png", new File(out, "wave.png"));
        }
    }

    // ------------------------------------------------------------------ statuses

    /** Every status on its own on the game's walker, at 2.5x, then all of them at 1x. */
    private static BufferedImage statuses() {
        double zoom = 3.5;
        double cell = CELL * zoom;
        int columns = 6;
        int w = 200;
        int h = 150;
        Status[] all = Status.values();
        int rows = (all.length + columns - 1) / columns;
        BufferedImage image = canvas(20 + columns * (w + 6) + 14, 70 + rows * (h + 24) + 220 + 330 + 4 * (h + 40) + 90 + 572 + 222);
        Graphics2D g = pen(image);
        title(g, "Every status as a sign of its own, on the game's walker (3.5x, Iron Crossing). Place: body, rising, hold, belt, boon rim", 20, 26);
        label(g, "A stacked status is one sign drawn stronger as it stacks: light, some, heavy, at the cap (here each at half its cap).", 20, 44);
        for (int i = 0; i < all.length; i++) {
            Status status = all[i];
            int x = 20 + (i % columns) * (w + 6);
            int y = 56 + (i / columns) * (h + 24);
            label(g, status.title + "  (" + status.place.name().toLowerCase() + ")" + (status.place == SignConcepts.Place.KEPT
                    ? ", as shipped" : ""), x, y + 12);
            floor(g, x, y + 16, w, h, IRON);
            lane(g, x, y + 16, w, h, cell, IRON);
            SignConcepts.enemy(g, EnemyLook.CIRCLE, RankLook.GRUNT, WALKER, x + w * 0.5, y + 16 + h * 0.66, cell, IRON.light(), 0,
                    1.1 + i * 0.37, List.of(Sign.of(status)), Detail.ALL, List.of());
        }
        int y = 56 + rows * (h + 24) + 6;
        label(g, "The same at 1x (a cell is 32 px), in two rows", 20, y + 12);
        floor(g, 20, y + 16, image.getWidth() - 40, 180, IRON);
        for (int i = 0; i < all.length; i++) {
            int row = i / 18;
            double x = 20 + 36 + (i % 18) * ((image.getWidth() - 80) / 18.0);
            double ey = y + 16 + 70 + row * 80;
            SignConcepts.enemy(g, EnemyLook.CIRCLE, RankLook.GRUNT, WALKER, x, ey, CELL, IRON.light(), 0, 1.1 + i * 0.37,
                    List.of(Sign.of(all[i])), Detail.ALL, List.of());
        }
        y += 200;
        label(g, "The belt's signs up close, symbols drawn flat in a fixed light (not the board's): a stacked one light, some, heavy"
                + " and at its cap; under each, its true size at 2.5x, then at 1.5x and 1x", 20, y + 12);
        floor(g, 20, y + 16, image.getWidth() - 40, 300, IRON);
        List<Status> belt = java.util.Arrays.stream(all).filter(s -> s.place == SignConcepts.Place.BELT).toList();
        double big = CELL * 6;
        for (int i = 0; i < belt.size(); i++) {
            Status status = belt.get(i);
            double x = 20 + 40 + (i % 5) * 245;
            double by = y + 16 + 78 + (i / 5) * 96;
            label(g, status.title, (int) x - 20, (int) by - 52);
            int[] steps = status.cap > 0 ? new int[] {1, Math.max(2, status.cap * 2 / 5), Math.max(2, status.cap * 4 / 5 - 1),
                    status.cap} : new int[] {0};
            for (int k = 0; k < steps.length; k++) {
                int n = steps[k];
                double px = x + k * 56;
                SymbolConcepts.sign(g, status, Sign.of(status, n).level(), px, by - 14, 30, 1.3, 1);
                // the same at its true size on the board: 2.5x, then 1.5x and 1x
                SymbolConcepts.sign(g, status, Sign.of(status, n).level(), px, by + 13, CELL * 2.5 * 0.18, 1.3, 1);
                SymbolConcepts.sign(g, status, Sign.of(status, n).level(), px, by + 30, 10, 1.3, 1);
            }
        }
        y += 320;
        // how strong, as today's: the slow, the fuel, the heal
        label(g, "How strong, as today: a chill's wash, rim and flakes by its slow; a fire's flames and poison's bubbles by the"
                + " fuel left; plus signs by how fast it heals (weak, then strong). 3.5x", 20, y + 12);
        Status[] strong = {Status.CHILLED, Status.BURN, Status.POISON, Status.HEALING};
        for (int i = 0; i < strong.length; i++) {
            for (int k = 0; k < 2; k++) {
                int x = 20 + (i * 2 + k) * (w * 3 / 4 + 4);
                floor(g, x, y + 18, w * 3 / 4, h, IRON);
                label(g, strong[i].title + (k == 0 ? ", weak" : ", strong"), x + 4, y + 32);
                SignConcepts.enemy(g, EnemyLook.CIRCLE, RankLook.GRUNT, WALKER, x + w * 3 / 8.0, y + 18 + h * 0.7, cell,
                        IRON.light(), 0, 1.4 + i * 0.3, List.of(Sign.of(strong[i], k == 0 ? 1 : 3)), Detail.CAPPED, List.of());
            }
        }
        y += h + 40;
        // the hexes as they shipped: a glow round the outline, its strength in its width and opacity
        label(g, "The hexes as they shipped: a soft glow round the outline in the hex's colour, wider and more solid the"
                + " stronger; an equal sector each when several; Backlash flares as it strikes; over the fire. 3.5x", 20, y + 12);
        List<List<Sign>> hexed = List.of(List.of(Sign.of(Status.DOOM, 1)), List.of(Sign.of(Status.DOOM, 3)),
                List.of(Sign.of(Status.BLIGHT, 3)), List.of(Sign.of(Status.BACKLASH)),
                List.of(Sign.of(Status.BACKLASH).popping(1)), List.of(Sign.of(Status.DOOM, 3), Sign.of(Status.BLIGHT, 1)),
                List.of(Sign.of(Status.DOOM, 2), Sign.of(Status.BLIGHT, 2), Sign.of(Status.BACKLASH)),
                List.of(Sign.of(Status.BURN, 3), Sign.of(Status.DOOM, 2)));
        String[] hexNames = {"Doom, weak", "Doom, lethal", "Blight, full slow", "Backlash, steady", "Backlash, striking",
                "Doom and Blight", "Three hexes", "Burning, Doom"};
        for (int i = 0; i < hexed.size(); i++) {
            int x = 20 + i * (w * 3 / 4 + 4);
            floor(g, x, y + 18, w * 3 / 4, h, IRON);
            label(g, hexNames[i], x + 4, y + 32);
            SignConcepts.enemy(g, EnemyLook.CIRCLE, RankLook.GRUNT, WALKER, x + w * 3 / 8.0, y + 18 + h * 0.7, cell,
                    IRON.light(), 0, 1.4 + i * 0.3, hexed.get(i), Detail.CAPPED, List.of());
        }
        y += h + 40;
        // a hex beside every other border, each in the game's order: the aura last, outside everything
        label(g, "A hex beside every other border, in the game's order (washes inside, rims and arcs on the outline, egg and"
                + " ice round the body, the aura outside everything). 3.5x, then 1x", 20, y + 12);
        String[] borderNames = {"Doom, Unyielding", "Blight, Chilled", "Backlash, in the fire", "Doom, Shielded", "Doom, Frozen",
                "Doom, hidden", "Doom, crit shock", "Doom, lit", "Three hexes, boon, shield"};
        Art[] borders = borders();
        int bw = 134;
        for (int i = 0; i < borders.length; i++) {
            int x = 20 + i * (bw + 4);
            floor(g, x, y + 18, bw, h, IRON);
            label(g, borderNames[i], x + 4, y + 32);
            borders[i].paint(g, x + bw / 2.0, y + 18 + h * 0.7, cell, IRON.light(), 1.4 + i * 0.3);
        }
        y += h + 26;
        floor(g, 20, y, borders.length * (bw + 4) - 4, 64, IRON);
        for (int i = 0; i < borders.length; i++) {
            borders[i].paint(g, 20 + i * (bw + 4) + bw / 2.0, y + 42, CELL, IRON.light(), 1.4 + i * 0.3);
        }
        y += 90;
        // the Doom's bite, its head painted (proposed), over everything the revamp draws round an enemy
        label(g, "A Doom's bite beside the revamp: the head painted in the beings' hand (R68, proposed), over everything round"
                + " the enemy, the ice included; jaws open just before the bite, then the bite (the Doom's aura gone with it). 3.5x, then 1x",
                20, y + 12);
        String[] biteNames = {"Plain", "Frozen", "Shielded (the egg)", "Burning", "A boon rim, Blight and Backlash",
                "A quick bite (a Doom ended early)"};
        List<List<Sign>> bitten = List.of(List.of(), List.of(Sign.of(Status.FROZEN)), List.of(Sign.of(Status.SHIELDED)),
                List.of(Sign.of(Status.BURN, 3)),
                List.of(Sign.of(Status.UNYIELDING), Sign.of(Status.BLIGHT, 2), Sign.of(Status.BACKLASH)), List.of());
        int biteW = (image.getWidth() - 40 - 2 * 6) / 3;
        int biteH = 200;
        for (int i = 0; i < bitten.size(); i++) {
            int x = 20 + (i % 3) * (biteW + 6);
            int top = y + 18 + (i / 3) * (biteH + 22);
            floor(g, x, top, biteW, biteH, IRON);
            label(g, biteNames[i], x + 4, top + 14);
            boolean quick = i == bitten.size() - 1;
            for (int k = 0; k < 2; k++) {
                g.setColor(new Color(0x80848c));
                g.drawString(quick ? (k == 0 ? "appears shut, flashing" : "fading") : (k == 0 ? "jaws open" : "the bite"),
                        x + 4 + k * biteW / 2, top + biteH - 6);
                bite(bitten.get(i), quick, k).paint(g, x + biteW * (0.27 + 0.46 * k), top + biteH * 0.74, cell, IRON.light(),
                        1.4 + i * 0.3);
            }
        }
        // strength by the eyes and the flash, and the head as it shipped beside the proposal
        String[] lastNames = {"Weak, then lethal: jaws open", "Weak, then lethal: the bite", "As shipped: jaws open, the bite"};
        for (int i = 0; i < 3; i++) {
            int x = 20 + i * (biteW + 6);
            int top = y + 18 + 2 * (biteH + 22);
            floor(g, x, top, biteW, biteH, IRON);
            label(g, lastNames[i], x + 4, top + 14);
            for (int k = 0; k < 2; k++) {
                Art art = i < 2 ? bite(List.of(), false, i, k == 0 ? 0.15 : 1.0) : biteAt(List.of(), false,
                        k == 0 ? 0.7 : SignConcepts.BITE + 0.02, BITE_STRENGTH, true);
                art.paint(g, x + biteW * (0.27 + 0.46 * k), top + biteH * 0.74, cell, IRON.light(), 1.4);
            }
        }
        y += 18 + 3 * (biteH + 22);
        floor(g, 20, y, image.getWidth() - 40, 84, IRON);
        for (int i = 0; i < bitten.size(); i++) {
            for (int k = 0; k < 2; k++) {
                double x = 20 + 40 + (i * 2 + k) * ((image.getWidth() - 100) / 11.0);
                bite(bitten.get(i), i == bitten.size() - 1, k).paint(g, x, y + 60, CELL, IRON.light(), 1.4 + i * 0.3);
            }
        }
        y += 110;
        // what the body carries at once
        label(g, "All at once, as today: ice, a shield and a daze together; a shield on a hidden enemy; every fire, poison and"
                + " bleed it carries; silenced over the head. 3.5x", 20, y + 12);
        List<List<Sign>> together = List.of(
                List.of(Sign.of(Status.FROZEN), Sign.of(Status.SHIELDED), Sign.of(Status.DAZED)),
                List.of(Sign.of(Status.INVISIBLE), Sign.of(Status.SHIELDED)),
                List.of(Sign.of(Status.BURN), Sign.of(Status.SOULFIRE), Sign.of(Status.POISON), Sign.of(Status.BLEEDING)),
                List.of(Sign.of(Status.SILENCED), Sign.of(Status.TOLL, 4)),
                List.of(Sign.of(Status.FROZEN_RUBY), Sign.of(Status.SHIELDED)),
                List.of(Sign.of(Status.FROZEN_SHADE), Sign.of(Status.DAZED)));
        String[] names = {"Ice, shield, daze", "Hidden, shielded", "Burn, Soulfire, Poison, Bleeding", "Silenced; Toll",
                "Ruby ice, shield", "Shade ice, daze"};
        for (int i = 0; i < together.size(); i++) {
            int x = 20 + i * (w + 6);
            floor(g, x, y + 18, w, h, IRON);
            label(g, names[i], x + 4, y + 32);
            SignConcepts.enemy(g, EnemyLook.CIRCLE, RankLook.GRUNT, WALKER, x + w * 0.5, y + 18 + h * 0.7, cell, IRON.light(), 0,
                    1.7 + i * 0.4, together.get(i), Detail.CAPPED, List.of());
        }
        g.dispose();
        return image;
    }

    /**
     * Each hex beside another border round the game's walker, painted in the game's order: what stands (tints, egg,
     * ice, the ghost, the lit beam), then what flies low (the fire's heat rim and licks, the shock), the aura last.
     */
    private static Art[] borders() {
        Art signs1 = signed(List.of(Sign.of(Status.UNYIELDING), Sign.of(Status.DOOM, 2)));
        Art signs2 = signed(List.of(Sign.of(Status.CHILLED, 3), Sign.of(Status.BLIGHT, 2)));
        Art fire = (g, cx, cy, cell, light, t) -> {
            SignConcepts.enemy(g, EnemyLook.CIRCLE, RankLook.GRUNT, WALKER, cx, cy, cell, light, 0, t, List.of(), Detail.CAPPED,
                    List.of());
            java.awt.Shape outline = SignConcepts.contour(EnemyLook.CIRCLE, RankLook.GRUNT, WALKER * cell, 0, t);
            FireConcepts.burning(g, java.awt.geom.AffineTransform.getTranslateInstance(cx, cy).createTransformedShape(outline),
                    cx - 1.2 * cell, cy - 0.2 * cell, cell, light, 0.8, 0.64, FireConcepts.FLAME, true, t);
            SignConcepts.auras(g, outline, cx, cy, WALKER * cell, List.of(Sign.of(Status.BACKLASH)), 1);
        };
        Art shield = signed(List.of(Sign.of(Status.SHIELDED), Sign.of(Status.DOOM, 2)));
        Art frozen = signed(List.of(Sign.of(Status.FROZEN), Sign.of(Status.DOOM, 2)));
        Art hidden = signed(List.of(Sign.of(Status.INVISIBLE), Sign.of(Status.DOOM, 2)));
        Art shock = (g, cx, cy, cell, light, t) -> {
            ImpactConcepts.shockOn(g, 0.25, cx, cy, cell, light, true);
            SignConcepts.auras(g, walkerOutline(cell), cx, cy, WALKER * cell, List.of(Sign.of(Status.DOOM, 2)), 1);
        };
        Art lit = (g, cx, cy, cell, light, t) -> {
            ZoneConcepts.prismLit(g, cx, cy, cell, light, 1, List.of());
            SignConcepts.auras(g, walkerOutline(cell), cx, cy, WALKER * cell, List.of(Sign.of(Status.DOOM, 2)), 1);
        };
        Art all = signed(List.of(Sign.of(Status.SHIELDED), Sign.of(Status.UNYIELDING), Sign.of(Status.DOOM, 2),
                Sign.of(Status.BLIGHT, 2), Sign.of(Status.BACKLASH)));
        return new Art[] {signs1, signs2, fire, shield, frozen, hidden, shock, lit, all};
    }

    /** How strong the Doom of the bites drawn beside the revamp is: most of the way to lethal. */
    private static final double BITE_STRENGTH = 0.7;

    /**
     * A Doom's bite on the walker carrying {@code signs}: {@code frame} 0 the jaws open just before it (a quick bite's
     * head appearing shut and flashing), 1 the bite (a quick bite's head fading). The Doom's aura shows until the bite;
     * the head is drawn last, over everything round the enemy, as shipped.
     */
    static Art bite(List<Sign> signs, boolean quick, int frame) {
        return bite(signs, quick, frame, BITE_STRENGTH);
    }

    static Art bite(List<Sign> signs, boolean quick, int frame, double strength) {
        double p = quick ? (frame == 0 ? 0.12 : 0.55) : (frame == 0 ? 0.7 : SignConcepts.BITE + 0.02);
        return biteAt(signs, quick, p, strength, false);
    }

    /** A Doom's bite at {@code p} of the head's life on the walker carrying {@code signs}; the proposed head, or as shipped. */
    static Art biteAt(List<Sign> signs, boolean quick, double p, double strength, boolean shipped) {
        List<Sign> shown = new ArrayList<>(shipped ? signs : SignConcepts.underBite(signs, p, quick));
        if (!quick && p < SignConcepts.BITE) {
            shown.add(Sign.of(Status.DOOM, (int) Math.max(1, Math.round(strength * 3))));
        }
        boolean still = signs.stream().anyMatch(s -> s.status() == Status.FROZEN);
        return (g, cx, cy, cell, light, t) -> {
            SignConcepts.enemy(g, EnemyLook.CIRCLE, RankLook.GRUNT, WALKER, cx, cy, cell, light, 0, t, shown, Detail.CAPPED,
                    List.of());
            java.awt.Shape outline = BeingPainter.contour(EnemyBeings.of(EnemyLook.CIRCLE)
                    .drawn(BeingPose.standing(RankLook.GRUNT).withGait(still ? 0 : (t * 1.3) % 1)), 0, WALKER * cell, 77);
            java.awt.Shape body = java.awt.geom.AffineTransform.getTranslateInstance(cx, cy).createTransformedShape(outline);
            if (shipped) {
                SignConcepts.shippedDoomHead(g, body, WALKER * cell, cx, strength, p, quick, 1);
            } else {
                SignConcepts.doomHead(g, body, WALKER * cell, cx, strength, p, quick, 1);
            }
        };
    }

    private static Art signed(List<Sign> signs) {
        return (g, cx, cy, cell, light, t) -> SignConcepts.enemy(g, EnemyLook.CIRCLE, RankLook.GRUNT, WALKER, cx, cy, cell,
                light, 0, t, signs, Detail.CAPPED, List.of());
    }

    /** The outline of the walker the impacts and the light are drawn on, round its ground point. */
    private static java.awt.Shape walkerOutline(double cell) {
        return BeingPainter.contour(EnemyBeings.of(EnemyLook.CIRCLE).drawn(BeingPose.standing(RankLook.GRUNT).withGait(0.3)),
                Math.PI, WALKER * cell, 77);
    }

    // ------------------------------------------------------------------ signs

    /** Many signs on one enemy: the places, the worst case, a crowd at 1x, focus, stacks and the landing pop. */
    private static BufferedImage signs() {
        BufferedImage image = canvas(1240, 1690);
        Graphics2D g = pen(image);
        title(g, "Many signs on one enemy: a place for each kind, room in each place, focus by selection", 20, 26);
        int y = 44;
        // the worst case, uncapped and capped, at 3x and 1x
        List<Sign> worst = List.of(Sign.of(Status.SHIELDED), Sign.of(Status.DOOM), Sign.of(Status.BLIGHT),
                Sign.of(Status.TOLL, 10), Sign.of(Status.SUNDERED, 8), Sign.of(Status.BURN), Sign.of(Status.EXPOSED, 2),
                Sign.of(Status.VULNERABLE, 1), Sign.of(Status.CHILLED), Sign.of(Status.POISON), Sign.of(Status.SPRINTING));
        label(g, "The places (6x): the body (what it is), rising off it (what hurts over time), what holds it, the belt (marks and"
                + " weaknesses), the rim (a boon), the hex's aura round it all; over the head the rank badge and the pips", 20, y + 12);
        floor(g, 20, y + 18, 1200, 300, IRON);
        double six = CELL * 6;
        List<Sign> places = List.of(Sign.of(Status.DAZED), Sign.of(Status.BURN), Sign.of(Status.ANCHORED),
                Sign.of(Status.TOLL, 6), Sign.of(Status.SUNDERED, 20), Sign.of(Status.PRIORITY), Sign.of(Status.UNYIELDING),
                Sign.of(Status.DOOM, 2));
        SignConcepts.enemy(g, EnemyLook.CIRCLE, RankLook.GRUNT, WALKER, 330, y + 18 + 215, six, IRON.light(), 0, 1.4, places,
                Detail.ALL, List.of());
        String[] notes = {"body: dazed, its stars (every state shows)", "rising: burning (every one shows)", "hold: anchored (a chain to a weight)",
                "belt: Toll some, Sunder full, Priority (three, then beads)", "rim: unyielding (the strongest boon)",
                "round it: Doom's aura, as shipped (outside everything, over the fire)"};
        for (int i = 0; i < notes.length; i++) {
            label(g, notes[i], 640, y + 80 + i * 40);
        }
        y += 330;
        label(g, "The worst case: shield, Doom, Blight, Toll full, Sunder, Expose, Vulnerable, burn, poison, chill, sprint (an Elite,"
                + " 4.5x)", 20, y + 12);
        floor(g, 20, y + 18, 1200, 290, IRON);
        double cell = CELL * 4.5;
        label(g, "every sign", 60, y + 38);
        SignConcepts.enemy(g, EnemyLook.CIRCLE, RankLook.ELITE, 0.34, 220, y + 18 + 200, cell, IRON.light(), 0, 1.4, worst,
                Detail.ALL, List.of());
        label(g, "capped: three on the belt, one rim; body and rising all show", 440, y + 38);
        SignConcepts.enemy(g, EnemyLook.CIRCLE, RankLook.ELITE, 0.34, 620, y + 18 + 200, cell, IRON.light(), 0, 1.4, worst,
                Detail.CAPPED, List.of());
        label(g, "a Hexer selected: its hexes come forward, the rest of the belt dims", 840, y + 38);
        SignConcepts.enemy(g, EnemyLook.CIRCLE, RankLook.ELITE, 0.34, 1020, y + 18 + 200, cell, IRON.light(), 0, 1.4, worst,
                Detail.CAPPED, List.of(Status.DOOM, Status.BLIGHT));
        y += 320;
        // stacks
        label(g, "Stacks as one sign growing stronger: light, some, heavy, at the cap. The Info pane keeps the exact count. 2.5x", 20, y + 12);
        floor(g, 20, y + 18, 1200, 150, IRON);
        Object[][] stacks = {{Status.TOLL, 1}, {Status.TOLL, 5}, {Status.TOLL, 8}, {Status.TOLL, 10}, {Status.SUNDERED, 3},
                {Status.SUNDERED, 12}, {Status.SUNDERED, 20}, {Status.SINGED, 4}, {Status.SINGED, 10}};
        for (int i = 0; i < stacks.length; i++) {
            Status status = (Status) stacks[i][0];
            int n = (Integer) stacks[i][1];
            double x = 20 + 70 + i * 128;
            label(g, status.title + " " + n + "/" + status.cap, (int) x - 40, y + 34);
            SignConcepts.enemy(g, EnemyLook.CIRCLE, RankLook.GRUNT, WALKER, x, y + 18 + 112, CELL * 2.5, IRON.light(), 0, 1.2,
                    List.of(Sign.of(status, n)), Detail.CAPPED, List.of());
        }
        y += 180;
        // the landing pop and the fade before it ends
        label(g, "Quiet unless new: a status landing pops for a moment (frames 1-4), and fades before it runs out (5-6). 2.5x",
                20, y + 12);
        floor(g, 20, y + 18, 1200, 150, IRON);
        double[] pops = {0, 1, 0.6, 0.25, 0, 0};
        double[] left = {1, 1, 1, 1, 0.18, 0.06};
        for (int f = 0; f < 6; f++) {
            double x = 20 + 100 + f * 196;
            List<Sign> landing = new ArrayList<>(List.of(Sign.of(Status.SUNDERED, 4)));
            if (f > 0) {
                landing.add(Sign.of(Status.VULNERABLE, 1).popping(pops[f]).ending(left[f]));
            }
            SignConcepts.enemy(g, EnemyLook.CIRCLE, RankLook.GRUNT, WALKER, x, y + 18 + 112, CELL * 2.5, IRON.light(), 0,
                    1.2 + f * 0.1, landing, Detail.CAPPED, List.of());
        }
        y += 180;
        // hiding
        label(g, "Hidden, as today: the cloak coming on (frames 1-3, solid to its ghost: a pale silhouette, its whole edge"
                + " drawn), then hidden with signs (faint), then burning: a fire shows it to the towers, so it is solid again. 2.5x", 20, y + 12);
        floor(g, 20, y + 18, 1200, 150, IRON);
        double[] coming = {1, 0.5, 0};
        for (int f = 0; f < 5; f++) {
            double x = 20 + 100 + f * 245;
            List<Sign> hidden = new ArrayList<>(List.of(Sign.of(Status.INVISIBLE).popping(f < 3 ? coming[f] : 0)));
            if (f == 3) {
                hidden.add(Sign.of(Status.SUNDERED, 8));
                hidden.add(Sign.of(Status.TOLL, 4));
            }
            if (f == 4) {
                hidden.add(Sign.of(Status.BURN));
                hidden.add(Sign.of(Status.SUNDERED, 8));
            }
            SignConcepts.enemy(g, EnemyLook.CIRCLE, RankLook.GRUNT, WALKER, x, y + 18 + 112, CELL * 2.5, IRON.light(), 0,
                    1.2 + f * 0.1, hidden, Detail.CAPPED, List.of());
        }
        y += 180;
        // a crowd at 1x: beads, then a Sniper selected
        List<List<Sign>> crowd = crowd();
        label(g, "A crowded lane at 1x: the belt as beads; past three, a pile", 20, y + 12);
        crowdLane(g, 20, y + 18, crowd, Detail.BEADS, List.of(), 1);
        y += 140;
        label(g, "The same lane, a Sniper selected: its Expose and Vulnerable stand full size on every enemy, the rest of the belt dims", 20,
                y + 12);
        crowdLane(g, 20, y + 18, crowd, Detail.BEADS, List.of(Status.EXPOSED, Status.VULNERABLE, Status.PRIORITY), 1);
        y += 140;
        label(g, "The same lane at 1.5x: full signs, capped", 20, y + 12);
        crowdLane(g, 20, y + 18, crowd, Detail.CAPPED, List.of(), 1.5);
        g.dispose();
        return image;
    }

    private static List<List<Sign>> crowd() {
        Status[][] sets = {{Status.BURN, Status.SUNDERED}, {Status.CHILLED, Status.TOLL, Status.EXPOSED},
                {Status.POISON, Status.VULNERABLE}, {Status.SHIELDED, Status.UNYIELDING}, {Status.TOLL, Status.SUNDERED,
                Status.CRACKED, Status.UNRAVELED, Status.SINGED}, {Status.BLEEDING}, {Status.FROZEN, Status.EXPOSED},
                {Status.DOOM, Status.TOLL}, {Status.SPRINTING}, {Status.BURN, Status.POISON, Status.IRRADIATED, Status.PRIORITY},
                {Status.TARRED, Status.SCORCHED}, {Status.HEALING, Status.SUNDERED}, {Status.DAZED, Status.EXPOSED,
                Status.VULNERABLE}, {Status.BLIGHT, Status.SICKENED}};
        List<List<Sign>> crowd = new ArrayList<>();
        for (Status[] set : sets) {
            List<Sign> signs = new ArrayList<>();
            for (Status s : set) {
                signs.add(Sign.of(s));
            }
            crowd.add(signs);
        }
        return crowd;
    }

    private static void crowdLane(Graphics2D g, int x, int y, List<List<Sign>> crowd, Detail detail, List<Status> focus,
            double zoom) {
        floor(g, x, y, 1200, 110, IRON);
        double cell = CELL * zoom;
        g.setColor(mix(IRON.floor(), Color.WHITE, 0.07));
        g.fillRect(x, (int) (y + 64 - cell * 0.42), 1200, (int) (cell * 0.84));
        EnemyLook[] looks = {EnemyLook.CIRCLE, EnemyLook.SQUARE, EnemyLook.TRIANGLE, EnemyLook.CIRCLE, EnemyLook.GOLEM};
        double[] radii = {0.30, 0.34, 0.30, 0.30, 0.42};
        int n = zoom > 1 ? 10 : crowd.size();
        double step = 1160.0 / n;
        for (int i = 0; i < n; i++) {
            SignConcepts.enemy(g, looks[i % looks.length], RankLook.GRUNT, radii[i % radii.length], x + 30 + i * step,
                    y + 64 + (i % 2) * 6, cell, IRON.light(), 0, 1 + i * 0.41, crowd.get(i), detail, focus);
        }
    }

    // ------------------------------------------------------------------ panels

    /** Paints one panel's content round its ground point. */
    @FunctionalInterface
    interface Art {
        void paint(Graphics2D g, double cx, double cy, double cell, SceneLight light, double t);
    }

    record Panel(String caption, String note, Art art) {
    }

    /** Rows of panels at {@code zoom}, each row titled; returns the sheet. */
    static BufferedImage panels(String heading, double zoom, int panelWidth, int panelHeight, int perRow,
            List<Object> rowsAndPanels) {
        int rows = 0;
        int inRow = 0;
        int titles = 0;
        for (Object o : rowsAndPanels) {
            if (o instanceof String) {
                titles++;
                if (inRow > 0) {
                    rows++;
                }
                inRow = 0;
            } else {
                if (inRow == perRow) {
                    rows++;
                    inRow = 0;
                }
                inRow++;
            }
        }
        rows++;
        int width = 20 + perRow * (panelWidth + 8) + 12;
        BufferedImage image = canvas(width, 50 + titles * 26 + rows * (panelHeight + 40) + 20);
        Graphics2D g = pen(image);
        title(g, heading, 20, 26);
        double cell = CELL * zoom;
        int y = 40;
        int column = 0;
        boolean first = true;
        for (Object o : rowsAndPanels) {
            if (o instanceof String row) {
                if (!first && column > 0) {
                    y += panelHeight + 40;
                }
                column = 0;
                g.setFont(TITLE_FONT.deriveFont(12f));
                g.setColor(TITLE);
                g.drawString(row, 20, y + 16);
                y += 26;
                first = false;
                continue;
            }
            Panel panel = (Panel) o;
            if (column == perRow) {
                column = 0;
                y += panelHeight + 40;
            }
            int x = 20 + column * (panelWidth + 8);
            floor(g, x, y, panelWidth, panelHeight, IRON);
            java.awt.Shape clip = g.getClip();
            g.clipRect(x, y, panelWidth, panelHeight);
            panel.art().paint(g, x, y + panelHeight * 0.78, cell, IRON.light(), 1.3 + column * 0.7);
            g.setClip(clip);
            label(g, panel.caption(), x + 2, y + panelHeight + 14);
            g.setColor(new Color(0x80848c));
            g.drawString(panel.note(), x + 2, y + panelHeight + 28);
            column++;
        }
        g.dispose();
        return image;
    }

    /** A walker standing at ({@code x}, {@code y}) cells from a panel's ground point. */
    static void walker(Graphics2D g, double cx, double cy, double x, double y, double cell, SceneLight light) {
        java.awt.geom.AffineTransform before = g.getTransform();
        g.translate(cx + x * cell, cy + y * cell);
        BeingPainter.paint(g, EnemyBeings.of(EnemyLook.CIRCLE).drawn(BeingPose.standing(RankLook.GRUNT).withGait(0.3)), Math.PI,
                WALKER * cell, light, 77);
        g.setTransform(before);
    }

    /** A point on a lobbed arc from {@code x0} to {@code x1}, {@code s} of the way, {@code high} cells at its top. */
    static double[] arc(double x0, double x1, double high, double s) {
        return new double[] {x0 + (x1 - x0) * s, high * 4 * s * (1 - s)};
    }

    // ------------------------------------------------------------------ shots

    // ------------------------------------------------------------------ fire

    /** A proposed tower standing at ({@code x}, {@code y}) cells from a panel's ground point. */
    static void tower(Graphics2D g, Being being, double cx, double cy, double x, double y, double cell, SceneLight light) {
        java.awt.geom.AffineTransform before = g.getTransform();
        g.translate(cx + x * cell, cy + y * cell);
        BeingPainter.paint(g, being, 0, cell, light, 11);
        g.setTransform(before);
    }

    /** A Scorcher at the left of a panel pouring at enemies standing in its stream, they burning as today. */
    private static Art scorcher(java.util.function.Function<TowerConcepts.Pose, Being> design, double nozzle, double high,
            FireConcepts.Tones tones, double fan, FireConcepts.Bands bands, double[] heat) {
        return (g, cx, cy, cell, light, t) -> {
            tower(g, design.apply(TowerConcepts.Pose.at(2).aiming(0).after(t)), cx, cy, 0.6, -0.25, cell, light);
            double sx = cx + (0.6 + nozzle) * cell;
            double sy = cy - 0.25 * cell + EffectConcepts.up(high, cell);
            double ex = cx + 3.6 * cell;
            double ey = cy - 0.2 * cell;
            java.awt.Shape[] bodies = new java.awt.Shape[heat.length];
            for (int i = 0; i < heat.length; i++) {
                bodies[i] = FireConcepts.body(g, cx + (1.9 + 1.1 * i) * cell, cy - 0.15 * cell, cell, light, t + i);
            }
            FireConcepts.streams(g, List.of(new FireConcepts.Jet(sx, sy, ex, ey, tones, fan, bands)), cell, t, light);
            for (int i = 0; i < heat.length; i++) {
                FireConcepts.burning(g, bodies[i], sx, sy, cell, light, heat[i], heat[i] * 0.8, tones, true, t + i);
            }
        };
    }

    private static Art scorcher(java.util.function.Function<TowerConcepts.Pose, Being> design, FireConcepts.Tones tones,
            FireConcepts.Bands bands) {
        return scorcher(design, 0.47, 0.64, tones, 0.15, bands, new double[] {0.3, 0.45 + 0.55 * bands.heat()});
    }

    private static BufferedImage fire() {
        List<Object> all = new ArrayList<>();
        java.util.function.Function<TowerConcepts.Pose, Being> plain = p -> TowerConcepts.scorcher(p, false, false);
        all.add("The Scorcher's stream: long tongues round a middle and a core; an enemy in it burns as today: a dark body, a rim"
                + " as hot as the fire, flame licking round it, flames standing on it");
        all.add(new Panel("Flame", "the rim orange where it was touched, yellow deep in", scorcher(plain, FireConcepts.FLAME,
                FireConcepts.Bands.BARE)));
        all.add(new Panel("Dragon's Breath", "deeper red, gold at its heart, a wider throat", scorcher(
                p -> TowerConcepts.scorcher(p, false, true), 0.47, 0.6, FireConcepts.DRAGON, 0.3, FireConcepts.Bands.BARE,
                new double[] {0.3, 0.55})));
        all.add(new Panel("Soulfire", "violet-blue fire, violet rims going white", scorcher(
                p -> TowerConcepts.scorcher(p, true, false), FireConcepts.SOUL, FireConcepts.Bands.BARE)));
        all.add(new Panel("Wide Nozzle", "the same fire fanned wide and flat", scorcher(
                p -> TowerConcepts.scorcher(p.with(TowerConcepts.Pick.WIDE_NOZZLE), false, false), 0.47, 0.64, FireConcepts.FLAME,
                0.55, FireConcepts.Bands.BARE, new double[] {0.3, 0.55})));
        all.add("Its middle and core follow its nodes, as today: small on a bare tower, grown by the Core, white and blue under"
                + " Blue Flame; the rims go white, then blue, as hot");
        all.add(new Panel("Bare", "a short middle, a small warm core", scorcher(plain, FireConcepts.FLAME, FireConcepts.Bands.BARE)));
        all.add(new Panel("Core", "both bands grown, the core white-hot", scorcher(plain, FireConcepts.FLAME,
                FireConcepts.Bands.CORE)));
        all.add(new Panel("Blue Flame", "the middle white, the core blue, rims blue-white", scorcher(plain, FireConcepts.FLAME,
                FireConcepts.Bands.BLUE_FLAME)));
        all.add(new Panel("Soulfire with Blue Flame", "the same rule in Soulfire's tones", scorcher(
                p -> TowerConcepts.scorcher(p, true, false), FireConcepts.SOUL, FireConcepts.Bands.BLUE_FLAME)));
        all.add("Merging, as today: every layer of every stream of one fire is one path filled once, and every burning ground"
                + " one patch; the burn stays on an enemy after it leaves the fire");
        all.add(new Panel("Two streams crossing", "one flame where they cross, no doubled glow", (g, cx, cy, cell, light, t) -> {
            tower(g, TowerConcepts.scorcher(TowerConcepts.Pose.at(2).aiming(-0.35).after(t), false, false), cx, cy, 0.7, 0.1, cell,
                    light);
            tower(g, TowerConcepts.scorcher(TowerConcepts.Pose.at(2).aiming(0.5).after(t), false, false), cx, cy, 0.7, -1.3, cell,
                    light);
            java.awt.Shape b = FireConcepts.body(g, cx + 2.6 * cell, cy - 0.55 * cell, cell, light, t);
            double ax = cx + 1.15 * cell;
            double ay = cy + 0.1 * cell + EffectConcepts.up(0.64, cell) - 0.15 * cell;
            double bx = cx + 1.15 * cell;
            double by = cy - 1.3 * cell + EffectConcepts.up(0.64, cell) + 0.2 * cell;
            FireConcepts.streams(g, List.of(new FireConcepts.Jet(ax, ay, cx + 3.9 * cell, cy - 1.2 * cell, FireConcepts.FLAME, 0.2,
                    FireConcepts.Bands.CORE), new FireConcepts.Jet(bx, by, cx + 3.9 * cell, cy + 0.05 * cell, FireConcepts.FLAME, 0.2,
                    FireConcepts.Bands.CORE)), cell, t, light);
            FireConcepts.burning(g, b, cx + 1.2 * cell, cy - 0.55 * cell, cell, light, 1.1, 0.9, FireConcepts.FLAME, true, t);
        }));
        all.add(new Panel("Out of the fire, still burning", "no rim or licks; the burn's flames ride on it", (g, cx, cy, cell, light,
                t) -> {
            for (int i = 0; i < 3; i++) {
                java.awt.Shape b = FireConcepts.body(g, cx + (1.0 + 1.3 * i) * cell, cy - 0.2 * cell, cell, light, t + i);
                double top = b.getBounds2D().getMinY() - (cy - 0.2 * cell);
                double x = cx + (1.0 + 1.3 * i) * cell;
                int k = i;
                EffectConcepts.paint(g, x, cy - 0.2 * cell, cell, light, 87 + i, 1, w -> {
                    EffectConcepts.fire(w, -0.1, 0.02, -top / cell / BeingPainter.LIFT * 0.55, 0.2, -0.1, t + k,
                            FireConcepts.FLAME.outer(), FireConcepts.FLAME.mid(), FireConcepts.FLAME.core());
                    EffectConcepts.fire(w, 0.1, 0.03, -top / cell / BeingPainter.LIFT * 0.5, 0.15, -0.1, t + k + 2,
                            FireConcepts.FLAME.outer(), FireConcepts.FLAME.mid(), FireConcepts.FLAME.core());
                });
            }
        }));
        all.add("Napalm: an enemy the blast catches flashes with the rim and catches fire; one standing in burning ground burns as"
                + " in a stream, its rim orange, the flames round it standing");
        all.add(new Panel("A Napalm blast catching enemies", "early, half way, late: the rim flashes, the burn stays",
                (g, cx, cy, cell, light, t) -> {
                    double[] frames = {0.12, 0.35, 0.7};
                    for (int k = 0; k < 3; k++) {
                        double f = frames[k];
                        double bx = cx + (0.95 + 1.85 * k) * cell;
                        double by = cy - 0.3 * cell;
                        ImpactConcepts.paint(g, ImpactConcepts.Kind.NAPALM, f, bx, by, cell * 0.8, light, 0.9, Color.WHITE);
                        for (int side = -1; side <= 1; side += 2) {
                            java.awt.Shape b = FireConcepts.body(g, bx + side * 0.45 * cell, by + 0.15 * cell, cell * 0.8, light,
                                    t + side);
                            double flash = Math.max(0, 1 - f / 0.45);
                            FireConcepts.burning(g, b, bx, by, cell * 0.8, light, 0.2 + 0.8 * flash, 0.2 + 0.5 * flash,
                                    FireConcepts.FLAME, flash > 0.3, t + side);
                        }
                    }
                }));
        all.add(new Panel("Burning ground, two shells overlapping", "one patch, one edge, flames standing once",
                (g, cx, cy, cell, light, t) -> {
                    FireConcepts.ground(g, cx + 2.2 * cell, cy - 0.35 * cell, new double[][] {{-0.5, 0, 0.95}, {0.55, 0.05, 0.95}},
                            cell, light, FireConcepts.FLAME, t);
                    java.awt.Shape b = FireConcepts.body(g, cx + 2.3 * cell, cy - 0.25 * cell, cell, light, t);
                    FireConcepts.burning(g, b, cx + 2.3 * cell, cy + 0.6 * cell, cell, light, 0.35, 0.55, FireConcepts.FLAME, false,
                            t);
                }));
        return panels("Fire, proposed (2.5x, Iron Crossing)", 2.5, 600, 210, 2, all);
    }

    // ------------------------------------------------------------------ zones

    // ------------------------------------------------------------------ the Nuke

    private static BufferedImage nuke() {
        BufferedImage image = canvas(1240, 1566);
        Graphics2D g = pen(image);
        title(g, "The Nuke: a mushroom of fire drawn as the Scorcher's flame, compact, and its flash as light, not a whiteout", 20, 26);
        int y = 40;
        double[] frames = {0.04, 0.12, 0.26, 0.45, 0.65, 0.86};
        java.awt.Shape clip = g.getClip();
        label(g, "A fire mushroom (1.5x): warm throughout, gold on top and red beneath, each puff in three flat tones, fire in"
                + " the gaps; it dies to a dull red", 20, y + 12);
        for (int i = 0; i < frames.length; i++) {
            int fx = 20 + (i % 3) * 404;
            int fy = y + 18 + (i / 3) * 256;
            floor(g, fx, fy, 396, 250, IRON);
            g.clipRect(fx, fy, 396, 250);
            NukeConcepts.mushroom(g, frames[i], fx + 198, fy + 165, CELL * 1.5, IRON.light());
            g.setClip(clip);
        }
        y += 18 + 2 * 256 + 8;
        double cell = CELL * 1.5;
        String[] captions = {"Today at its peak: 88% white over the board, every enemy a dark silhouette (1.5x)",
                "Proposed at its peak: white-hot round the blast, a quarter far off, rims lit toward it, shadows thrown away",
                "Today, half way through (at super-fast this whole moment is one frame)",
                "Proposed, half way through: the light eases down over 0.6 s, whatever the speed"};
        for (int i = 0; i < 4; i++) {
            int x = 20 + (i % 2) * 608;
            int py = y + (i / 2) * 272;
            label(g, captions[i], x, py + 12);
            g.clipRect(x, py + 18, 592, 240);
            NukeConcepts.board(g, x, py + 18, 592, 240, cell, IRON.light(), x + 300, py + 18 + 115, i % 2 == 0,
                    i < 2 ? 1 : 0.5);
            g.setClip(clip);
        }
        y += 2 * 272 + 6;
        label(g, "How bright the whole board gets over 1.5 s, at each speed", 20, y + 12);
        NukeConcepts.chart(g, 20, y + 18, 1200, 300);
        g.dispose();
        return image;
    }

    // ------------------------------------------------------------------ abilities

    private static BufferedImage abilities() {
        AbilityConcepts.Cast[] casts = AbilityConcepts.Cast.values();
        int strip = 140;
        BufferedImage image = canvas(1240, 60 + (casts.length + 3) * (strip + 24));
        Graphics2D g = pen(image);
        title(g, "Enemy abilities, proposed (2x): every caster winds up, the release keeps its family ring shape, and what it did shows on whoever"
                + " it reaches", 20, 26);
        double cell = CELL * 2;
        double[] frames = {0.15, 0.38, 0.5, 0.65, 0.92};
        String[] beats = {"wind-up", "wind-up", "release", "what it did", "after"};
        int y = 40;
        for (AbilityConcepts.Cast cast : casts) {
            label(g, cast.title, 20, y + 12);
            floor(g, 20, y + 18, 1200, strip, IRON);
            java.awt.Shape clip = g.getClip();
            g.clipRect(20, y + 18, 1200, strip);
            for (int i = 0; i < frames.length; i++) {
                double cx = 20 + 120 + i * 240;
                g.setColor(new Color(0x80848c));
                g.setFont(LABEL_FONT);
                g.drawString(beats[i], (int) cx - 110, y + 32);
                AbilityConcepts.paint(g, cast, frames[i], cx, y + 18 + strip * 0.68, cell, IRON.light(), 1 + i * 0.4);
            }
            g.setClip(clip);
            y += strip + 24;
        }
        // every family's colour side by side at play size, beside the player's own cool grounds
        label(g, "Each cast family in the colour of what it gives, at the release, 1x: then the player's own Frost ground, Ice Wake"
                + " and Haste ground to tell them from", 20, y + 12);
        floor(g, 20, y + 18, 1200, strip, IRON);
        AbilityConcepts.Cast[] side = {AbilityConcepts.Cast.HEAL_ALLIES, AbilityConcepts.Cast.WARD_ALLIES,
                AbilityConcepts.Cast.BOON_SELF, AbilityConcepts.Cast.BOON_ALLIES, AbilityConcepts.Cast.HIDE,
                AbilityConcepts.Cast.SUMMON, AbilityConcepts.Cast.SHOVE, AbilityConcepts.Cast.REWIND,
                AbilityConcepts.Cast.HEX_TOWERS};
        String[] names = {"Heal", "Ward", "Boon: Sprint", "Boon: Hasten", "Hide", "Summon", "Shove", "Rewind", "Hex"};
        java.awt.Shape sideClip = g.getClip();
        g.clipRect(20, y + 18, 1200, strip);
        for (int i = 0; i < side.length; i++) {
            double cx = 20 + 50 + i * 92;
            g.setColor(new Color(0x80848c));
            g.setFont(LABEL_FONT);
            g.drawString(names[i], (int) cx - 40, y + 32);
            AbilityConcepts.paint(g, side[i], 0.44, cx, y + 18 + strip * 0.62, CELL, IRON.light(), 1.3);
        }
        ZoneConcepts.Zone[] own = {ZoneConcepts.Zone.FROST, ZoneConcepts.Zone.ICE_WAKE, ZoneConcepts.Zone.HASTE};
        String[] ownNames = {"Frost ground", "Ice Wake", "Haste ground"};
        for (int i = 0; i < own.length; i++) {
            double cx = 20 + 50 + (side.length + i) * 92 + 20;
            g.setColor(new Color(0x80848c));
            g.setFont(LABEL_FONT);
            g.drawString(ownNames[i], (int) cx - 40, y + 32);
            ZoneConcepts.paint(g, own[i], cx, y + 18 + strip * 0.62, 1.0, CELL, IRON.light(), 1.3);
        }
        g.setClip(sideClip);
        y += strip + 24;
        label(g, "A support aura breathes now and then, like the Beacon's light: it swells to its reach and lights its allies' rims;"
                + " steady while its caster is selected (last frame). 1.5x", 20, y + 12);
        int tall = 2 * strip;
        floor(g, 20, y + 18, 1200, tall, IRON);
        java.awt.Shape clip = g.getClip();
        g.clipRect(20, y + 18, 1200, tall);
        double[] breaths = {0, 0.3, 0.55, 0.8};
        for (int i = 0; i < 5; i++) {
            double cx = 20 + 125 + i * 240;
            AbilityConcepts.breath(g, i < 4 ? breaths[i] : 0, i == 4, cx, y + 18 + tall * 0.55, CELL * 1.5, IRON.light(), 1);
        }
        g.setClip(clip);
        g.dispose();
        return image;
    }

    // ------------------------------------------------------------------ signals

    private static final double HEAD = 0.6;

    private static void bars(Graphics2D g, double cx, double cy, double x, double cell, double health, double shield, double cast,
            Color castColor) {
        SignalConcepts.bars(g, cx + x * cell, cy - HEAD * cell, cell, health, shield, cast, castColor);
    }

    private static BufferedImage signals() {
        List<Object> all = new ArrayList<>();
        Color sniper = new Color(0x9cc06a);
        Color mortar = new Color(0xd09a5a);
        all.add("Over the enemy: bars, rank and affixes as symbols, flat and in one fixed light on every level; the same at 1x");
        all.add(new Panel("Bars", "whole, hurt, shielded, casting a heal", (g, cx, cy, cell, light, t) -> {
            double[][] at = {{0.7, 1, 0, 0}, {1.95, 0.45, 0, 0}, {3.2, 0.7, 0.4, 0}, {4.45, 0.8, 0, 0.6}};
            for (double[] a : at) {
                walker(g, cx, cy, a[0], 0, cell, light);
                bars(g, cx, cy, a[0], cell, a[1], a[2], a[3], AbilityConcepts.HEAL);
            }
        }));
        all.add(new Panel("Rank", "grunt bare, then chevron, two, star, crown", (g, cx, cy, cell, light, t) -> {
            for (int r = 0; r < 5; r++) {
                double x = 0.55 + r * 1.0;
                walker(g, cx, cy, x, 0, cell, light);
                bars(g, cx, cy, x, cell, 1, 0, 0, Color.WHITE);
                if (r > 0) {
                    int rank = r;
                    SignalConcepts.rank(g, rank, cx + (x - 0.44) * cell, cy - (HEAD - 0.02) * cell, Math.max(10, 0.2 * cell));
                }
            }
        }));
        all.add(new Panel("Affixes", "coins of the affix colour, their pictogram kept", (g, cx, cy, cell, light, t) -> {
            Color[] tones = {new Color(0xe86a5a), new Color(0x6ab0e8), new Color(0x9ad86a)};
            for (int n = 1; n <= 3; n++) {
                double x = 0.9 + (n - 1) * 1.6;
                walker(g, cx, cy, x, 0, cell, light);
                bars(g, cx, cy, x, cell, 1, 0, 0, Color.WHITE);
                for (int i = 0; i < n; i++) {
                    SignalConcepts.pip(g, cx + x * cell + (i - (n - 1) / 2.0) * 0.2 * cell, cy - (HEAD + 0.12) * cell, 0.07 * cell,
                            tones[i], i + 1);
                }
            }
        }));
        all.add(new Panel("Cast bar", "walks as it casts (hollow), stands (filled), released, broken", (g, cx, cy, cell, light, t) -> {
            SignalConcepts.Cast[] states = SignalConcepts.Cast.values();
            double[] shares = {0.45, 0.7, 1, 0.55};
            for (int i = 0; i < states.length; i++) {
                double x = 0.7 + i * 1.25;
                walker(g, cx, cy, x, 0, cell, light);
                double w = Math.max(20, 0.62 * cell);
                double h = Math.max(2.4, 0.05 * cell);
                SignalConcepts.bars(g, cx + x * cell, cy - HEAD * cell, cell, 0.8, 0, 0, Color.WHITE);
                SignalConcepts.castBar(g, cx + x * cell - w / 2, cy - HEAD * cell + h + Math.max(2, h * 0.9), w, h, shares[i],
                        AbilityConcepts.HEAL, states[i], cell);
            }
        }));
        all.add(new Panel("Selected enemy", "a hairline at its feet over a faint halo, tilted with the board", (g, cx, cy, cell, light, t) -> {
            walker(g, cx, cy, 1.2, 0, cell, light);
            SignalConcepts.selectEnemy(g, cx + 3.2 * cell, cy, cell);
            walker(g, cx, cy, 3.2, 0, cell, light);
            bars(g, cx, cy, 3.2, cell, 0.6, 0, 0, Color.WHITE);
        }));
        all.add(new Panel("At 1x", "bars, a crown, a shield, a cast, two affixes, selected", (g, cx, cy, cell, light, t) -> {
            double c = cell / 2;
            for (int i = 0; i < 6; i++) {
                double x = 1.2 + i * 1.3;
                if (i == 3) {
                    SignalConcepts.selectEnemy(g, cx + x * c, cy, c);
                }
                walker(g, cx, cy, x, 0, c, light);
                SignalConcepts.bars(g, cx + x * c, cy - HEAD * c, c, 1 - i * 0.12, i == 2 ? 0.5 : 0, i == 4 ? 0.5 : 0,
                        AbilityConcepts.WARD);
                if (i == 1) {
                    SignalConcepts.rank(g, 4, cx + (x - 0.44) * c, cy - (HEAD - 0.02) * c, Math.max(10, 0.2 * c));
                }
                if (i == 5) {
                    for (int k = 0; k < 2; k++) {
                        SignalConcepts.pip(g, cx + x * c + (k - 0.5) * 0.25 * c, cy - (HEAD + 0.2) * c, Math.max(2.5, 0.07 * c),
                                k == 0 ? new Color(0xe86a5a) : new Color(0x6ab0e8), 1);
                    }
                }
            }
        }));
        all.add("On the board: the selection, the reach, the ghost and the marks, in each tower's own colour instead of pink");
        all.add(new Panel("Selected tower", "lit footing, its reach a hairline in its colour", (g, cx, cy, cell, light, t) -> {
            SignalConcepts.selectTower(g, cx + 2.4 * cell, cy - 0.5 * cell, cell, sniper, 1.6, 0);
            tower(g, TowerConcepts.sniper(TowerConcepts.Pose.at(2).aiming(-0.6)), cx, cy, 2.4, -0.5, cell, light);
        }));
        all.add(new Panel("With a dead zone", "the Mortar: inside its minimum range darker", (g, cx, cy, cell, light, t) -> {
            SignalConcepts.selectTower(g, cx + 2.4 * cell, cy - 0.5 * cell, cell, mortar, 1.7, 0.7);
            tower(g, TowerConcepts.mortar(TowerConcepts.Pose.at(2).aiming(-0.6)), cx, cy, 2.4, -0.5, cell, light);
        }));
        all.add(new Panel("Placing", "green builds, amber short of credits, red blocked; reach on each; guides", (g, cx, cy, cell, light,
                t) -> {
            SignalConcepts.guides(g, cx + 3 * cell, cy - 0.9 * cell, cell, cx, cy - 156, cx + 380, cy + 44);
            SignalConcepts.Placing[] states = SignalConcepts.Placing.values();
            for (int i = 0; i < states.length; i++) {
                SignalConcepts.ghost(g, TowerConcepts.burst(TowerConcepts.Pose.at(0)), cx + (1 + 2 * i) * cell, cy - 0.9 * cell,
                        cell, light, states[i], 0.85);
            }
        }));
        all.add(new Panel("Path marks", "a dim dash trail traces the course; chevrons travel along it", (g, cx, cy, cell, light,
                t) -> {
            lane(g, (int) cx, (int) (cy - 0.78 * 200), 380, 200, cell, IRON);
            double ly = cy - 0.78 * 200 + 200 * 0.66;
            for (int i = 0; i < 12; i++) {
                SignalConcepts.dash(g, cx + (0.25 + i * 0.5) * cell, ly, 0.2 * cell, 0, mix(IRON.lane(), Color.WHITE, 0.25), 0.35);
            }
            double run = (t * 0.4) % 1.5;
            for (int i = 0; i < 4; i++) {
                double x = 0.3 + run + i * 1.5;
                if (x < 5.8) {
                    // a faint wake behind each, as it travels
                    SignalConcepts.chevron(g, cx + (x - 0.18) * cell, ly, 0.28 * cell, 0, mix(IRON.lane(), Color.WHITE, 0.5), 0.2);
                    SignalConcepts.chevron(g, cx + x * cell, ly, 0.28 * cell, 0, mix(IRON.lane(), Color.WHITE, 0.5), 0.75);
                }
            }
        }));
        all.add(new Panel("Upgrade, refund", "symbols: an arrow over it, a coin at its foot",
                (g, cx, cy, cell, light, t) -> {
                    tower(g, TowerConcepts.burst(TowerConcepts.Pose.at(1)), cx, cy, 0.9, -0.4, cell, light);
                    SignalConcepts.upgradeArrow(g, cx + 0.9 * cell, cy - 1.25 * cell, Math.max(11, 0.24 * cell), t);
                    tower(g, TowerConcepts.sniper(TowerConcepts.Pose.at(1)), cx, cy, 2.6, -0.4, cell, light);
                    SignalConcepts.refund(g, cx + 2.95 * cell, cy - 0.15 * cell, Math.max(9, 0.18 * cell), 1);
                }));
        all.add(new Panel("Jammed  (R14)", "light (lamp low), hard (lamp flaring); beside a Backlash Hexer",
                (g, cx, cy, cell, light, t) -> {
                    double[] strengths = {0.25, 1};
                    for (int i = 0; i < strengths.length; i++) {
                        Being jammed = TowerConcepts.sniper(SignalConcepts.guttering(TowerConcepts.Pose.at(1), t + i));
                        tower(g, jammed, cx, cy, 0.9 + 1.7 * i, -0.4, cell, light);
                        SignalConcepts.jammed(g, java.awt.geom.AffineTransform.getTranslateInstance(cx + (0.9 + 1.7 * i) * cell,
                                cy - 0.4 * cell).createTransformedShape(BeingPainter.contour(jammed, 0, cell, 11)),
                                cx + (0.9 + 1.7 * i) * cell, cell, strengths[i], i, t + i);
                    }
                    tower(g, TowerConcepts.hexer(TowerConcepts.Pose.at(2).with(TowerConcepts.Pick.BACKLASH).after(t)), cx, cy,
                            4.3, -0.4, cell, light);
                }));
        return panels("Signals, proposed (2x, Iron Crossing). The Toll ring and the silence mark are signs (see signs.png);"
                + " the crit and the miss are moments (see impacts.png)", 2, 380, 200, 3, all);
    }

    // ------------------------------------------------------------------ tower moments

    // ------------------------------------------------------------------ impacts

    // ------------------------------------------------------------------ painting

    static Color mix(Color a, Color b, double t) {
        return TowerConcepts.mix(a, b, t);
    }

    static void floor(Graphics2D g, int x, int y, int w, int h, Place place) {
        g.setPaint(new GradientPaint(0, y, place.far(), 0, y + h, place.floor()));
        g.fillRect(x, y, w, h);
    }

    /** The lane's band through a scene, under where its enemies walk. */
    static void lane(Graphics2D g, int x, int y, int w, int h, double cell, Place place) {
        g.setColor(mix(place.floor(), Color.WHITE, 0.06));
        g.fillRect(x, (int) (y + h * 0.66 - cell * 0.42), w, (int) (cell * 0.84));
    }

    static BufferedImage canvas(int width, int height) {
        BufferedImage image = new BufferedImage(width, height, BufferedImage.TYPE_INT_RGB);
        Graphics2D g = image.createGraphics();
        g.setColor(BACK);
        g.fillRect(0, 0, width, height);
        g.dispose();
        return image;
    }

    static Graphics2D pen(BufferedImage image) {
        Graphics2D g = image.createGraphics();
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
        g.setRenderingHint(RenderingHints.KEY_STROKE_CONTROL, RenderingHints.VALUE_STROKE_PURE);
        return g;
    }

    static void title(Graphics2D g, String text, int x, int y) {
        g.setFont(TITLE_FONT);
        g.setColor(TITLE);
        g.drawString(text, x, y);
    }

    static void label(Graphics2D g, String text, int x, int y) {
        g.setFont(LABEL_FONT);
        g.setColor(LABEL);
        g.drawString(text, x, y);
    }
}
