package td.ui;

import td.board.BoardLight;
import td.ui.render.BlastGroundDraw;
import td.ui.render.BoardDraw;
import td.ui.render.CannonballDraw;
import td.ui.render.CellDraw;
import td.ui.render.CritSparkDraw;
import td.ui.render.EnemyDraw;
import td.ui.render.EnemyLook;
import td.ui.render.EnemyOverlayDraw;
import td.ui.render.MissileDraw;
import td.ui.render.Palette;
import td.ui.render.PathMarkerDraw;
import td.ui.render.ProjectileDraw;
import td.ui.render.RenderFrame;
import td.ui.render.SheetLine;
import td.ui.render.SmokeDraw;
import td.ui.render.TowerEffectDraw;
import td.ui.render.TowerGroundDraw;
import td.ui.render.TowerLook;
import td.ui.render.TowerSpriteDraw;
import td.ui.render.UpgradeArrowDraw;
import td.ui.render.ZoneDetailDraw;
import td.ui.render.ZoneGroundPieceDraw;
import td.ui.render.ZonePatchDraw;
import td.util.ThreadConfined;

import java.awt.AlphaComposite;
import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Composite;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.Shape;
import java.awt.Stroke;
import java.awt.geom.AffineTransform;
import java.awt.geom.Arc2D;
import java.awt.geom.Area;
import java.awt.geom.Ellipse2D;
import java.awt.geom.GeneralPath;
import java.awt.geom.Line2D;
import java.awt.geom.Path2D;
import java.awt.geom.Rectangle2D;
import java.awt.geom.RoundRectangle2D;
import java.awt.image.BufferedImage;
import java.util.Optional;

/**
 * Turns a {@link RenderFrame} into {@code Graphics2D} calls: the only class that does, and the only
 * painter of board content, with colours and shapes keyed off {@link Palette}, {@link EnemyLooks} and {@link TowerLooks}.
 * <p>
 * {@code Panel*} components use AWT for layout and previews but never paint board content;
 * {@link #renderTowerIcon} and the {@code paint*Glyph} methods exist for them, and {@link EnemyPainter} paints
 * their enemies.
 */
@ThreadConfined(value = ThreadConfined.Owner.EVENT_DISPATCH_THREAD)
public final class Java2DFrameRenderer {

    /** An info-panel glyph for a stat nothing on the board marks. */
    private static final Color UNMARKED_GLYPH = Hud.TEXT_PROSE;
    private static final float HOLLOW_GLYPH_STROKE_WIDTH = 1.3f;
    /** A dot is a small mark, not a body. */
    private static final float DOT_GLYPH_SIZE_FRACTION = 0.4f;

    /** How far a tower's icon reaches from its centre, in its own cells. */
    private static final float ICON_REACH_CELLS = 0.40f;

    private static final float PROJECTILE_SIZE = 5f;
    private static final float SHELL_STREAK_ALPHA = 0.5f;
    /** How much of a shell's radius the lit part keeps; the rest is its shaded edge, bottom right. */
    private static final float SHELL_LIT_SHARE = 0.78f;
    private static final float SHELL_GLINT_SHARE = 0.28f;
    /** A shell's shadow on the ground, as wide as this many of the shell's radius and this much as tall. */
    private static final float SHELL_SHADOW_WIDTH = 1.4f;
    private static final float SHELL_SHADOW_FLATTENING = 0.55f;

    private final GroundPainter groundPainter = new GroundPainter();
    private final EnemyPainter enemies = new EnemyPainter(new EnemyMarkPainter());
    private final GroundMarkPainter groundMarks = new GroundMarkPainter();
    private final TowerEffectPainter towerEffects = new TowerEffectPainter(new TowerStrokePainter(),
            new TowerMomentPainter(), new SpellPainter());
    private final TowerGroundPainter towerGround = new TowerGroundPainter();
    private final ZonePainter zones = new ZonePainter(new KeptPatches());
    private SceneLight light = SceneLight.none();
    private BoardLight lightFor = BoardLight.house();

    /** A sideways arrowhead, shared by path markers and rank stripes. */
    static Shape chevronShape(float size) {
        GeneralPath p = new GeneralPath();
        p.moveTo(-size, -size);
        p.lineTo(size, 0);
        p.lineTo(-size, size);
        p.lineTo(-size * 0.4f, 0);
        p.closePath();
        return p;
    }

    /** A skull built from {@link Area} operations: cranium and jaw, minus eyes and nose. */
    static Shape skullShape(float scale) {
        Area skull = new Area(circleShape(scale));
        Shape jaw = new Rectangle2D.Float(-scale * 0.55f, scale * 0.1f, scale * 1.1f, scale * 0.55f);
        skull.add(new Area(jaw));
        float eyeRadius = scale * 0.22f;
        Shape leftEye = new Ellipse2D.Float(-scale * 0.5f, -scale * 0.15f, eyeRadius * 2, eyeRadius * 2);
        Shape rightEye = new Ellipse2D.Float(scale * 0.5f - eyeRadius * 2, -scale * 0.15f, eyeRadius * 2, eyeRadius * 2);
        skull.subtract(new Area(leftEye));
        skull.subtract(new Area(rightEye));
        GeneralPath nose = new GeneralPath();
        nose.moveTo(0, scale * 0.05f);
        nose.lineTo(-scale * 0.12f, scale * 0.32f);
        nose.lineTo(scale * 0.12f, scale * 0.32f);
        nose.closePath();
        skull.subtract(new Area(nose));
        return skull;
    }


    /** A carved rune down a slab's face. */
    static Shape runeShape(float scale) {
        Area rune = new Area(new Rectangle2D.Float(-scale * 0.06f, -scale * 0.6f, scale * 0.12f, scale * 1.3f));
        rune.add(new Area(new Rectangle2D.Float(-scale * 0.28f, -scale * 0.3f, scale * 0.56f, scale * 0.1f)));
        rune.add(new Area(new Rectangle2D.Float(-scale * 0.2f, scale * 0.2f, scale * 0.4f, scale * 0.1f)));
        return rune;
    }

    static Shape circleShape(float scale) {
        return new Ellipse2D.Float(-scale, -scale, scale * 2, scale * 2);
    }

    static Shape triangleShape(float scale, boolean up) {
        int u = up ? 1 : -1;
        double point = (Math.sqrt(3) * scale) / 2;
        GeneralPath p = new GeneralPath();
        p.moveTo(0.0f, -scale * u);
        p.lineTo(-point * u, scale / 2 * u);
        p.lineTo(point * u, scale / 2 * u);
        p.closePath();
        return p;
    }


    /** A rotated square. */
    static Shape diamondShape(float size) {
        GeneralPath p = new GeneralPath();
        p.moveTo(0, -size);
        p.lineTo(size, 0);
        p.lineTo(0, size);
        p.lineTo(-size, 0);
        p.closePath();
        return p;
    }

    /** One angular shard, a part of {@link #crystalShape}. */
    static Shape shardShape(float size, double rotationRadians) {
        GeneralPath p = new GeneralPath();
        p.moveTo(0, -size);
        p.lineTo(size * 0.35f, -size * 0.2f);
        p.lineTo(size * 0.15f, size);
        p.lineTo(-size * 0.15f, size);
        p.lineTo(-size * 0.35f, -size * 0.2f);
        p.closePath();
        return AffineTransform.getRotateInstance(rotationRadians).createTransformedShape(p);
    }

    /** Three overlapping shards, faceted so ice reads unlike any smooth body. */
    static Shape crystalShape(float size) {
        Area crystal = new Area(shardShape(size, 0));
        crystal.add(new Area(shardShape(size * 0.75f, 2.1)));
        crystal.add(new Area(shardShape(size * 0.6f, -2.4)));
        return crystal;
    }

    /** A ring with {@code innerFraction} of {@code size} cut out. */
    static Shape ringShape(float size, float innerFraction) {
        Area ring = new Area(circleShape(size));
        ring.subtract(new Area(circleShape(size * innerFraction)));
        return ring;
    }

    static Shape starShape(int points, float outerRadius, float innerRadius) {
        GeneralPath p = new GeneralPath();
        for (int i = 0; i < points * 2; i++) {
            double angle = Math.PI * i / points - Math.PI / 2;
            float r = (i % 2 == 0) ? outerRadius : innerRadius;
            float x = (float) (Math.cos(angle) * r);
            float y = (float) (Math.sin(angle) * r);
            if (i == 0) {
                p.moveTo(x, y);
            } else {
                p.lineTo(x, y);
            }
        }
        p.closePath();
        return p;
    }

    static Color colorFor(Palette palette) {
        return switch (palette) {
            case TOWER_SNIPER_BODY -> TowerLooks.color(TowerLook.SNIPER);
            case TOWER_SPLASH_BODY -> TowerLooks.color(TowerLook.SPLASH);
            case TOWER_STORMCALLER_BODY -> TowerLooks.color(TowerLook.STORMCALLER);
            case TOWER_HEXER_BODY -> TowerLooks.color(TowerLook.HEXER);
            case TOWER_PULSE_BODY -> TowerLooks.color(TowerLook.PULSE);
            case TOWER_AURA_BODY -> TowerLooks.color(TowerLook.AURA);
            case TOWER_MORTAR_BODY -> TowerLooks.color(TowerLook.MORTAR);
            case TOWER_SEEKER_BODY -> TowerLooks.color(TowerLook.SEEKER);
            case TOWER_CINDER_BODY -> TowerLooks.color(TowerLook.CINDER);
            case TOWER_AURA_REVEAL_RAY -> new Color(255, 250, 225, 200);
            case TOWER_AURA_SPOTLIGHT -> new Color(255, 236, 170, 60);
            case TOWER_AURA_LIT_MARK -> TowerLooks.color(TowerLook.AURA);
            case TOWER_AURA_LIGHT -> new Color(255, 205, 120);
            case TOWER_AURA_LIGHT_HIGH -> new Color(255, 238, 195);
            case TOWER_UPGRADE_TIER_3 -> new Color(127, 212, 255);
            case TOWER_UPGRADE_TIER_0 -> new Color(225, 225, 230);
            case TOWER_UPGRADE_TIER_1 -> new Color(255, 200, 60);
            case TOWER_UPGRADE_TIER_2 -> new Color(200, 100, 255);
            case TOWER_UPGRADE_READY -> new Color(0x6e, 0xe0, 0x8a);
            case TOWER_SNIPER_LASER -> new Color(255, 60, 60);
            case TOWER_SNIPER_SILVER -> new Color(170, 210, 255);
            case TOWER_SNIPER_TRACER -> Color.WHITE;
            case TOWER_SPLASH_FLASH -> ColorAlpha.withAlpha(new Color(255, 245, 210), 170);
            case TOWER_SPLASH_DETONATION -> new Color(255, 200, 90);
            case TOWER_SPLASH_DETONATION_DARK -> new Color(120, 30, 20);
            case TOWER_SPLASH_ARC -> new Color(170, 210, 255);
            case TOWER_SPLASH_STONE -> new Color(236, 214, 168);
            case TOWER_STORMCALLER_FLASH -> ColorAlpha.withAlpha(new Color(210, 230, 255), 170);
            case TOWER_STORMCALLER_DETONATION -> new Color(130, 190, 255);
            case TOWER_STORMCALLER_DETONATION_DARK -> new Color(20, 40, 120);
            case TOWER_HEXER_FLASH -> ColorAlpha.withAlpha(new Color(240, 215, 255), 170);
            case TOWER_HEXER_DETONATION -> new Color(200, 130, 255);
            case TOWER_HEXER_DETONATION_DARK -> new Color(70, 20, 110);
            case TOWER_SPLASH_CAST -> new Color(200, 120, 255);
            case HEX_RUNE -> new Color(225, 170, 255);
            case SHELL_NORMAL -> new Color(123, 132, 150);
            case TERM_HEAVY_SHELL -> new Color(242, 210, 138);
            case ZONE_BURNING -> new Color(239, 132, 73);
            case ZONE_TAR -> new Color(98, 82, 116);
            case ZONE_FROST -> new Color(170, 225, 255);
            case ZONE_FALLOUT -> new Color(162, 215, 106);
            case ZONE_FLARE -> new Color(255, 240, 190);
            case ZONE_HEALING -> new Color(114, 215, 133);
            case ZONE_HASTE -> new Color(130, 240, 180);
            case ZONE_WARD -> new Color(120, 190, 255);
            case ZONE_BLINDING -> new Color(176, 111, 204);
            case ZONE_FIELD, TOWER_SUNDIAL -> TowerLooks.color(TowerLook.PULSE);
            case ZONE_FIELD_BURDEN -> new Color(0x7a6a52);
            case ZONE_FIELD_GRAVITY -> new Color(0x4d6fb8);
            case ZONE_FIELD_UMBRA -> new Color(0x5a4f8a);
            case TOWER_SUNDIAL_UMBRA -> new Color(0x6a58b0);
            case TOWER_STREAM_OUTER -> new Color(0xe2402a);
            case TOWER_STREAM_MIDDLE -> new Color(0xff8a2a);
            case TOWER_SOULFIRE_OUTER -> new Color(0x5a36b8);
            case TOWER_SOULFIRE_MIDDLE -> new Color(0x8f6cf0);
            case PROJECTILE_CANNONBALL -> new Color(139, 90, 43);
            case PROJECTILE_NAPALM -> new Color(255, 130, 30);
            case PROJECTILE_TAR -> new Color(75, 60, 90);
            case PROJECTILE_FROST -> new Color(170, 225, 255);
            case PROJECTILE_NUKE -> new Color(245, 245, 235);
            case PROJECTILE_SHADOW -> new Color(0x6a, 0x70, 0x84, 150);
            case BLAST_RING -> new Color(255, 255, 255);
            case BLAST_NUKE_RING -> new Color(200, 240, 74);
            case PROJECTILE_MISSILE -> new Color(0x5c, 0xc4, 0xe2);
            case PROJECTILE_SMOKE -> new Color(190, 200, 210);
            case PROJECTILE_RUBY -> new Color(0xd0, 0x40, 0x5a);
            case PROJECTILE_SHADE -> new Color(0x9c, 0xa6, 0xb8);
            case STATUS_MARKER_CHILL -> new Color(120, 120, 255);
            case STATUS_MARKER_BURN -> new Color(255, 120, 40);
            case STATUS_MARKER_FREEZE -> new Color(150, 220, 255);
            case STATUS_MARKER_DAZED -> new Color(255, 235, 120);
            case STATUS_MARKER_CHARGED -> new Color(140, 200, 255);
            case STATUS_MARKER_DOOM -> new Color(190, 90, 255);
            case STATUS_MARKER_BLIGHT -> new Color(140, 200, 60);
            case STATUS_MARKER_BACKLASH -> new Color(255, 70, 120);
            case STATUS_MARKER_SILENCED -> new Color(170, 120, 255);
            case STATUS_MARKER_ANCHORED -> new Color(150, 150, 170);
            case STATUS_MARKER_UNRAVELED -> new Color(220, 120, 255);
            case STATUS_MARKER_TOLL -> new Color(255, 170, 70);
            case STATUS_MARKER_DRAGGED -> new Color(110, 120, 200);
            case STATUS_MARKER_DEAD_ZONE -> new Color(130, 130, 130);
            case STATUS_MARKER_WITHERED -> new Color(150, 120, 80);
            case STATUS_MARKER_CRACKED -> new Color(210, 170, 120);
            case STATUS_MARKER_SINGED -> new Color(235, 120, 60);
            case STATUS_MARKER_TARRED -> new Color(70, 55, 45);
            case STATUS_MARKER_BLEEDING -> new Color(200, 30, 50);
            case STATUS_MARKER_SOULFIRE -> new Color(90, 150, 255);
            case STATUS_MARKER_SHIELD -> new Color(220, 220, 100);
            case STATUS_MARKER_INVISIBLE -> new Color(180, 180, 180);
            case STATUS_MARKER_SPRINTING -> new Color(130, 240, 180);
            case STATUS_MARKER_SPELLPROOF -> new Color(170, 120, 255);
            case STATUS_MARKER_UNYIELDING -> new Color(255, 200, 60);
            case STATUS_MARKER_HEAL -> new Color(120, 220, 140);
            case STATUS_MARKER_VULNERABLE -> new Color(235, 80, 150);
            case STATUS_MARKER_REVEALED -> new Color(200, 160, 255);
            case STATUS_MARKER_POISON -> new Color(170, 210, 40);
            case STATUS_MARKER_IRRADIATED -> new Color(225, 240, 60);
            case STATUS_MARKER_SCORCHED -> new Color(170, 80, 40);
            case STATUS_MARKER_SICKENED -> new Color(110, 140, 70);
            case STATUS_MARKER_SUNDERED -> new Color(190, 190, 200);
            case STATUS_MARKER_EXPOSED -> new Color(255, 215, 80);
            case STATUS_MARKER_PRIORITY -> new Color(255, 150, 60);
            case CRIT_SPARK -> Color.WHITE;
            case EXPOSED_GLINT -> new Color(255, 255, 255, 220);
            case MISS_MARK -> new Color(190, 190, 190);
            case FREEZE_CRYSTAL -> new Color(220, 245, 255);
            case SPAWN_BURST -> Color.WHITE;
            case RANK_BADGE_CHEVRON -> Color.WHITE;
            case RANK_BADGE_ELITE -> new Color(230, 190, 60);
            case RANK_BADGE_BOSS -> new Color(210, 210, 220);
            case TRAIT_ICON_PERCENT_RESIST -> new Color(180, 150, 255);
            case DAMAGE_PHYSICAL -> new Color(230, 150, 70);
            case DAMAGE_MAGIC -> new Color(90, 190, 255);
            case TRAIT_ICON_HURT_SPEED -> new Color(255, 140, 140);
            case TRAIT_ICON_HURT_AGILITY -> new Color(200, 250, 120);
            case TRAIT_ICON_REGENERATION -> new Color(110, 220, 120);
            case TRAIT_ICON_HIVEMIND -> new Color(255, 190, 50);
            case TRAIT_ICON_CRUMBLE -> new Color(215, 180, 110);
            case AFFIXED -> new Color(0, 195, 145);
            case DISRUPTION -> new Color(235, 90, 200);
            case TERM_FRAME_CONTROL -> new Color(90, 170, 255);
            case TERM_FRAME_AFFLICTION -> new Color(255, 120, 60);
            case TERM_FRAME_WEAKNESS -> new Color(185, 120, 255);
            case TERM_FRAME_HEX -> new Color(255, 80, 200);
            case TERM_FRAME_MARK -> new Color(255, 210, 80);
            case TERM_FRAME_BOON -> new Color(203, 203, 207);
            case TERM_FRAME_TRAIT -> new Color(170, 178, 190);
            case TERM_FRAME_ABILITY -> new Color(215, 160, 90);
            case TERM_FRAME_TOWER_BUFF -> new Color(217, 217, 221);
            case TERM_FRAME_TOWER_DEBUFF -> new Color(235, 90, 200);
            case TERM_FRAME_MECHANIC -> new Color(216, 216, 220);
            case TERM_FRAME_STATUS -> new Color(173, 173, 176);
            case TERM_STATUS_WAVE -> new Color(231, 231, 236);
            case TERM_STATUS_LIVES -> new Color(255, 110, 130);
            case TERM_STATUS_SCORE -> new Color(255, 210, 80);
            case TERM_STATUS_CASH -> new Color(205, 205, 209);
            case ROUND_SKULL -> new Color(226, 220, 200);
            case ROUND_SKULL_VETERAN -> new Color(130, 200, 255);
            case ROUND_SKULL_ELITE -> new Color(255, 196, 60);
            case ROUND_SKULL_BOSS -> new Color(200, 120, 255);
            case ROUND_SKULL_UNIQUE -> new Color(255, 70, 150);
            case ROUND_CLEARED -> new Color(116, 116, 118);
            case ROUND_LEAKED -> new Color(225, 70, 70);
            case ROUND_CURRENT -> new Color(231, 231, 236);
            case TERM_IMMUNE -> new Color(255, 96, 86);
            case TERM_SPAWN -> new Color(220, 200, 160);
            case TERM_FRENZY -> new Color(255, 140, 60);
            case TERM_HASTE -> new Color(255, 220, 90);
            case TERM_FOURTH_SHOT -> new Color(255, 90, 90);
            case TERM_TAR_SHELL -> new Color(130, 110, 150);
            case TERM_NUKE_SHELL -> new Color(230, 240, 150);
            case TERM_AURA -> new Color(255, 235, 170);
            case TERM_MAGAZINE -> new Color(190, 160, 120);
            case TERM_BASE_PERK -> new Color(231, 231, 236);
            case SELECTION -> new Color(255, 255, 255);
            case UPGRADE_GATE_MET -> Hud.FOREGROUND;
            case UPGRADE_GATE_UNMET -> new Color(255, 120, 120);
        };
    }

    public void paint(Graphics2D g2, RenderFrame frame) {
        g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g2.setRenderingHint(RenderingHints.KEY_ALPHA_INTERPOLATION, RenderingHints.VALUE_ALPHA_INTERPOLATION_QUALITY);
        // Board art is all vector; set so this Graphics2D matches icon rendering, which needs it
        // under HiDPI scaling.
        g2.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BILINEAR);
        g2.setComposite(AlphaComposite.getInstance(AlphaComposite.SRC_OVER));
        // paint() skips super.paint(), so the ground's fill is what clears the previous frame.
        this.groundPainter.paint(g2, frame.ground(), frame.scale(), frame.maxX(), frame.maxY());
        this.light = this.lightOf(frame.ground().light());

        frame.cellGrid().ifPresent(grid -> this.groundMarks.paintCellGrid(g2, grid, frame));
        for (PathMarkerDraw marker : frame.pathMarkers()) {
            this.groundMarks.paintPathMarker(g2, marker);
        }
        for (CellDraw cell : frame.cells()) {
            this.groundMarks.paintCell(g2, cell, frame);
        }
        for (ZonePatchDraw patch : frame.zones()) {
            this.zones.paintPatch(g2, patch, frame.scale(), this.light);
        }
        for (BoardDraw draw : frame.scene()) {
            this.paintDraw(g2, draw, frame.scale());
        }
        frame.boardFlash().ifPresent(flash -> BlastArt.whiteOut(g2, flash, frame.enemies(), frame.maxX(), frame.maxY()));
        this.zones.endFrame();
    }

    private void paintDraw(Graphics2D g2, BoardDraw draw, int scale) {
        switch (draw) {
            case TowerGroundDraw ground -> this.towerGround.paintTowerGround(g2, ground.sprite(), scale, this.light);
            case BlastGroundDraw ground -> BlastArt.ground(g2, ground.blast());
            case ZoneDetailDraw detail -> this.zones.paintDetail(g2, detail.palette(), detail.zone(), this.light);
            case ZoneGroundPieceDraw piece -> GroundArt.piece(g2, piece, scale);
            case EnemyDraw enemy -> this.enemies.paintEnemy(g2, enemy, this.light);
            case EnemyOverlayDraw overlay -> this.enemies.paintOverlay(g2, overlay);
            case CritSparkDraw spark -> this.enemies.paintCritSpark(g2, spark);
            case TowerSpriteDraw sprite -> TowerSprites.paint(g2, sprite, scale, this.light);
            case UpgradeArrowDraw arrow -> this.towerGround.paintUpgradeArrow(g2, arrow.sprite(), scale);
            case TowerEffectDraw effect -> this.towerEffects.paint(g2, effect);
            case ProjectileDraw projectile -> this.paintProjectile(g2, projectile);
        }
    }

    /** The frame's light, the same object while the level's light stays, so kept pictures find their key fast. */
    private SceneLight lightOf(BoardLight board) {
        return this.lightFor.equals(board) ? this.light : this.keepLight(board);
    }

    private SceneLight keepLight(BoardLight board) {
        this.lightFor = board;
        return SceneLight.of(board);
    }

    /** A path's chevron centred on the origin, pointing the way its markers run. */
    void paintPathGlyph(Graphics2D g2, Color color, float size) {
        g2.setColor(color);
        g2.fill(chevronShape(size));
    }

    /** An enemy's body centred on the origin, upright and at full health. */
    void paintEnemyGlyph(Graphics2D g2, EnemyLook body, float size) {
        EnemyLooks.Row row = EnemyLooks.of(body);
        g2.setColor(row.color());
        g2.fill(row.body().at(size));
        row.detail().ifPresent(detail -> {
            g2.setColor(detail.color());
            g2.fill(detail.shape().at(size));
        });
    }

    /** A tower's icon as an info-panel glyph, centred on the origin and reaching {@code size} from it. */
    void paintTowerGlyph(Graphics2D g2, TowerLook look, float size) {
        TowerIcons.paint(g2, look, size / ICON_REACH_CELLS);
    }

    /**
     * An info-panel row's glyph centred on the origin: the board's own marks (trait and effect
     * diamonds, crit spark, slot pip), or a neutral mark for a stat nothing on the board marks.
     */
    void paintRowGlyph(Graphics2D g2, SheetLine.Glyph glyph, Optional<Palette> tone, float size) {
        g2.setColor(tone.map(Java2DFrameRenderer::colorFor).orElse(UNMARKED_GLYPH));
        Stroke defaultStroke = g2.getStroke();
        g2.setStroke(new BasicStroke(HOLLOW_GLYPH_STROKE_WIDTH, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
        switch (glyph) {
            case HOLLOW_DIAMOND -> g2.draw(diamondShape(size));
            case FILLED_DIAMOND -> g2.fill(diamondShape(size));
            case DOT -> g2.fill(circleShape(size * DOT_GLYPH_SIZE_FRACTION));
            case CHEVRON -> g2.fill(chevronShape(size * 0.75f));
            case RING -> g2.draw(circleShape(size * 0.8f));
            case SPARK -> g2.fill(starShape(4, size, size * 0.3f));
            case SKULL -> g2.fill(skullShape(size * 0.85f));
            case PIP -> g2.fill(circleShape(size * 0.6f));
            case CHECK -> g2.draw(checkShape(size * 0.8f));
            case CROSS -> g2.draw(crossStrokesShape(size * 0.6f));
            case LOCK -> {
                g2.fill(lockBodyShape(size * 0.75f));
                g2.draw(lockShackleShape(size * 0.75f));
            }
            case RING_CENTRE -> {
                g2.draw(circleShape(size * 0.8f));
                g2.fill(circleShape(size * 0.25f));
            }
            case BROKEN_RING -> g2.draw(new Arc2D.Float(-size * 0.8f, -size * 0.8f, size * 1.6f, size * 1.6f, 120f, 300f,
                    Arc2D.OPEN));
            case WEDGE -> g2.fill(new Arc2D.Float(-size, -size * 0.6f, size * 2f, size * 2f, 55f, 70f, Arc2D.PIE));
            case CASH -> CashMark.paint(g2, 0f, 0f, size * 2f);
            case PIERCE -> {
                g2.draw(new Line2D.Float(size * 0.2f, -size * 0.8f, size * 0.2f, size * 0.8f));
                g2.draw(new Line2D.Float(-size * 0.9f, 0f, size * 0.8f, 0f));
                g2.fill(AffineTransform.getTranslateInstance(size * 0.6f, 0f)
                        .createTransformedShape(chevronShape(size * 0.45f)));
            }
            case CROSSHAIR, CROSSHAIR_FILLED -> {
                g2.draw(circleShape(size * 0.65f));
                g2.draw(new Line2D.Float(-size, 0f, -size * 0.35f, 0f));
                g2.draw(new Line2D.Float(size * 0.35f, 0f, size, 0f));
                g2.draw(new Line2D.Float(0f, -size, 0f, -size * 0.35f));
                g2.draw(new Line2D.Float(0f, size * 0.35f, 0f, size));
                if (glyph == SheetLine.Glyph.CROSSHAIR_FILLED) {
                    g2.fill(circleShape(size * 0.25f));
                }
            }
            case HOLLOW_SPARK -> g2.draw(starShape(4, size, size * 0.3f));
            case HOLLOW_SHIELD -> g2.draw(shieldShape(size * 0.85f));
            case FILLED_SHIELD -> g2.fill(shieldShape(size * 0.85f));
            case CRACKED_SHIELD -> {
                g2.draw(shieldShape(size * 0.85f));
                Path2D.Float crack = new Path2D.Float();
                crack.moveTo(-size * 0.1f, -size * 0.8f);
                crack.lineTo(size * 0.15f, -size * 0.2f);
                crack.lineTo(-size * 0.15f, size * 0.15f);
                crack.lineTo(size * 0.05f, size * 0.6f);
                g2.draw(crack);
            }
            case PLUS -> {
                g2.fill(new Rectangle2D.Float(-size * 0.25f, -size * 0.8f, size * 0.5f, size * 1.6f));
                g2.fill(new Rectangle2D.Float(-size * 0.8f, -size * 0.25f, size * 1.6f, size * 0.5f));
            }
            case COMET -> {
                g2.fill(AffineTransform.getTranslateInstance(size * 0.4f, -size * 0.4f)
                        .createTransformedShape(circleShape(size * 0.45f)));
                g2.draw(new Line2D.Float(-size * 0.8f, size * 0.8f, size * 0.1f, -size * 0.1f));
            }
        }
        g2.setStroke(defaultStroke);
    }

    /** A heater shield: flat top, sides curving to a point. */
    private static Shape shieldShape(float size) {
        Path2D.Float shield = new Path2D.Float();
        shield.moveTo(-size, -size);
        shield.lineTo(size, -size);
        shield.lineTo(size, -size * 0.1f);
        shield.quadTo(size * 0.9f, size * 0.7f, 0f, size * 1.1f);
        shield.quadTo(-size * 0.9f, size * 0.7f, -size, -size * 0.1f);
        shield.closePath();
        return shield;
    }

    /** A tick mark, to be stroked. */
    private static Shape checkShape(float size) {
        GeneralPath p = new GeneralPath();
        p.moveTo(-size, 0);
        p.lineTo(-size * 0.3f, size * 0.7f);
        p.lineTo(size, -size * 0.7f);
        return p;
    }

    /** A padlock's body: the lower part of the glyph box. */
    private static Shape lockBodyShape(float size) {
        return new RoundRectangle2D.Float(-size * 0.8f, -size * 0.1f, size * 1.6f, size * 1.1f, size * 0.3f, size * 0.3f);
    }

    /** A padlock's shackle: an arch standing on the body. */
    private static Shape lockShackleShape(float size) {
        GeneralPath p = new GeneralPath();
        p.moveTo(-size * 0.5f, -size * 0.1f);
        p.lineTo(-size * 0.5f, -size * 0.45f);
        p.quadTo(-size * 0.5f, -size, 0, -size);
        p.quadTo(size * 0.5f, -size, size * 0.5f, -size * 0.45f);
        p.lineTo(size * 0.5f, -size * 0.1f);
        return p;
    }

    private static Shape crossStrokesShape(float size) {
        GeneralPath p = new GeneralPath();
        p.moveTo(-size, -size);
        p.lineTo(size, size);
        p.moveTo(size, -size);
        p.lineTo(-size, size);
        return p;
    }

    /**
     * Renders one tower's icon for the toolbar: its mark in its colour, the part that moves in a lighter tone.
     * Transparent background; the control paints its own face.
     */
    public BufferedImage renderTowerIcon(TowerLook look, int size) {
        BufferedImage image = new BufferedImage(size, size, BufferedImage.TYPE_INT_ARGB);
        Graphics2D g2 = image.createGraphics();
        g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g2.translate(size / 2.0, size / 2.0);
        TowerIcons.paint(g2, look, size);
        g2.dispose();
        return image;
    }

    static void paintFilledCircle(Graphics2D g2, Palette palette, float centerX, float centerY, float radius) {
        g2.setColor(colorFor(palette));
        g2.fill(new Ellipse2D.Float(centerX - radius, centerY - radius, radius * 2, radius * 2));
    }

    private void paintProjectile(Graphics2D g2, ProjectileDraw projectile) {
        switch (projectile) {
            case CannonballDraw shell ->
                    paintShell(g2, shell);
            case MissileDraw missile -> this.paintMissile(g2, missile);
            case SmokeDraw smoke -> this.paintSmoke(g2, smoke);
        }
    }

    /** The shadow on the ground, then the shell over it, lifted along its arc, in its kind's drawing if it has one. */
    static void paintShell(Graphics2D g2, CannonballDraw shell) {
        float radius = PROJECTILE_SIZE * shell.size();
        float shadowX = radius * SHELL_SHADOW_WIDTH * shell.shadowScale();
        float shadowY = shadowX * SHELL_SHADOW_FLATTENING;
        g2.setColor(colorFor(Palette.PROJECTILE_SHADOW));
        g2.fill(new Ellipse2D.Float(shell.x() - shadowX, shell.y() - shadowY, shadowX * 2, shadowY * 2));
        float x = shell.x();
        float y = shell.y() - shell.lift();
        shell.trail().ifPresent(trail -> BlastArt.trail(g2, trail, PROJECTILE_SIZE));
        if (shell.tailX() != x || shell.tailY() != y) {
            Stroke defaultStroke = g2.getStroke();
            g2.setColor(ColorAlpha.scaleAlpha(colorFor(shell.palette()), SHELL_STREAK_ALPHA));
            g2.setStroke(new BasicStroke(radius, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
            g2.draw(new Line2D.Float(shell.tailX(), shell.tailY(), x, y));
            g2.setStroke(defaultStroke);
        }
        shell.kind().ifPresentOrElse(kind -> TowerSprites.paintShell(g2, kind, x, y, radius),
                () -> paintBall(g2, shell, x, y, radius));
    }

    /** A shell of no kind of its own: a lit ball in its colour. */
    private static void paintBall(Graphics2D g2, CannonballDraw shell, float x, float y, float radius) {
        Tones tones = Tones.of(colorFor(shell.palette()));
        g2.setColor(tones.shade());
        g2.fill(new Ellipse2D.Float(x - radius, y - radius, radius * 2, radius * 2));
        float lit = radius * SHELL_LIT_SHARE;
        float shift = radius - lit;
        g2.setColor(tones.body());
        g2.fill(new Ellipse2D.Float(x - radius, y - radius, lit * 2 + shift, lit * 2 + shift));
        float glint = radius * SHELL_GLINT_SHARE;
        g2.setColor(tones.highlight());
        g2.fill(new Ellipse2D.Float(x - radius * 0.62f, y - radius * 0.62f, glint * 2, glint * 2));
    }

    private void paintMissile(Graphics2D g2, MissileDraw missile) {
        AffineTransform save = g2.getTransform();
        g2.translate(missile.x(), missile.y());
        g2.rotate(missile.facingRadians());
        MissileArt.paint(g2, missile.kind(), missile.length(), false);
        g2.setTransform(save);
    }

    private void paintSmoke(Graphics2D g2, SmokeDraw smoke) {
        Composite save = g2.getComposite();
        g2.setComposite(AlphaComposite.getInstance(AlphaComposite.SRC_OVER, Math.clamp(smoke.alpha(), 0f, 1f)));
        paintFilledCircle(g2, smoke.palette(), smoke.x(), smoke.y(), smoke.radius());
        g2.setComposite(save);
    }

}
