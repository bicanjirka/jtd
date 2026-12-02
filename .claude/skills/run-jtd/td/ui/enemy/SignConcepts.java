package td.ui.enemy;

import td.ui.being.*;
import td.ui.enemy.TowerConcepts.Works;
import td.ui.paint.SceneLight;
import td.ui.render.EnemyLook;
import td.ui.render.RankLook;

import java.awt.AlphaComposite;
import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Composite;
import java.awt.Graphics2D;
import java.awt.Shape;
import java.awt.geom.AffineTransform;
import java.awt.geom.Rectangle2D;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

import static td.ui.enemy.EffectConcepts.alpha;
import static td.ui.enemy.EffectConcepts.mix;

/**
 * Concept art for the effects revamp's statuses: every status as a sign of its own in one of five places round the
 * enemy (the body, what rises off it, what holds it, a belt of small signs at its feet, a rim of light for a boon), on
 * the game's own enemies. Lab code.
 */
final class SignConcepts {

    /** Where a status shows. */
    enum Place {
        BODY, RISING, HOLD, BELT, BOON, KEPT, OVER
    }

    /** Every status an enemy can carry, with its place, its colour and its cap of stacks (0 none). */
    enum Status {
        FROZEN("Frozen", Place.BODY, new Color(150, 220, 255), 0),
        FROZEN_RUBY("Frozen, Ruby", Place.BODY, new Color(0xD0, 0x40, 0x5A), 0),
        FROZEN_SHADE("Frozen, Shade", Place.BODY, new Color(0x5A, 0x60, 0x74), 0),
        SHIELDED("Shielded", Place.BODY, new Color(220, 220, 100), 0),
        INVISIBLE("Invisible", Place.BODY, new Color(180, 180, 180), 0),
        DAZED("Dazed", Place.BODY, new Color(255, 235, 120), 0),
        BURN("Burning", Place.RISING, new Color(255, 120, 40), 0),
        SOULFIRE("Soulfire", Place.RISING, new Color(90, 150, 255), 0),
        POISON("Poisoned", Place.RISING, new Color(170, 210, 40), 0),
        BLEEDING("Bleeding", Place.RISING, new Color(200, 30, 50), 0),
        IRRADIATED("Irradiated", Place.RISING, new Color(225, 240, 60), 0),
        CHILLED("Chilled", Place.HOLD, new Color(140, 170, 255), 0),
        TARRED("Tarred", Place.HOLD, new Color(70, 55, 45), 0),
        ANCHORED("Anchored", Place.HOLD, new Color(150, 150, 170), 0),
        DRAGGED("Dragged", Place.HOLD, new Color(110, 120, 200), 0),
        TOLL("Toll", Place.BELT, new Color(255, 170, 70), 10),
        EXPOSED("Exposed", Place.BELT, new Color(255, 215, 80), 3),
        VULNERABLE("Vulnerable", Place.BELT, new Color(235, 80, 150), 3),
        PRIORITY("Priority", Place.BELT, new Color(230, 62, 52), 0),
        SUNDERED("Sundered", Place.BELT, new Color(190, 190, 200), 20),
        CRACKED("Cracked", Place.BELT, new Color(210, 170, 120), 10),
        UNRAVELED("Unraveled", Place.BELT, new Color(220, 120, 255), 20),
        SINGED("Singed", Place.BELT, new Color(235, 120, 60), 10),
        SCORCHED("Scorched", Place.BELT, new Color(62, 46, 42), 200),
        SICKENED("Sickened", Place.BELT, new Color(110, 140, 70), 200),
        WITHERED("Withered", Place.BELT, new Color(150, 120, 80), 0),
        DEAD_ZONE("Dead Zone", Place.BELT, new Color(172, 172, 178), 0),
        SILENCED("Silenced", Place.OVER, new Color(170, 120, 255), 0),
        REVEALED("Revealed", Place.BELT, new Color(235, 240, 255), 0),
        SPRINTING("Sprinting", Place.BOON, new Color(130, 240, 180), 0),
        HASTENED("Hastened", Place.BOON, new Color(120, 230, 230), 0),
        SPELLPROOF("Spellproof", Place.BOON, new Color(196, 158, 255), 0),
        UNYIELDING("Unyielding", Place.BOON, new Color(245, 160, 40), 0),
        RESOLVE("Resolve", Place.BOON, new Color(228, 228, 228), 10),
        HEALING("Healing", Place.RISING, new Color(150, 222, 96), 0),
        DOOM("Doom", Place.KEPT, new Color(190, 90, 255), 0),
        BLIGHT("Blight", Place.KEPT, new Color(70, 214, 168), 0),
        BACKLASH("Backlash", Place.KEPT, new Color(255, 70, 120), 0);

        final String title;
        final Place place;
        final Color color;
        final int cap;

        Status(String title, Place place, Color color, int cap) {
            this.title = title;
            this.place = place;
            this.color = color;
            this.cap = cap;
        }
    }

    /** A status on an enemy: its stacks (where it counts them), and how far through its landing pop it is (0 settled). */
    record Sign(Status status, int stacks, double pop, double left) {

        static Sign of(Status status) {
            return new Sign(status, status.cap > 0 ? Math.max(1, status.cap / 2) : 0, 0, 1);
        }

        static Sign of(Status status, int stacks) {
            return new Sign(status, stacks, 0, 1);
        }

        Sign popping(double share) {
            return new Sign(this.status, this.stacks, share, this.left);
        }

        Sign ending(double share) {
            return new Sign(this.status, this.stacks, this.pop, share);
        }

        /** How strong its one sign is drawn: 1 light, 2 some, 3 heavy, 4 at the rule's cap. */
        int level() {
            if (this.status.cap <= 0) {
                return 1;
            }
            if (this.stacks >= this.status.cap) {
                return 4;
            }
            return Math.min(3, 1 + 3 * Math.max(0, this.stacks - 1) / Math.max(1, this.status.cap - 1));
        }

        /** How strong a status without stacks is (how hard the slow, how much fuel, how fast the heal): 0 to 1. */
        double strength() {
            if (this.status.cap > 0) {
                return this.level() / 4.0;
            }
            return this.stacks <= 0 ? 0.6 : Math.min(1, this.stacks / 3.0);
        }

        boolean full() {
            return this.status.cap > 0 && this.stacks >= this.status.cap;
        }
    }

    /** How the signs are shown: every one full, capped to the places' room, or capped and the belt as beads. */
    enum Detail {
        ALL, CAPPED, BEADS
    }

    /** Where the body is, in cells round its ground point: its middle beside it, half its width and height, top, middle. */
    record Fit(double beside, double wide, double high, double top, double mid) {

        /** The bigger of its half width and half height: a ball round it. */
        double round() {
            return Math.max(this.wide, this.high);
        }
    }

    private static final int BELT_ROOM = 3;

    private SignConcepts() {
    }

    /**
     * Paints an enemy of {@code look} standing at ({@code cx}, {@code cy}) with {@code signs}: the ground's marks, the boon
     * rim, the body, then what stands on and round it. {@code dim} dims every sign not in {@code focus} (none: no focus).
     */
    static void enemy(Graphics2D g, EnemyLook look, RankLook rank, double bodyRadius, double cx, double cy, double cell,
            SceneLight light, double facing, double t, List<Sign> signs, Detail detail, List<Status> focus) {
        List<Sign> shown = shown(signs, detail, focus);
        boolean dazed = has(shown, Status.DAZED);
        double tilt = dazed ? 0.35 * Math.sin(t * 3) : 0;
        double gait = has(shown, Status.FROZEN) || dazed ? 0 : (t * 1.3) % 1;
        Being body = EnemyBeings.of(look).drawn(BeingPose.standing(rank).withGait(gait));
        double radius = bodyRadius * cell;
        long seed = 77;
        Shape outline = BeingPainter.contour(body, facing + tilt, radius, seed);
        Rectangle2D bounds = outline.getBounds2D();
        double lift = BeingPainter.LIFT * cell;
        Fit fit = new Fit(bounds.getCenterX() / cell, bounds.getWidth() / 2 / cell, bounds.getHeight() / 2 / cell,
                -bounds.getMinY() / lift, -bounds.getCenterY() / lift);
        double top = fit.top();
        double wide = fit.wide();
        // the ground: what lies under it
        for (Sign sign : shown) {
            ground(g, sign, cx, cy, cell, wide, t, dimmed(sign, focus));
        }
        // a hastened enemy's after-image
        if (has(shown, Status.HASTENED)) {
            AffineTransform before = g.getTransform();
            Composite was = g.getComposite();
            g.setComposite(AlphaComposite.getInstance(AlphaComposite.SRC_OVER, 0.28f));
            g.translate(cx - Math.cos(facing) * 0.22 * cell, cy - Math.sin(facing) * 0.22 * cell);
            BeingPainter.paint(g, EnemyBeings.of(look).drawn(BeingPose.standing(rank).withGait((gait + 0.5) % 1)), facing,
                    radius, light, seed);
            g.setComposite(was);
            g.setTransform(before);
        }
        // what holds it, behind and at its feet
        for (Sign sign : shown) {
            if (sign.status().place == Place.HOLD) {
                hold(g, sign, cx, cy, cell, light, facing, wide, top, t, dimmed(sign, focus));
            }
        }
        // the body: solid, its ghost as it hides (today's: a pale silhouette, no light or shadow, its whole edge drawn),
        // the two crossfading while the cloak comes on or goes
        double cloak = cloak(shown);
        AffineTransform before = g.getTransform();
        Composite was = g.getComposite();
        g.translate(cx, cy);
        if (cloak < 1) {
            if (cloak > 0) {
                g.setComposite(AlphaComposite.getInstance(AlphaComposite.SRC_OVER, (float) (1 - cloak)));
            }
            BeingPainter.paint(g, body, facing + tilt, radius, light, seed);
            tint(g, outline, shown);
            g.setComposite(was);
        }
        if (cloak > 0) {
            ghost(g, outline, radius, cloak);
        }
        g.setTransform(before);
        g.setComposite(was);
        // the boon rim, on the outline: over the body's edge, under what rises off it
        double unveiled = 1 - 0.6 * cloak;
        shown.stream().filter(s -> s.status().place == Place.BOON).findFirst()
                .ifPresent(boon -> rim(g, outline, cx, cy, boon, t, cell, dimmed(boon, focus) * unveiled));
        // what stands on it and rises off it; on a hidden enemy every sign goes faint but a fire, which reveals it
        for (Sign sign : shown) {
            double dim = dimmed(sign, focus) * veil(sign, cloak);
            switch (sign.status().place) {
                case BODY -> bodySign(g, sign, cx, cy, cell, light, fit, t, dim, hexes(shown).isEmpty());
                case RISING -> rising(g, sign, cx, cy, cell, light, fit.beside(), wide, top, t, dim);
                case BOON -> boonSign(g, sign, cx, cy, cell, light, facing, wide, top, t, dim);
                case OVER -> SymbolConcepts.silenced(g, cx + (fit.beside() + fit.wide() + 0.08) * cell,
                        cy + EffectConcepts.up(fit.top() + 0.1, cell), Math.max(9, 0.11 * cell), sign.status().color, dim);
                case BELT, HOLD, KEPT -> {
                }
            }
        }
        // the hexes' aura, outside everything, over the fire's flames too
        List<Sign> hexes = hexes(shown);
        if (!hexes.isEmpty()) {
            auras(g, outline, cx, cy, radius, hexes, (1 - cloak) * dimmed(hexes.get(0), focus));
            // a block of ice encloses the aura as it encloses the body: drawn over it, so its facets stay crisp
            for (Sign sign : shown) {
                if (isIce(sign)) {
                    bodySign(g, sign, cx, cy, cell, light, fit, t, dimmed(sign, focus) * veil(sign, cloak), true);
                }
            }
        }
        Composite beforeBelt = g.getComposite();
        if (cloak > 0) {
            g.setComposite(AlphaComposite.getInstance(AlphaComposite.SRC_OVER, (float) (1 - 0.6 * cloak)));
        }
        belt(g, shown.stream().filter(s -> s.status().place == Place.BELT).toList(), cx, cy, cell, light, wide, t, detail,
                focus);
        g.setComposite(beforeBelt);
    }

    /** The outline {@link #enemy} draws for a walking enemy of {@code look} at {@code t}, round its ground point. */
    static Shape contour(EnemyLook look, RankLook rank, double radius, double facing, double t) {
        return BeingPainter.contour(EnemyBeings.of(look).drawn(BeingPose.standing(rank).withGait((t * 1.3) % 1)), facing, radius,
                77);
    }

    /** The hidden tone, as today's. */
    static final Color HIDDEN = new Color(0xC4, 0xCC, 0xE0);

    /** How far an enemy is hidden: 0 solid, 1 its ghost; an Invisible sign's pop is how far the cloak still has to come. */
    static double cloak(List<Sign> shown) {
        // hidden is whether towers can see it: a fire or a reveal shows it, so it is solid while it burns or is revealed
        if (has(shown, Status.BURN) || has(shown, Status.SOULFIRE) || has(shown, Status.REVEALED)) {
            return 0;
        }
        return shown.stream().filter(s -> s.status() == Status.INVISIBLE).mapToDouble(s -> 1 - s.pop()).findFirst().orElse(0);
    }

    /** Today's ghost: the outline filled in one pale tone, mostly see-through, its whole edge drawn round it. */
    static void ghost(Graphics2D g, Shape outline, double radius, double cloak) {
        g.setColor(alpha(HIDDEN, 90 / 255.0 * cloak));
        g.fill(outline);
        g.setStroke(new java.awt.BasicStroke((float) Math.max(1, 0.1 * radius), java.awt.BasicStroke.CAP_ROUND,
                java.awt.BasicStroke.JOIN_ROUND));
        g.setColor(alpha(HIDDEN, cloak));
        g.draw(outline);
    }

    /** How much of a sign shows on a hidden enemy: a fire in full, which reveals it; any other faint, as today's badges. */
    private static double veil(Sign sign, double cloak) {
        boolean fire = sign.status() == Status.BURN || sign.status() == Status.SOULFIRE;
        return fire ? 1 : 1 - 0.6 * cloak;
    }

    /** What shows of {@code signs}: everything, or each place's room filled by the fixed order, focus first. */
    static List<Sign> shown(List<Sign> signs, Detail detail, List<Status> focus) {
        if (detail == Detail.ALL) {
            return signs;
        }
        List<Sign> kept = new ArrayList<>();
        // the body's states (ice, shield, daze, the ghost) and what rises off it all show: each tells something else
        for (Sign sign : signs) {
            Place place = sign.status().place;
            if (place == Place.BOON && kept.stream().anyMatch(s -> s.status().place == Place.BOON)) {
                continue;
            }
            kept.add(sign);
        }
        // the belt: focus first, then the fixed order
        List<Sign> belt = new ArrayList<>(kept.stream().filter(s -> s.status().place == Place.BELT).toList());
        belt.sort(Comparator.comparingInt((Sign s) -> focus.contains(s.status()) ? 0 : 1)
                .thenComparingInt(s -> s.status().ordinal()));
        kept.removeIf(s -> s.status().place == Place.BELT);
        kept.addAll(belt);
        return kept;
    }

    private static boolean has(List<Sign> signs, Status status) {
        return signs.stream().anyMatch(s -> s.status() == status);
    }

    private static double dimmed(Sign sign, List<Status> focus) {
        double fade = sign.left() < 0.25 ? sign.left() / 0.25 : 1;
        // focus dims only the belt's signs: what the enemy is (ice, shield, fire, the ghost) never dims
        boolean belt = sign.status().place == Place.BELT;
        return (!belt || focus.isEmpty() || focus.contains(sign.status()) ? 1 : 0.3) * fade;
    }

    // ------------------------------------------------------------------ places

    private static void ground(Graphics2D g, Sign sign, double cx, double cy, double cell, double wide, double t, double a) {
        double gy = cy + 0.06 * cell;
        switch (sign.status()) {
            case BLEEDING -> {
                for (int i = 0; i < 2; i++) {
                    double x = cx - (0.18 + 0.24 * i) * cell;
                    EffectConcepts.scorch(g, x, gy + (i == 0 ? 0.04 : -0.02) * cell, (0.085 - 0.02 * i) * cell,
                            EffectConcepts.BLOOD, 0.95 * a);
                }
            }
            case TARRED -> {
                // one dark glossy pool at its feet, a light caught on it: dark on a dark floor, the light is what finds it
                double rx = (wide + 0.16) * cell;
                double ry = rx * 0.48;
                EffectConcepts.flat(g, new java.awt.geom.Ellipse2D.Double(cx - rx, gy - ry, rx * 2, ry * 2),
                        new Color(0x4a3a5c), 0.8 * a);
                EffectConcepts.flat(g, new java.awt.geom.Ellipse2D.Double(cx - rx * 0.93, gy - ry * 0.88, rx * 1.86, ry * 1.8),
                        new Color(0x1a1420), 0.95 * a);
                EffectConcepts.flat(g, new java.awt.geom.Ellipse2D.Double(cx + rx * 0.12, gy + ry * 0.3, rx * 0.56,
                        Math.max(1.4, ry * 0.32)), new Color(0xc8b8e0), 0.75 * a);
            }
            case DRAGGED -> {
                // scuffs where its feet drag
                for (int i = 0; i < 3; i++) {
                    EffectConcepts.scorch(g, cx - (0.12 + 0.13 * i) * cell, gy + (i % 2 == 0 ? 0.03 : -0.02) * cell,
                            (0.05 - 0.01 * i) * cell, new Color(0x16181c), 0.5 * a);
                }
            }
            default -> {
            }
        }
    }

    /**
     * A thin crisp rim of the boon's colour on the body's edge, only along its lit top: an open crest. Never a soft glow
     * outside the outline, which is a hex's aura alone.
     */
    private static final double SPELLPROOF_LIFT = 0.35;

    private static void rim(Graphics2D g, Shape outline, double cx, double cy, Sign boon, double t, double cell, double a) {
        AffineTransform before = g.getTransform();
        g.translate(cx, cy);
        // Spellproof's lilac sits inside a Doom's violet aura: lifted toward white, it stays the palest stroke there,
        // its hue still apart from Resolve's steel-white
        Color c = boon.status() == Status.SPELLPROOF ? mix(boon.status().color, Color.WHITE, SPELLPROOF_LIFT)
                : boon.status().color;
        crest(g, outline, c, a * (0.9 + 0.1 * Math.sin(t * 2.2)), cell);
        g.setTransform(before);
    }

    /**
     * A crisp line of {@code c} on the lit top of {@code outline}, over its edge: strongest at its top left, gone before
     * its flanks turn down, so it reads as a lit edge and never as a ring; no soft glow outside it.
     */
    static void crest(Graphics2D g, Shape outline, Color c, double a, double cell) {
        Rectangle2D b = outline.getBounds2D();
        // from the lit top over the brow, gone well before the flanks turn down: the brightest value on the enemy
        java.awt.geom.Point2D from = new java.awt.geom.Point2D.Double(b.getMinX() + b.getWidth() * 0.4, b.getMinY());
        java.awt.geom.Point2D to = new java.awt.geom.Point2D.Double(b.getMinX() + b.getWidth() * 0.5,
                b.getMinY() + b.getHeight() * 0.62);
        float[] stops = {0f, 0.7f, 1f};
        // the boon's hue at full brightness, then lifted toward white: lighter and more saturated than anything on the body
        double up = 255.0 / Math.max(1, Math.max(c.getRed(), Math.max(c.getGreen(), c.getBlue())));
        Color lit = mix(new Color((int) Math.min(255, c.getRed() * up), (int) Math.min(255, c.getGreen() * up),
                (int) Math.min(255, c.getBlue() * up)), Color.WHITE, 0.35);
        // on the outline's inner edge: the hex aura's glow lies just outside it, so the two never overlap
        Shape clip = g.getClip();
        g.clip(outline);
        g.setStroke(new BasicStroke((float) Math.max(4, 0.11 * cell), BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
        g.setPaint(new java.awt.LinearGradientPaint(from, to, stops, new Color[] {alpha(lit, a), alpha(lit, a),
                alpha(lit, 0)}));
        g.draw(outline);
        g.setClip(clip);
    }

    /** A cold or sick wash over the body. */
    private static void tint(Graphics2D g, Shape outline, List<Sign> shown) {
        for (Sign sign : shown) {
            Color wash = switch (sign.status()) {
                case CHILLED -> new Color(140, 190, 255);
                case POISON -> new Color(150, 200, 40);
                case FROZEN_RUBY -> new Color(0xD0, 0x40, 0x5A);
                case FROZEN_SHADE -> new Color(0x3C, 0x40, 0x50);
                default -> null;
            };
            if (wash != null) {
                double k = sign.status() == Status.CHILLED ? sign.strength() : 0.6;
                g.setColor(alpha(wash, 0.08 + 0.3 * k));
                g.fill(outline);
            }
            if (sign.status() == Status.CHILLED) {
                // a pale rim as strong as the slow, as today's
                g.setStroke(new BasicStroke((float) Math.max(1, 1.6 * sign.strength()), BasicStroke.CAP_ROUND,
                        BasicStroke.JOIN_ROUND));
                g.setColor(alpha(new Color(0xd8ecff), 0.25 + 0.6 * sign.strength()));
                g.draw(outline);
            }
        }
    }

    private static boolean isIce(Sign sign) {
        return sign.status() == Status.FROZEN || sign.status() == Status.FROZEN_RUBY || sign.status() == Status.FROZEN_SHADE;
    }

    private static List<Sign> hexes(List<Sign> shown) {
        return shown.stream().filter(s -> s.status().place == Place.KEPT).toList();
    }

    /** A sign on the body; {@code withIce} false leaves the ice to be drawn over a hex's aura. */
    private static void bodySign(Graphics2D g, Sign sign, double cx, double cy, double cell, SceneLight light, Fit fit, double t,
            double a, boolean withIce) {
        Color c = sign.status().color;
        if (isIce(sign) && !withIce) {
            return;
        }
        switch (sign.status()) {
            case FROZEN, FROZEN_RUBY, FROZEN_SHADE -> ice(g, cx + fit.beside() * cell, cy + EffectConcepts.up(fit.mid(), cell),
                    fit.round() * 1.22 * cell, c, a);
            case SHIELDED -> shield(g, cx + fit.beside() * cell, cy + EffectConcepts.up(fit.mid(), cell),
                    fit.wide() * 1.3 * cell, fit.high() * 1.22 * cell, c, t, a);
            case DAZED -> EffectConcepts.paint(g, cx, cy, cell, light, 7, a, w -> {
                for (int i = 0; i < 3; i++) {
                    double ang = t * 2.4 + i * Math.PI * 2 / 3;
                    EffectConcepts.bead(w, fit.beside() + Math.cos(ang) * fit.wide() * 0.8, Math.sin(ang) * 0.1,
                            fit.top() + 0.04, 0.042, c);
                }
            });
            default -> {
            }
        }
    }

    /** The six corners of the ice seen from above, a little uneven so it reads as ice, not a cut gem. */
    private static final double[] ICE_CORNERS = {1.0, 0.93, 1.05, 0.96, 1.02, 0.91};

    /** Where the fixed light falls from on the ice: the top left, in screen space. */
    private static final double LIGHT_X = -0.6;
    private static final double LIGHT_Y = -0.8;

    /** A block of ice round the body, whole. */
    static void ice(Graphics2D g, double x, double y, double r, Color c, double a) {
        ice(g, x, y, r, c, Color.WHITE, a, 0, y);
    }

    /**
     * A block of ice round the body, seen from above and drawn flat, never through the board's angle: a hexagon of six
     * facets round a flat top, each facet lit by how it faces a fixed light, so it reads the same on every level.
     * {@code apart} (0 whole, 1 gone) breaks it: the top melts first, the facets spring off, fall to the ground at
     * {@code ground} and melt there; {@code glint} lights the facets as they go.
     */
    static void ice(Graphics2D g, double x, double y, double r, Color c, Color glint, double a, double apart, double ground) {
        if (a <= 0.01) {
            return;
        }
        double[][] outer = new double[6][];
        double[][] inner = new double[6][];
        for (int i = 0; i < 6; i++) {
            double ang = i * Math.PI / 3;
            double k = ICE_CORNERS[i];
            outer[i] = new double[] {Math.cos(ang) * r * k, Math.sin(ang) * r * k};
            inner[i] = new double[] {Math.cos(ang + 0.12) * r * 0.48 * k - 0.05 * r, Math.sin(ang + 0.12) * r * 0.48 * k
                    - 0.06 * r};
        }
        Color deep = mix(c, new Color(0x16243a), 0.4);
        Color pale = mix(c, Color.WHITE, 0.62);
        // the flat top: lit, the body seen through it; it melts first
        double top = a * Math.max(0, 1 - apart * 2.5);
        java.awt.geom.Path2D.Double face = new java.awt.geom.Path2D.Double();
        for (int i = 0; i < 6; i++) {
            if (i == 0) {
                face.moveTo(x + inner[i][0], y + inner[i][1]);
            } else {
                face.lineTo(x + inner[i][0], y + inner[i][1]);
            }
        }
        face.closePath();
        EffectConcepts.flat(g, face, mix(c, Color.WHITE, 0.3), 0.42 * top);
        // the six facets, each toned by how it faces the light
        for (int i = 0; i < 6; i++) {
            int j = (i + 1) % 6;
            double mid = (i + 0.5) * Math.PI / 3;
            double nx = Math.cos(mid);
            double ny = Math.sin(mid);
            double lit = 0.5 + 0.5 * (nx * LIGHT_X + ny * LIGHT_Y);
            java.awt.geom.Path2D.Double facet = new java.awt.geom.Path2D.Double();
            facet.moveTo(outer[i][0], outer[i][1]);
            facet.lineTo(outer[j][0], outer[j][1]);
            facet.lineTo(inner[j][0], inner[j][1]);
            facet.lineTo(inner[i][0], inner[i][1]);
            facet.closePath();
            double cx = (outer[i][0] + outer[j][0] + inner[i][0] + inner[j][0]) / 4;
            double cy = (outer[i][1] + outer[j][1] + inner[i][1] + inner[j][1]) / 4;
            AffineTransform at = new AffineTransform();
            double shown = a;
            if (apart > 0) {
                // it springs off along its facing, falls to the ground and melts there
                double out = r * (0.4 + 0.45 * (i % 2)) * Math.min(1, apart * 2);
                double fall = Math.min(r * 3.2 * apart * apart, ground - (y + cy) - r * 0.05 * (i % 3));
                at.translate(x + cx + nx * out, y + cy + ny * out * 0.5 + Math.max(0, fall));
                at.rotate((i % 2 == 0 ? 1 : -1) * 0.9 * apart);
                double size = 1 - 0.6 * apart;
                at.scale(size, size);
                shown = a * Math.min(1, (1 - apart) * 1.6);
            } else {
                at.translate(x + cx, y + cy);
            }
            at.translate(-cx, -cy);
            Shape piece = at.createTransformedShape(facet);
            EffectConcepts.flat(g, piece, mix(deep, pale, lit), (0.42 + 0.3 * lit) * shown);
            if (apart > 0 && i % 2 == 0) {
                java.awt.geom.Point2D spark = at.transform(new java.awt.geom.Point2D.Double(
                        outer[i][0] * 0.7 + outer[j][0] * 0.3, outer[i][1] * 0.7 + outer[j][1] * 0.3), null);
                EffectConcepts.glow(g, spark.getX(), spark.getY(), Math.max(2, 0.3 * r), glint, 0.7 * shown);
            }
        }
        // a glint on the lit side, gone as it breaks
        double gx = x - 0.5 * r;
        double gy = y - 0.42 * r;
        double gr = Math.max(1.2, 0.09 * r);
        java.awt.geom.Path2D.Double star = new java.awt.geom.Path2D.Double();
        star.moveTo(gx, gy - gr * 2.2);
        star.lineTo(gx + gr * 0.4, gy - gr * 0.4);
        star.lineTo(gx + gr * 2.2, gy);
        star.lineTo(gx + gr * 0.4, gy + gr * 0.4);
        star.lineTo(gx, gy + gr * 2.2);
        star.lineTo(gx - gr * 0.4, gy + gr * 0.4);
        star.lineTo(gx - gr * 2.2, gy);
        star.lineTo(gx - gr * 0.4, gy - gr * 0.4);
        star.closePath();
        EffectConcepts.flat(g, star, glint, 0.9 * top);
    }

    /**
     * A shield's egg round the body, drawn in screen space as a bubble looks from every side: a clear middle that
     * thickens to its edge, a crisp bright rim that reads at 1x, a highlight on the lit side and a glint that runs
     * slowly round the rim.
     */
    static void shield(Graphics2D g, double x, double y, double rx, double ry, Color c, double t, double a) {
        if (a <= 0.01) {
            return;
        }
        double breathe = 1 + 0.02 * Math.sin(t * 2);
        float w = (float) (rx * breathe);
        float h = (float) (ry * breathe);
        java.awt.geom.Path2D.Float egg = new java.awt.geom.Path2D.Float();
        egg.moveTo(0, -h);
        egg.curveTo(w * 0.72f, -h, w, -h * 0.18f, w, h * 0.2f);
        egg.curveTo(w, h * 0.72f, w * 0.58f, h * 0.96f, 0, h * 0.96f);
        egg.curveTo(-w * 0.58f, h * 0.96f, -w, h * 0.72f, -w, h * 0.2f);
        egg.curveTo(-w, -h * 0.18f, -w * 0.72f, -h, 0, -h);
        egg.closePath();
        Shape shell = AffineTransform.getTranslateInstance(x, y).createTransformedShape(egg);
        Composite was = g.getComposite();
        g.setComposite(AlphaComposite.getInstance(AlphaComposite.SRC_OVER, (float) Math.min(1, a)));
        // clear in the middle, denser toward the edge
        g.setPaint(new java.awt.RadialGradientPaint(new java.awt.geom.Point2D.Double(x, y), (float) Math.max(w, h),
                new float[] {0f, 0.6f, 1f}, new Color[] {alpha(c, 0.04), alpha(c, 0.12), alpha(c, 0.38)}));
        g.fill(shell);
        // the rim: crisp and bright, never thinner than a pixel and a half
        double rim = Math.max(1.5, 0.08 * Math.min(w, h));
        g.setStroke(new BasicStroke((float) rim, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
        g.setColor(alpha(mix(c, Color.WHITE, 0.35), 0.9));
        g.draw(shell);
        // the lit side: a broad crescent toward the top left
        g.setStroke(new BasicStroke((float) (rim * 1.6), BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
        g.setColor(alpha(mix(c, Color.WHITE, 0.8), 0.85));
        g.draw(new java.awt.geom.Arc2D.Double(x - w * 0.74, y - h * 0.8, w * 1.48, h * 1.5, 105, 60, java.awt.geom.Arc2D.OPEN));
        g.setColor(alpha(Color.WHITE, 0.95));
        double sr = Math.max(1.2, rim * 0.9);
        g.fill(new java.awt.geom.Ellipse2D.Double(x - w * 0.5 - sr, y - h * 0.5 - sr, sr * 2, sr * 2));
        // a glint running slowly round the rim
        double run = (t * 0.35) % 1 * Math.PI * 2;
        EffectConcepts.glow(g, x + Math.cos(run) * w * 0.98, y + Math.sin(run) * h * (Math.sin(run) > 0 ? 0.93 : 0.98),
                rim * 3, mix(c, Color.WHITE, 0.7), 0.9);
        g.setComposite(was);
    }

    private static void rising(Graphics2D g, Sign sign, double cx, double cy, double cell, SceneLight light, double beside,
            double wide, double top, double t, double a) {
        Color c = sign.status().color;
        double pop = 1 + 0.5 * sign.pop();
        switch (sign.status()) {
            case BURN, SOULFIRE -> EffectConcepts.paint(g, cx, cy, cell, light, 9, a, w -> {
                boolean soul = sign.status() == Status.SOULFIRE;
                Color outer = soul ? EffectConcepts.SOUL : EffectConcepts.FIRE;
                Color mid = soul ? EffectConcepts.SOUL_HOT : EffectConcepts.FIRE_HOT;
                Color core = soul ? new Color(0xeef4ff) : EffectConcepts.FIRE_CORE;
                // as many flames as the fuel left in the pool, as today's
                int flames = 1 + (int) Math.round(sign.strength() * 2);
                EffectConcepts.fire(w, beside - wide * 0.2, 0.06, top * 0.8, 0.26 * pop, -0.15, t, outer, mid, core);
                if (flames >= 2) {
                    EffectConcepts.fire(w, beside + wide * 0.5, 0.08, top * 0.45, 0.17 * pop, -0.15, t + 1.3, outer, mid, core);
                }
                if (flames >= 3) {
                    EffectConcepts.fire(w, beside - wide * 0.7, -0.04, top * 0.5, 0.15 * pop, -0.15, t + 2.1, outer, mid, core);
                }
                double rise = (t * 0.7) % 1;
                EffectConcepts.bead(w, beside + 0.05, 0.04, top + 0.15 + rise * 0.5, 0.014, mid);
            });
            case POISON -> EffectConcepts.paint(g, cx, cy, cell, light, 10, a, w -> {
                int bubbles = 1 + (int) Math.round(sign.strength() * 3);
                for (int i = 0; i < bubbles; i++) {
                    double rise = (t * 0.45 + i / 3.0) % 1;
                    double r = (0.03 + 0.012 * i) * pop * (1 - 0.4 * rise);
                    w.sheer(beside + (i - 1) * wide * 0.5, 0.06, top * 0.6 + rise * 0.55, r, c, 0.75 * (1 - rise * 0.6));
                }
            });
            case BLEEDING -> EffectConcepts.paint(g, cx, cy, cell, light, 11, a, w -> {
                double fall = (t * 1.1) % 1;
                double z = top * 0.5 * (1 - fall);
                w.ball(beside - wide * 0.6, 0.1, z, 0.04 * pop, EffectConcepts.BLOOD);
                w.limb(beside - wide * 0.6, 0.1, z + 0.01, 0.036 * pop, beside - wide * 0.6, 0.1, z + 0.1, 0.006,
                        EffectConcepts.BLOOD);
            });
            case HEALING -> {
                // plus signs rising, more as the heal is faster: a symbol, flat and in the fixed light
                int pluses = 1 + (int) Math.round(sign.strength() * 2);
                double h = Math.max(6, 0.11 * cell);
                for (int i = 0; i < pluses; i++) {
                    double rise = (t * 0.4 + i / (double) pluses) % 1;
                    SymbolConcepts.plus(g, cx + (beside + (i - (pluses - 1) / 2.0) * wide * 0.7) * cell,
                            cy + EffectConcepts.up(top * 0.5 + rise * top * 0.9, cell), h, c, a * (1 - rise * rise));
                }
            }
            case IRRADIATED -> EffectConcepts.paint(g, cx, cy, cell, light, 12, a, w -> {
                // two motes of the hazard colour, each a lamp in a soft halo, so they are found at 1x
                for (int i = 0; i < 2; i++) {
                    double rise = (t * 0.3 + i / 2.0) % 1;
                    double x = beside + (i == 0 ? -0.6 : 0.55) * wide + 0.03 * Math.sin(t * 2 + i);
                    double z = top * 0.4 + rise * (top * 0.8);
                    w.lamp(x, 0.05, z, 0.032 * pop, mix(c, Color.WHITE, 0.35));
                    w.halo(x, 0.05, z, 0.16 * pop, c, 0.75 * (1 - 0.5 * rise));
                }
            });
            default -> {
            }
        }
    }

    private static void hold(Graphics2D g, Sign sign, double cx, double cy, double cell, SceneLight light, double facing,
            double wide, double top, double t, double a) {
        Color c = sign.status().color;
        double back = -Math.cos(facing);
        switch (sign.status()) {
            case CHILLED -> EffectConcepts.paint(g, cx, cy, cell, light, 13, a, w -> {
                for (int i = 0; i < 3; i++) {
                    double fall = (t * 0.35 + i / 3.0) % 1;
                    EffectConcepts.shard(w, (i - 1) * wide * 1.1, 0.12, top * (1.1 - 0.9 * fall), 0.08, 0.035, 0.5, t + i,
                            mix(c, Color.WHITE, 0.45));
                }
                // rime on its feet; no cold breath round it, since a soft glow round the outline is a hex's alone
                for (int i = 0; i < 3; i++) {
                    double ang = Math.PI * (0.2 + 0.3 * i);
                    w.lamp(Math.cos(ang) * wide * 0.8, Math.sin(ang) * 0.1 + 0.02, 0.03, 0.04, mix(c, Color.WHITE, 0.7));
                }
            });
            case ANCHORED -> EffectConcepts.paint(g, cx, cy, cell, light, 15, a, w -> {
                // a heavy iron ball on a short chain from a shackle at its foot, dragged along the ground
                double bx = back * (wide + 0.2);
                double fx = back * wide * 0.45;
                w.drum(fx, 0.1, 0.01, 0.05, 0.035, 0.035, mix(c, Color.BLACK, 0.2), mix(c, Color.WHITE, 0.3));
                for (int i = 0; i < 3; i++) {
                    double s0 = (i + 0.1) / 3.0;
                    double s1 = (i + 0.9) / 3.0;
                    double sag = 0.025;
                    w.limb(fx + (bx - fx) * s0, 0.1, 0.03 + sag * Math.sin(s0 * Math.PI), 0.022, fx + (bx - fx) * s1, 0.1,
                            0.03 + sag * Math.sin(s1 * Math.PI), 0.022, i % 2 == 0 ? mix(c, Color.WHITE, 0.15)
                                    : mix(c, Color.BLACK, 0.25));
                }
                w.stone(bx, 0.1, 0.1, 0.105, new Color(0x3c404a));
                w.lamp(bx - 0.04, 0.06, 0.17, 0.022, new Color(0xb8bcc8));
            });
            case DRAGGED -> EffectConcepts.paint(g, cx, cy, cell, light, 16, a, w -> {
                // the field holds it back: tendrils of the field's colour rise from the ground behind it, arc over and
                // clutch its legs; no line to the stone, which would read as a shot
                double root = back * (wide + 0.32);
                w.halo(root, 0.06, 0.01, 0.16, c, 0.45);
                for (int k = 0; k < 2; k++) {
                    double rx = root + back * 0.14 * k;
                    double ry = -0.08 + 0.24 * k;
                    double tx = back * wide * (0.55 - 0.75 * k);
                    double tz = top * (0.55 - 0.35 * k) + 0.015 * Math.sin(t * 2 + k);
                    double hz = top * (1.35 - 0.45 * k);
                    int n = 8;
                    for (int i = 0; i < n; i++) {
                        double s0 = i / (double) n;
                        double s1 = (i + 1) / (double) n;
                        w.flow(curve(rx, (rx + tx) / 2, tx, s0), ry, curve(0, hz, tz, s0), 0.042 * (1 - 0.75 * s0),
                                curve(rx, (rx + tx) / 2, tx, s1), ry, curve(0, hz, tz, s1), 0.042 * (1 - 0.75 * s1),
                                mix(mix(c, Color.BLACK, 0.25), mix(c, Color.WHITE, 0.45), s0));
                    }
                }
            });
            default -> {
            }
        }
    }

    /** A point {@code s} of the way along a quadratic curve from {@code a} over {@code b} to {@code c}. */
    private static double curve(double a, double b, double c, double s) {
        return (1 - s) * (1 - s) * a + 2 * (1 - s) * s * b + s * s * c;
    }

    private static void boonSign(Graphics2D g, Sign sign, double cx, double cy, double cell, SceneLight light, double facing,
            double wide, double top, double t, double a) {
        Color c = sign.status().color;
        switch (sign.status()) {
            case SPRINTING -> {
                g.setStroke(new BasicStroke((float) (0.022 * cell), BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
                for (int i = 0; i < 2; i++) {
                    double y = cy + EffectConcepts.up(top * (0.35 + 0.3 * i), cell);
                    double drift = (t * 1.6 + i * 0.5) % 1;
                    double x0 = cx - Math.cos(facing) * (wide + 0.05 + 0.1 * drift) * cell;
                    g.setColor(alpha(c, 0.7 * a * (1 - drift)));
                    g.draw(new java.awt.geom.Line2D.Double(x0, y, x0 - Math.cos(facing) * 0.22 * cell, y));
                }
            }
            default -> {
            }
        }
    }

    /** A hex's aura, as the game paints it: how far it reaches out of the outline, in body radii, weakest to strongest. */
    private static final float AURA_REACH_LEAST = 0.55f;
    private static final float AURA_REACH_MOST = 0.85f;
    private static final int AURA_REACH_STEPS = 2;
    private static final float AURA_ALPHA_LEAST = 0.3f;
    private static final float BACKLASH_STEADY = 0.45f;
    private static final float FLARE_REACH_MORE = 0.8f;
    private static final float FLARE_EDGE_REACH = 0.3f;
    private static final Color FLARE_EDGE = new Color(0xffdce8);
    /** The game's halo: soft strokes of the outline, widest faintest, each its share of the reach and its opacity. */
    private static final float[][] HALO_LAYERS = {{1f, 0.2f}, {0.65f, 0.4f}, {0.38f, 0.82f}};

    /**
     * The hexes as they shipped: a soft glow round the outline in each hex's colour, never over the body, wider and more
     * solid the stronger the hex (a sign's strength), an equal sector each when there are several; a Backlash glows
     * steadily and flares wider with a pale edge as it strikes (its pop). Mirrors the game's hex aura.
     */
    static void auras(Graphics2D g, Shape outline, double cx, double cy, double radius, List<Sign> hexes, double a) {
        if (a <= 0.01) {
            return;
        }
        Shape body = AffineTransform.getTranslateInstance(cx, cy).createTransformedShape(outline);
        Rectangle2D box = body.getBounds2D();
        double reach = Math.max(box.getWidth(), box.getHeight()) * 2;
        Shape clip = g.getClip();
        for (int i = 0; i < hexes.size(); i++) {
            Sign hex = hexes.get(i);
            if (hexes.size() > 1) {
                g.clip(new java.awt.geom.Arc2D.Double(box.getCenterX() - reach, box.getCenterY() - reach, reach * 2, reach * 2,
                        90 + 360.0 * i / hexes.size(), 360.0 / hexes.size(), java.awt.geom.Arc2D.PIE));
            }
            Color c = hex.status().color;
            boolean backlash = hex.status() == Status.BACKLASH;
            float strength = backlash ? BACKLASH_STEADY : (float) hex.strength();
            float widest = AURA_REACH_LEAST + (AURA_REACH_MOST - AURA_REACH_LEAST)
                    * Math.round(strength * AURA_REACH_STEPS) / AURA_REACH_STEPS;
            halo(g, body, radius, c, widest, (AURA_ALPHA_LEAST + (1 - AURA_ALPHA_LEAST) * strength) * a);
            double flare = backlash ? hex.pop() : 0;
            if (flare > 0) {
                halo(g, body, radius, c, AURA_REACH_MOST + FLARE_REACH_MORE * (float) flare, 0.5 * flare * a);
                halo(g, body, radius, FLARE_EDGE, FLARE_EDGE_REACH, flare * a);
            }
            g.setClip(clip);
        }
    }

    /**
     * The game's halo: soft strokes of {@code body}'s edge {@code reach} body radii wide, widest faintest, with the body
     * cut out, laid down as one picture {@code alpha} opaque, so it never covers the body.
     */
    static void halo(Graphics2D g, Shape body, double radius, Color c, double reach, double alpha) {
        halo(g, body, radius, c, reach, alpha, null);
    }

    /** The game's halo, faded out where {@code mask} (a paint in board space, or null) is clear. */
    static void halo(Graphics2D g, Shape body, double radius, Color c, double reach, double alpha, java.awt.Paint mask) {
        AffineTransform board = g.getTransform();
        double width = reach * radius;
        Rectangle2D out = board.createTransformedShape(body).getBounds2D();
        double pad = width * Math.max(Math.abs(board.getScaleX()), Math.abs(board.getScaleY())) + 2;
        int x0 = (int) Math.floor(out.getMinX() - pad);
        int y0 = (int) Math.floor(out.getMinY() - pad);
        int w = (int) Math.ceil(out.getWidth() + 2 * pad);
        int h = (int) Math.ceil(out.getHeight() + 2 * pad);
        if (w <= 0 || h <= 0) {
            return;
        }
        java.awt.image.BufferedImage picture = new java.awt.image.BufferedImage(w, h, java.awt.image.BufferedImage.TYPE_INT_ARGB);
        Graphics2D p = picture.createGraphics();
        p.setRenderingHint(java.awt.RenderingHints.KEY_ANTIALIASING, java.awt.RenderingHints.VALUE_ANTIALIAS_ON);
        p.setRenderingHint(java.awt.RenderingHints.KEY_STROKE_CONTROL, java.awt.RenderingHints.VALUE_STROKE_PURE);
        p.translate(-x0, -y0);
        p.transform(board);
        for (float[] layer : HALO_LAYERS) {
            p.setStroke(new BasicStroke((float) (width * layer[0]), BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
            p.setColor(new Color(c.getRed(), c.getGreen(), c.getBlue(), Math.round(layer[1] * 255)));
            p.draw(body);
        }
        p.setComposite(AlphaComposite.DstOut);
        p.setColor(Color.BLACK);
        p.fill(body);
        if (mask != null) {
            p.setComposite(AlphaComposite.DstIn);
            p.setPaint(mask);
            Rectangle2D bb = body.getBounds2D();
            p.fill(new Rectangle2D.Double(bb.getX() - 2 * width, bb.getY() - 2 * width, bb.getWidth() + 4 * width,
                    bb.getHeight() + 4 * width));
        }
        p.dispose();
        Composite was = g.getComposite();
        g.setComposite(AlphaComposite.getInstance(AlphaComposite.SRC_OVER, (float) Math.clamp(alpha, 0, 1)));
        g.setTransform(new AffineTransform());
        g.drawImage(picture, x0, y0, null);
        g.setTransform(board);
        g.setComposite(was);
    }

    // ------------------------------------------------------------------ the Doom's bite

    /** The Doom's head as it shipped: its dark mass, its eyes, and where in its life the jaws close. */
    static final Color DEMON = new Color(0x2b1842);
    static final Color DEMON_EYE = new Color(0xebc8ff);
    static final double BITE = 0.8;

    /**
     * A Doom's bite as it shipped: a demon's head diving from above, its jaw opening as it comes so that the enemy stands
     * in its mouth, snapping shut over the body as the Doom pays out, flashing, then fading; a quick bite has no dive,
     * only the closed head fading. {@code body} is the enemy's outline in board pixels, {@code radius} its body radius,
     * {@code seen} 1 less its cloak. Mirrors the game's head, which the lab cannot call: drawn after everything round
     * the enemy, as the game draws it. Kept beside the painted proposal ({@link #doomHead}) for the owner to compare.
     */
    static void shippedDoomHead(Graphics2D g, Shape body, double radius, double cx, double strength, double p, boolean quick,
            double seen) {
        double fade = seen * (quick ? 1 - p
                : p > BITE + 0.04 ? Math.max(0, 1 - (p - BITE - 0.04) / (1 - BITE - 0.04)) : Math.min(1, p / 0.25));
        if (fade <= 0) {
            return;
        }
        Rectangle2D box = body.getBounds2D();
        double r = radius;
        double level = strength;
        double dive = quick ? 1 : Math.min(1, p / (BITE - 0.1));
        double ease = 1 - Math.pow(1 - dive, 3);
        double size = Math.max(box.getWidth(), r * 1.7) * (0.95 + 0.35 * level) * (0.55 + 0.45 * ease);
        double meet = box.getCenterY();
        double cy = meet - (1 - ease) * r * 4.5;
        double gap = (box.getHeight() + r * 0.4) * (quick ? 0 : jawOpen(p));
        double upper = cy - gap / 2;
        java.awt.geom.Area shape = new java.awt.geom.Area(demonHead(cx, upper, size));
        shape.add(new java.awt.geom.Area(demonJaw(cx, cy + gap / 2, size)));
        Color doom = Status.DOOM.color;
        java.awt.Stroke stroke = g.getStroke();
        g.setStroke(new BasicStroke((float) (r * 0.5), BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
        g.setColor(alpha(doom, 0.16 * fade * (0.5 + 0.5 * level)));
        g.draw(shape);
        g.setStroke(new BasicStroke((float) (r * 0.26), BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
        g.setColor(alpha(doom, 0.35 * fade * (0.5 + 0.5 * level)));
        g.draw(shape);
        g.setStroke(stroke);
        g.setColor(alpha(DEMON, 0.94 * fade));
        g.fill(shape);
        double hw = size * 0.5;
        for (int side = -1; side <= 1; side += 2) {
            td.ui.paint.Glows.paint(g, cx + side * hw * 0.38, upper - size * 0.27, size * 0.22, doom,
                    (0.5 + 0.5 * level) * fade);
            g.setColor(alpha(DEMON_EYE, fade));
            g.fill(demonEye(cx, upper, size, side));
        }
        boolean flash = quick ? p < 0.35 : p >= BITE - 0.02 && p < BITE + 0.1;
        if (flash) {
            td.ui.paint.Glows.paint(g, cx, meet, r * (0.8 + 0.7 * level), doom, (0.45 + 0.35 * level) * fade);
        }
    }

    /** The painted head's tones: a near-black violet base, darker than any tower's purple; a light plane; a shade. */
    static final Color DEMON_BASE = new Color(0x1a0d29);
    static final Color DEMON_LIT = new Color(0x543380);
    static final Color DEMON_SHADE = new Color(0x0d0616);
    /** The tallest a head is drawn, in the body's heights: strength shows in the eyes and the flash, not in size. */
    private static final double HEAD_TALLEST = 1.6;
    /** How tall a shut head is against its size, horns left out: from its brow to the bottom of its jaw. */
    private static final double HEAD_HEIGHT = 0.92;

    /**
     * A Doom's bite, proposed in the beings' hand: the shipped head's masses, dive and jaw (brow, two swept horns, jaw,
     * two slit eyes), painted as a being is, a dark base with one dusky light plane on the brow and the top-left horn
     * and one deeper shade plane bottom-right on the jaw, uneven fangs, and a soft uneven glow behind it, widest at the
     * jaw and the mouth, none at the horn tips. At the bite the head stays dark: its eyes flare and a short burst of
     * violet behind it fades. A stronger Doom brighter eyes and a bigger flash, its size near the same.
     */
    static void doomHead(Graphics2D g, Shape body, double radius, double cx, double strength, double p, boolean quick,
            double seen) {
        double fade = seen * (quick ? 1 - p
                : p > BITE + 0.04 ? Math.max(0, 1 - (p - BITE - 0.04) / (1 - BITE - 0.04)) : Math.min(1, p / 0.25));
        if (fade <= 0) {
            return;
        }
        Rectangle2D box = body.getBounds2D();
        double r = radius;
        double level = strength;
        double dive = quick ? 1 : Math.min(1, p / (BITE - 0.1));
        double ease = 1 - Math.pow(1 - dive, 3);
        double full = Math.min(Math.max(box.getWidth(), r * 1.7) * (1.0 + 0.12 * level),
                HEAD_TALLEST * box.getHeight() / HEAD_HEIGHT);
        double size = full * (0.55 + 0.45 * ease);
        double meet = box.getCenterY();
        double cy = meet - (1 - ease) * r * 4.5;
        double gap = (box.getHeight() + r * 0.4) * (quick ? 0 : jawOpen(p));
        double upper = cy - gap / 2;
        double lower = cy + gap / 2;
        Color doom = Status.DOOM.color;
        // the steady bloom, a breath from the jaw and the mouth, none round the brow or the horns: nearly the same for
        // every Doom, a lethal one reaching a quarter further at most, since the flash carries the strength
        double glow = 0.55 * fade;
        double reach = 1 + 0.25 * level;
        td.ui.paint.Glows.paint(g, cx, (upper + lower) / 2 + size * 0.1, (size * 0.3 + gap * 0.25) * reach, doom, 0.2 * glow);
        td.ui.paint.Glows.paint(g, cx + size * 0.04, lower + size * 0.18, size * 0.36 * reach, doom, 0.5 * glow);
        // the bite: a short burst behind the head that fades, the head itself staying dark
        double burst = quick ? Math.max(0, 1 - p / 0.3) : p >= BITE - 0.02 && p < BITE + 0.1 ? 1 - (p - BITE + 0.02) / 0.12 : 0;
        if (burst > 0) {
            td.ui.paint.Glows.paint(g, cx, meet, r * (1.1 + 0.9 * level) * (1.25 - 0.25 * burst), doom,
                    (0.4 + 0.45 * level) * burst * fade);
        }
        Shape head = paintedHead(cx, upper, size);
        Shape jaw = paintedJaw(cx, lower, size);
        Rectangle2D bounds = head.getBounds2D().createUnion(jaw.getBounds2D());
        offscreen(g, bounds, fade, p2 -> {
            for (Shape mass : List.of(head, jaw)) {
                p2.setColor(DEMON_BASE);
                p2.fill(mass);
            }
            Shape clip = p2.getClip();
            double hw = size * 0.5;
            // each horn its own mass: a lit plane on its top-left edge (wide on the left horn, which faces the light, a
            // sliver on the right) and a shade plane along its underside
            for (int side = -1; side <= 1; side += 2) {
                Shape horn = paintedHorn(cx, upper, size, side);
                p2.clip(horn);
                p2.setColor(alpha(DEMON_SHADE, 0.85));
                p2.fill(outsideOf(horn, -size * 0.05, -size * 0.07));
                p2.setColor(side < 0 ? DEMON_LIT : alpha(DEMON_LIT, 0.7));
                p2.fill(outsideOf(horn, size * (side < 0 ? 0.07 : 0.035), size * (side < 0 ? 0.06 : 0.03)));
                p2.setClip(clip);
            }
            // one dusky light plane over the brow
            p2.clip(paintedBrow(cx, upper, size));
            p2.setColor(DEMON_LIT);
            p2.fill(lump(cx - hw * 0.55, upper - size * 0.72, size * 0.52, size * 0.3, 3));
            p2.setColor(mix(DEMON_LIT, doom, 0.18));
            p2.fill(lump(cx - hw * 0.62, upper - size * 0.78, size * 0.2, size * 0.1, 5));
            p2.setClip(clip);
            // the jaw's upper edge lit, so the open jaw reads as a solid mass against a dark floor
            p2.clip(jaw);
            p2.setColor(mix(DEMON_LIT, doom, 0.4));
            p2.fill(outsideOf(jaw, size * 0.02, size * 0.06));
            p2.setClip(clip);
            // one deeper shade plane, bottom right, on the jaw and under the brow's right
            p2.clip(jaw);
            p2.setColor(DEMON_SHADE);
            p2.fill(lump(cx + hw * 0.5, lower + size * 0.3, size * 0.48, size * 0.24, 7));
            p2.setClip(clip);
            p2.clip(head);
            p2.setColor(alpha(DEMON_SHADE, 0.7));
            p2.fill(lump(cx + hw * 0.85, upper - size * 0.02, size * 0.3, size * 0.2, 9));
            p2.setClip(clip);
        });
        // the eyes: pale slits in a glow, brighter the stronger; flaring at the bite
        double hw = size * 0.5;
        for (int side = -1; side <= 1; side += 2) {
            double ex = cx + side * hw * 0.38;
            double ey = upper - size * 0.27;
            td.ui.paint.Glows.paint(g, ex, ey, size * (0.08 + 0.04 * level), doom,
                    Math.min(1, (0.4 + 0.6 * level) * (1 + 0.6 * burst)) * fade);
            g.setColor(alpha(mix(DEMON_EYE, Color.WHITE, 0.6 * burst), fade));
            g.fill(demonEye(cx, upper, size, side));
        }
    }

    /**
     * {@code signs} as a Doom's bite at {@code p} leaves them: the shield's egg, larger than the shut head, fades toward
     * it for the bite's few frames, so no lip of it shows under the jaw, and comes back as the head fades.
     */
    static List<Sign> underBite(List<Sign> signs, double p, boolean quick) {
        double covered = quick ? (p < 0.35 ? 1 : Math.max(0, 1 - (p - 0.35) / 0.2))
                : p < BITE - 0.06 ? 0 : p < BITE - 0.02 ? (p - BITE + 0.06) / 0.04
                : p < BITE + 0.06 ? 1 : Math.max(0, 1 - (p - BITE - 0.06) / 0.1);
        if (covered <= 0) {
            return signs;
        }
        // a sign ending fades over the last quarter of what it has left
        return signs.stream().map(s -> s.status() == Status.SHIELDED ? s.ending(0.25 * (1 - covered)) : s).toList();
    }

    /** An uneven lump of paint round ({@code x}, {@code y}). */
    private static Shape lump(double x, double y, double rx, double ry, int k) {
        java.awt.geom.Path2D.Double path = new java.awt.geom.Path2D.Double();
        int n = 24;
        for (int i = 0; i <= n; i++) {
            double a = 2 * Math.PI * i / n;
            double l = 1 + 0.08 * (Math.sin(2 * a + k) + Math.sin(3 * a + 2 * k));
            double px = x + rx * l * Math.cos(a);
            double py = y + ry * l * Math.sin(a);
            if (i == 0) {
                path.moveTo(px, py);
            } else {
                path.lineTo(px, py);
            }
        }
        path.closePath();
        return path;
    }

    /** Paints {@code paint} at full strength in a picture over {@code bounds}, then lays the picture down {@code alpha} opaque. */
    private static void offscreen(Graphics2D g, Rectangle2D bounds, double alpha, java.util.function.Consumer<Graphics2D> paint) {
        AffineTransform board = g.getTransform();
        Rectangle2D out = board.createTransformedShape(bounds).getBounds2D();
        int x0 = (int) Math.floor(out.getMinX()) - 2;
        int y0 = (int) Math.floor(out.getMinY()) - 2;
        int w = (int) Math.ceil(out.getWidth()) + 4;
        int h = (int) Math.ceil(out.getHeight()) + 4;
        if (w <= 0 || h <= 0) {
            return;
        }
        java.awt.image.BufferedImage picture = new java.awt.image.BufferedImage(w, h, java.awt.image.BufferedImage.TYPE_INT_ARGB);
        Graphics2D p = picture.createGraphics();
        p.setRenderingHint(java.awt.RenderingHints.KEY_ANTIALIASING, java.awt.RenderingHints.VALUE_ANTIALIAS_ON);
        p.translate(-x0, -y0);
        p.transform(board);
        paint.accept(p);
        p.dispose();
        Composite was = g.getComposite();
        g.setComposite(AlphaComposite.getInstance(AlphaComposite.SRC_OVER, (float) Math.clamp(alpha, 0, 1)));
        g.setTransform(new AffineTransform());
        g.drawImage(picture, x0, y0, null);
        g.setTransform(board);
        g.setComposite(was);
    }

    /** The painted head's upper part: its brow and its two horns. */
    static Shape paintedHead(double cx, double upper, double size) {
        java.awt.geom.Area all = new java.awt.geom.Area(paintedBrow(cx, upper, size));
        for (int side = -1; side <= 1; side += 2) {
            all.add(new java.awt.geom.Area(paintedHorn(cx, upper, size, side)));
        }
        return all;
    }

    /** The painted head's brow: the shipped dome, its edge set with three uneven fangs hanging down. */
    static Shape paintedBrow(double cx, double upper, double size) {
        double hw = size * 0.5;
        double top = upper - size * 0.62;
        java.awt.geom.Path2D.Double head = new java.awt.geom.Path2D.Double();
        head.moveTo(cx - hw * 0.84, upper);
        head.curveTo(cx - hw * 1.05, upper - size * 0.25, cx - hw * 0.8, top, cx, top);
        head.curveTo(cx + hw * 0.8, top, cx + hw * 1.05, upper - size * 0.25, cx + hw * 0.84, upper);
        head.quadTo(cx, upper - size * 0.05, cx - hw * 0.84, upper);
        head.closePath();
        java.awt.geom.Area all = new java.awt.geom.Area(head);
        // three fangs down: a long one each side, uneven, and a stub between
        all.add(new java.awt.geom.Area(fang(cx - hw * 0.5, upper - size * 0.02, hw * 0.22, size * 0.3, 1)));
        all.add(new java.awt.geom.Area(fang(cx + hw * 0.55, upper - size * 0.02, hw * 0.19, size * 0.23, 1)));
        all.add(new java.awt.geom.Area(fang(cx + hw * 0.08, upper - size * 0.03, hw * 0.11, size * 0.1, 1)));
        return all;
    }

    /**
     * One of the painted head's horns, {@code side} -1 left or 1 right: a mass a third of the brow wide at its root on
     * the brow's top, tapering as it sweeps out and up past the brow, as the shipped horns do.
     */
    static Shape paintedHorn(double cx, double upper, double size, int side) {
        double hw = size * 0.5;
        double top = upper - size * 0.62;
        java.awt.geom.Path2D.Double horn = new java.awt.geom.Path2D.Double();
        horn.moveTo(cx + side * hw * 0.12, top + size * 0.06);
        horn.quadTo(cx + side * hw * 0.85, top - size * 0.05, cx + side * hw * 1.22, top - size * 0.44);
        horn.quadTo(cx + side * hw * 1.3, top - size * 0.05, cx + side * hw * 0.86, top + size * 0.2);
        horn.closePath();
        return horn;
    }

    /** {@code shape} less itself moved by ({@code dx}, {@code dy}): the plane of it on the side opposite the move. */
    private static Shape outsideOf(Shape shape, double dx, double dy) {
        java.awt.geom.Area rest = new java.awt.geom.Area(shape);
        rest.subtract(new java.awt.geom.Area(AffineTransform.getTranslateInstance(dx, dy).createTransformedShape(shape)));
        return rest;
    }

    /** The painted head's jaw hanging from {@code lower}: a deep solid bowl, three uneven fangs up. */
    static Shape paintedJaw(double cx, double lower, double size) {
        double jw = size * 0.5;
        java.awt.geom.Path2D.Double bowl = new java.awt.geom.Path2D.Double();
        bowl.moveTo(cx - jw, lower);
        bowl.quadTo(cx, lower + size * 0.6, cx + jw, lower);
        bowl.quadTo(cx, lower - size * 0.03, cx - jw, lower);
        bowl.closePath();
        java.awt.geom.Area jaw = new java.awt.geom.Area(bowl);
        jaw.add(new java.awt.geom.Area(fang(cx - jw * 0.45, lower + size * 0.02, jw * 0.2, size * 0.21, -1)));
        jaw.add(new java.awt.geom.Area(fang(cx + jw * 0.5, lower + size * 0.02, jw * 0.16, size * 0.16, -1)));
        jaw.add(new java.awt.geom.Area(fang(cx + jw * 0.02, lower + size * 0.01, jw * 0.1, size * 0.07, -1)));
        return jaw;
    }

    /** A fang from a root {@code wide} across at ({@code x}, {@code y}), {@code tall} long, pointing down (1) or up (-1). */
    private static Shape fang(double x, double y, double wide, double tall, int down) {
        java.awt.geom.Path2D.Double f = new java.awt.geom.Path2D.Double();
        f.moveTo(x - wide, y);
        f.quadTo(x - wide * 0.4, y + down * tall * 0.6, x + wide * 0.15, y + down * tall);
        f.quadTo(x + wide * 0.5, y + down * tall * 0.45, x + wide, y);
        f.closePath();
        return f;
    }

    /** How far the head's jaw is open at {@code p}: opening as it dives, wide just before the bite, shut at it. */
    private static double jawOpen(double p) {
        if (p < 0.4) {
            return p / 0.4 * 0.3;
        }
        if (p < BITE - 0.1) {
            return 0.3 + (p - 0.4) / (BITE - 0.5) * 0.7;
        }
        return p < BITE ? (BITE - p) / 0.1 : 0;
    }

    /** One of the head's slit eyes, {@code side} -1 left or 1 right, on a head {@code size} across. */
    static Shape demonEye(double cx, double upper, double size, int side) {
        double hw = size * 0.5;
        double ex = cx + side * hw * 0.38;
        double ey = upper - size * 0.27;
        java.awt.geom.Path2D.Double eye = new java.awt.geom.Path2D.Double();
        eye.moveTo(ex - side * hw * 0.22, ey - size * 0.07);
        eye.lineTo(ex + side * hw * 0.2, ey + size * 0.02);
        eye.lineTo(ex - side * hw * 0.12, ey + size * 0.05);
        eye.closePath();
        return eye;
    }

    /** A demon's head {@code size} across, its upper teeth along {@code upper}: a broad brow and two horns swept up. */
    static Shape demonHead(double cx, double upper, double size) {
        double hw = size * 0.5;
        double top = upper - size * 0.62;
        java.awt.geom.Path2D.Double head = new java.awt.geom.Path2D.Double();
        head.moveTo(cx - hw * 0.84, upper);
        head.curveTo(cx - hw * 1.05, upper - size * 0.25, cx - hw * 0.8, top, cx, top);
        head.curveTo(cx + hw * 0.8, top, cx + hw * 1.05, upper - size * 0.25, cx + hw * 0.84, upper);
        int teeth = 4;
        double half = hw * 0.84 / teeth;
        for (int i = teeth - 1; i >= 0; i--) {
            double x = cx - hw * 0.84 + 2 * half * (i + 0.5);
            head.lineTo(x + half, upper);
            head.lineTo(x, upper + size * (i == 0 || i == teeth - 1 ? 0.2 : 0.12));
            head.lineTo(x - half, upper);
        }
        head.closePath();
        for (int side = -1; side <= 1; side += 2) {
            double bx = cx + side * hw * 0.55;
            double by = top + size * 0.12;
            java.awt.geom.Path2D.Double horn = new java.awt.geom.Path2D.Double();
            horn.moveTo(bx - side * hw * 0.15, by + size * 0.04);
            horn.quadTo(bx + side * hw * 0.55, by - size * 0.05, bx + side * hw * 0.62, by - size * 0.36);
            horn.quadTo(bx + side * hw * 0.35, by - size * 0.12, bx + side * hw * 0.3, by + size * 0.1);
            horn.closePath();
            head.append(horn, false);
        }
        return head;
    }

    /** A demon's lower jaw hanging from {@code lower}: a shallow bowl with three teeth up. */
    static Shape demonJaw(double cx, double lower, double size) {
        double jw = size * 0.42;
        int teeth = 3;
        java.awt.geom.Path2D.Double jaw = new java.awt.geom.Path2D.Double();
        jaw.moveTo(cx - jw, lower);
        jaw.quadTo(cx, lower + size * 0.5, cx + jw, lower);
        for (int i = teeth - 1; i >= 0; i--) {
            double x = cx - jw + 2 * jw * (i + 0.5) / teeth;
            jaw.lineTo(x + jw / (2 * teeth), lower);
            jaw.lineTo(x, lower - size * 0.14);
            jaw.lineTo(x - jw / (2 * teeth), lower);
        }
        jaw.closePath();
        return jaw;
    }

    // ------------------------------------------------------------------ the belt

    /**
     * The belt: up to three signs in a row before its feet, the rest a pile of beads. Symbols for the player: drawn flat in
     * screen space and in the fixed light, never through the board's angle.
     */
    private static void belt(Graphics2D g, List<Sign> belt, double cx, double cy, double cell, SceneLight light, double wide,
            double t, Detail detail, List<Status> focus) {
        if (belt.isEmpty()) {
            return;
        }
        int room = detail == Detail.ALL ? belt.size() : BELT_ROOM;
        double h = Math.max(10, 0.18 * cell);
        double bead = Math.max(2.2, 0.035 * cell);
        int n = Math.min(room, belt.size());
        double step = h * 1.3;
        double row = cy + Math.max(h * 0.8, (wide * 0.6 + 0.05) * cell);
        for (int i = 0; i < n; i++) {
            Sign sign = belt.get(i);
            double x = cx + (i - (n - 1) / 2.0) * step;
            double a = dimmed(sign, focus);
            double size = h * (1 + 0.6 * sign.pop());
            if (detail == Detail.BEADS && !focus.contains(sign.status())) {
                SymbolConcepts.bead(g, x, row, bead, sign.status(), a);
            } else {
                if (sign.pop() > 0) {
                    SymbolConcepts.halo(g, x, row, size * 1.2, sign.status().color, 0.5 * sign.pop());
                }
                SymbolConcepts.sign(g, sign.status(), sign.level(), x, row, size, t, a);
            }
        }
        for (int i = n; i < belt.size(); i++) {
            double ang = (i - n) * 2.1;
            SymbolConcepts.bead(g, cx + ((n - 1) / 2.0) * step + h * 0.9 + Math.cos(ang) * bead * 1.3,
                    row + Math.sin(ang) * bead, bead, belt.get(i).status(), 1);
        }
    }
}
