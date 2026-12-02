package td.ui.enemy;

import td.ui.being.BodyExtent;
import td.ui.paint.MarkerLooks;
import td.ui.render.CastLook;
import td.ui.render.EnemyBarLook;
import td.ui.render.EnemyBarsDraw;
import td.ui.render.EnemyDotLook;
import td.ui.render.EnemyLook;
import td.ui.render.MarkerLook;
import td.ui.render.RankLook;

import java.awt.Color;
import java.util.EnumMap;
import java.util.Map;
import java.util.Optional;

/** What every enemy look shares: how far its being reaches at each rank, and the tones of its bars, casts and dots. */
public final class EnemyLooks {

    private static final Map<EnemyLook, BodyExtent[]> EXTENTS = measured();
    private static final Color SHIELD_BAR = new Color(0xFF, 0xDC, 0x78);
    private static final Color HEALTH_BAR = new Color(0xE8, 0xE4, 0xDA);
    /** The health a bar has lost: a faint warm groove, not a second bar. */
    private static final Color BAR_GROOVE = new Color(0x8A, 0x4A, 0x42);
    /** What a ward gives, the shield, as a cast and an aura show it: its cream, paler than the egg it lays. */
    private static final Color CAST_WARD = new Color(0xE8, 0xDC, 0x8A);
    /** A summons has no effect of its own to borrow a colour from: the violet of a portal. */
    private static final Color CAST_SUMMON = new Color(0xC8, 0x96, 0xFF);
    /** A shove gives no status either: the wind's white-teal. */
    private static final Color CAST_SHOVE = new Color(200, 240, 232);
    /** Nor does a rewind: the sands' clear glass, deeper and more violet than the player's frost. */
    private static final Color CAST_REWIND = new Color(146, 186, 238);
    private static final Color DEBUFF_DOT = new Color(0xE8, 0xA0, 0xC8);
    private static final Color SPOTTED_DOT = new Color(0xF0, 0xD0, 0x60);
    private static final Color BUFF_DOT = new Color(0xA8, 0xC8, 0xFF);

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

    static Color barGroove() {
        return BAR_GROOVE;
    }

    /** A bar's colour: a cast's thread in the colour of what it gives, as its wind-up and release are. */
    static Color barColor(EnemyBarsDraw.Bar bar) {
        return switch (bar.look()) {
            case CAST_HEAL -> castColor(CastLook.HEAL, bar.gives());
            case CAST_WARD -> castColor(CastLook.WARD, bar.gives());
            case CAST_BOON -> castColor(CastLook.BOON, bar.gives());
            case SHIELD, HEALTH, CAST_SUMMON, CAST_SHOVE, CAST_REWIND, CAST_HEX, CAST_RELEASED, CAST_BROKEN ->
                    barColor(bar.look());
        };
    }

    private static Color castColor(CastLook look, Optional<MarkerLook> gives) {
        return gives.map(given -> castColor(look, given)).orElseGet(() -> castColor(look));
    }

    private static Color barColor(EnemyBarLook look) {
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

    /** A cast of {@code look}'s family before it is known what it gives: the colour of what that family gives. */
    static Color castColor(CastLook look) {
        return switch (look) {
            case HEAL -> MarkerLooks.color(MarkerLook.HEAL);
            case WARD -> CAST_WARD;
            case BOON -> MarkerLooks.color(MarkerLook.SPRINTING);
            case SUMMON -> CAST_SUMMON;
            case SHOVE -> CAST_SHOVE;
            case REWIND -> CAST_REWIND;
            case HEX -> MarkerLooks.color(MarkerLook.DISRUPTION);
        };
    }

    /**
     * A cast that gave {@code given}: the colour of the status it gave, where its family gives one; a family that gives
     * none keeps its own.
     */
    static Color castColor(CastLook look, MarkerLook given) {
        return switch (look) {
            case HEAL, WARD, BOON -> givenColor(given);
            case SUMMON, SHOVE, REWIND, HEX -> castColor(look);
        };
    }

    /** The colour a cast or an aura that gives {@code given} shows: a shield's cream, else the status's own. */
    static Color givenColor(MarkerLook given) {
        return given == MarkerLook.SHIELD ? CAST_WARD : MarkerLooks.color(given);
    }

    static Color dotColor(EnemyDotLook look) {
        return switch (look) {
            case DEBUFF -> DEBUFF_DOT;
            case SPOTTED -> SPOTTED_DOT;
            case BUFF -> BUFF_DOT;
        };
    }
}
