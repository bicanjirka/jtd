package td.ui;

import td.board.BoardLight;
import td.ui.render.BlastGroundDraw;
import td.ui.render.BoardDraw;
import td.ui.render.CellDraw;
import td.ui.render.CritSparkDraw;
import td.ui.render.EnemyDraw;
import td.ui.render.EnemyOverlayDraw;
import td.ui.render.Palette;
import td.ui.render.PathMarkerDraw;
import td.ui.render.ProjectileDraw;
import td.ui.render.RenderFrame;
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
import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.RenderingHints;

/**
 * Turns a {@link RenderFrame} into {@code Graphics2D} calls: the only way board content is painted. It lays the floor,
 * then paints the frame's layers in their order, handing each draw record to the painter of its family, under the
 * level's light; {@link #colorFor} holds the colour of every {@link Palette} tone.
 * <p>
 * {@code Panel*} components use AWT for layout and previews but never paint board content; they paint through the same
 * painters ({@link EnemyPainter}, {@link GlyphPainter}, {@link GroundMarkPainter}).
 */
@ThreadConfined(value = ThreadConfined.Owner.EVENT_DISPATCH_THREAD)
public final class Java2DFrameRenderer {

    private final GroundPainter groundPainter = new GroundPainter();
    private final EnemyPainter enemies = new EnemyPainter();
    private final GroundMarkPainter groundMarks = new GroundMarkPainter();
    private final ProjectilePainter projectiles = new ProjectilePainter();
    private final TowerEffectPainter towerEffects = new TowerEffectPainter(this.projectiles);
    private final TowerGroundPainter towerGround = new TowerGroundPainter();
    private final ZonePainter zones = new ZonePainter(new KeptPatches());
    private SceneLight light = SceneLight.none();
    private BoardLight lightFor = BoardLight.house();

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
        frame.boardFlash().ifPresent(flash -> NukeBlastArt.whiteOut(g2, flash, frame.enemies(), frame.maxX(), frame.maxY()));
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
            case ProjectileDraw projectile -> this.projectiles.paint(g2, projectile);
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
}
