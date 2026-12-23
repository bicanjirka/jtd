package td.ui.paint;

import td.ui.render.ColorRole;
import td.ui.render.EffectLook;
import td.ui.render.MarkerLook;
import td.ui.render.Palette;
import td.ui.render.TowerLook;
import td.ui.render.ZoneLook;

import java.awt.Color;

/**
 * The colour of every {@link ColorRole}: a board look's from its role's table, an interface tone's from its case. A
 * tower's colour in text is a {@link Palette} tone whose case reads its {@link TowerLooks} row.
 */
public final class RoleColors {

    private RoleColors() {
    }

    public static Color colorFor(ColorRole role) {
        return switch (role) {
            case Palette tone -> toneColor(tone);
            case MarkerLook look -> MarkerLooks.color(look);
            case ZoneLook look -> ZoneLooks.color(look);
            case EffectLook look -> EffectLooks.color(look);
        };
    }

    private static Color toneColor(Palette tone) {
        return switch (tone) {
            case TOWER_SNIPER_BODY -> TowerLooks.color(TowerLook.SNIPER);
            case TOWER_BURST_BODY -> TowerLooks.color(TowerLook.BURST);
            case TOWER_STORMCALLER_BODY -> TowerLooks.color(TowerLook.STORMCALLER);
            case TOWER_HEXER_BODY -> TowerLooks.color(TowerLook.HEXER);
            case TOWER_OBELISK_BODY -> TowerLooks.color(TowerLook.OBELISK);
            case TOWER_BEACON_BODY -> TowerLooks.color(TowerLook.BEACON);
            case TOWER_MORTAR_BODY -> TowerLooks.color(TowerLook.MORTAR);
            case TOWER_AERIE_BODY -> TowerLooks.color(TowerLook.AERIE);
            case TOWER_SCORCHER_BODY -> TowerLooks.color(TowerLook.SCORCHER);
            case TOWER_UPGRADE_TIER_3 -> new Color(127, 212, 255);
            case TOWER_UPGRADE_TIER_0 -> new Color(225, 225, 230);
            case TOWER_UPGRADE_TIER_1 -> new Color(255, 200, 60);
            case TOWER_UPGRADE_TIER_2 -> new Color(200, 100, 255);
            case TOWER_SNIPER_LASER -> new Color(255, 60, 60);
            case TOWER_SNIPER_SILVER -> new Color(170, 210, 255);
            case HEX_RUNE -> new Color(225, 170, 255);
            case SHELL_NORMAL -> new Color(123, 132, 150);
            case TOWER_STREAM_MIDDLE -> new Color(0xff8a2a);
            case TOWER_TANK_SOUL -> new Color(0xac70ff);
            case TOWER_TANK_COLD -> new Color(0x8ccaf0);
            case BLAST_NUKE_RING -> new Color(200, 240, 74);
            case STATUS_MARKER_CHARGED -> new Color(140, 200, 255);
            case FREEZE_CRYSTAL -> new Color(220, 245, 255);
            case TRAIT_ICON_PERCENT_RESIST -> new Color(180, 150, 255);
            case DAMAGE_PHYSICAL -> new Color(230, 150, 70);
            case DAMAGE_MAGIC -> new Color(90, 190, 255);
            case TRAIT_ICON_HURT_SPEED -> new Color(255, 140, 140);
            case TRAIT_ICON_HURT_AGILITY -> new Color(200, 250, 120);
            case TRAIT_ICON_REGENERATION -> new Color(110, 220, 120);
            case TRAIT_ICON_HIVEMIND -> new Color(255, 190, 50);
            case TRAIT_ICON_CRUMBLE -> new Color(215, 180, 110);
            case TRAIT_ICON_AIRBORNE -> new Color(190, 225, 255);
            case TRAIT_ICON_SURE_FOOTED -> new Color(170, 140, 100);
            case TRAIT_ICON_TEMPERED -> new Color(200, 225, 235);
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
            case ROUND_SKULL_CHAMPION -> new Color(200, 120, 255);
            case ROUND_SKULL_BOSS -> new Color(255, 70, 150);
            case ROUND_CLEARED -> new Color(116, 116, 118);
            case ROUND_LEAKED -> new Color(225, 70, 70);
            case ROUND_CURRENT -> new Color(231, 231, 236);
            case TERM_IMMUNE -> new Color(255, 96, 86);
            case TERM_SPAWN -> new Color(220, 200, 160);
            case TERM_FRENZY -> new Color(255, 140, 60);
            case TERM_HASTE -> new Color(255, 220, 90);
            case TERM_LEVEL_SPELL -> new Color(160, 90, 230);
            case TERM_FOURTH_SHOT -> new Color(255, 90, 90);
            case TERM_TAR_SHELL -> new Color(130, 110, 150);
            case TERM_NUKE_SHELL -> new Color(230, 240, 150);
            case TERM_BEACON -> new Color(255, 235, 170);
            case TERM_MAGAZINE -> new Color(190, 160, 120);
            case TERM_BASE_PERK -> new Color(231, 231, 236);
            case UPGRADE_GATE_MET -> Hud.FOREGROUND;
            case UPGRADE_GATE_UNMET -> new Color(255, 120, 120);
        };
    }
}
