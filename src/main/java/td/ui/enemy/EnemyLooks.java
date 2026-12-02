package td.ui.enemy;

import td.ui.being.BodyExtent;
import td.ui.paint.MarkerLooks;
import td.ui.render.CastLook;
import td.ui.render.EnemyBarLook;
import td.ui.render.EnemyDotLook;
import td.ui.render.EnemyLook;
import td.ui.render.MarkerLook;
import td.ui.render.RankLook;

import java.awt.Color;
import java.util.EnumMap;
import java.util.Map;

/** What every enemy look shares: how far its being reaches at each rank, and the tones of its bars, casts, dots and ghost. */
public final class EnemyLooks {

    private static final Map<EnemyLook, BodyExtent[]> EXTENTS = measured();
    private static final Color SHIELD_BAR = new Color(0xFF, 0xDC, 0x78);
    private static final Color HEALTH_BAR = new Color(0xE8, 0xE4, 0xDA);
    /** A summons has no effect of its own to borrow a colour from: the violet of a portal. */
    private static final Color CAST_SUMMON = new Color(0xC8, 0x96, 0xFF);
    private static final Color DEBUFF_DOT = new Color(0xE8, 0xA0, 0xC8);
    private static final Color SPOTTED_DOT = new Color(0xF0, 0xD0, 0x60);
    private static final Color BUFF_DOT = new Color(0xA8, 0xC8, 0xFF);
    private static final Color HIDDEN = new Color(0xC4, 0xCC, 0xE0);

    private EnemyLooks() {
    }

    /** How far {@code look}'s art reaches round its point at {@code rank}, whichever way it faces. */
    public static BodyExtent extent(EnemyLook look, RankLook rank) {
        return EXTENTS.get(look)[rank.ordinal()];
    }

    private static Map<EnemyLook, BodyExtent[]> measured() {
        Map<EnemyLook, BodyExtent[]> extents = new EnumMap<>(EnemyLook.class);
        for (EnemyLook look : EnemyLook.values()) {
            BodyExtent[] byRank = new BodyExtent[RankLook.values().length];
            for (RankLook rank : RankLook.values()) {
                byRank[rank.ordinal()] = EnemyBeings.of(look).drawn(BeingPose.standing(rank)).extent();
            }
            extents.put(look, byRank);
        }
        return extents;
    }

    /** The one tone every hidden enemy's ghost is drawn in, whatever its own colour. */
    static Color hiddenTone() {
        return HIDDEN;
    }

    static Color barColor(EnemyBarLook look) {
        return switch (look) {
            case SHIELD -> SHIELD_BAR;
            case HEALTH, CAST_RELEASED -> HEALTH_BAR;
            case CAST_HEAL -> castColor(CastLook.HEAL);
            case CAST_WARD -> castColor(CastLook.WARD);
            case CAST_BOON -> castColor(CastLook.BOON);
            case CAST_SUMMON -> castColor(CastLook.SUMMON);
            case CAST_SHOVE -> castColor(CastLook.SHOVE);
            case CAST_REWIND -> castColor(CastLook.REWIND);
            case CAST_HEX -> castColor(CastLook.HEX);
            case CAST_BROKEN -> MarkerLooks.color(MarkerLook.DEAD_ZONE);
        };
    }

    /** A cast takes the colour of the effect it gives, a ward the shield bar's. */
    static Color castColor(CastLook look) {
        return switch (look) {
            case HEAL, REWIND -> MarkerLooks.color(MarkerLook.HEAL);
            case WARD -> SHIELD_BAR;
            case BOON, SHOVE -> MarkerLooks.color(MarkerLook.SPRINTING);
            case SUMMON -> CAST_SUMMON;
            case HEX -> MarkerLooks.color(MarkerLook.DISRUPTION);
        };
    }

    static Color dotColor(EnemyDotLook look) {
        return switch (look) {
            case DEBUFF -> DEBUFF_DOT;
            case SPOTTED -> SPOTTED_DOT;
            case BUFF -> BUFF_DOT;
        };
    }
}
