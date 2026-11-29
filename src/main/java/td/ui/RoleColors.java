package td.ui;

import td.ui.render.ColorRole;
import td.ui.render.MarkerLook;
import td.ui.render.Palette;
import td.ui.render.TowerLook;

import java.awt.Color;

/** The colour of every {@link ColorRole}: a board look's from its role's table, an interface tone's from its case. */
final class RoleColors {

    private RoleColors() {
    }

    static Color colorFor(ColorRole role) {
        return switch (role) {
            case Palette tone -> toneColor(tone);
            case MarkerLook look -> MarkerLooks.color(look);
        };
    }

    private static Color toneColor(Palette tone) {
        return switch (tone) {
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
            case UPGRADE_GATE_MET -> Hud.FOREGROUND;
            case UPGRADE_GATE_UNMET -> new Color(255, 120, 120);
        };
    }
}
