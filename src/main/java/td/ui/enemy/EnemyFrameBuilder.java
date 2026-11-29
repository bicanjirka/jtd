package td.ui.enemy;

import td.effect.EffectCategory;
import td.effect.EffectKind;
import td.effect.IceKind;
import td.enemy.AffixTier;
import td.enemy.BodyArchetype;
import td.enemy.CarriedAffix;
import td.enemy.DefinedEnemyMob;
import td.enemy.EnemyMob;
import td.enemy.EnemyMobVisitor;
import td.enemy.MobMoments.Moment;
import td.enemy.Rank;
import td.enemy.SupportAura;
import td.ui.paint.MomentLength;
import td.ui.render.AffixPip;
import td.ui.render.AffixPipsDraw;
import td.ui.render.BoardDraw;
import td.ui.render.CritSparkDraw;
import td.ui.render.EffectPulseDraw;
import td.ui.render.EnemyBarLook;
import td.ui.render.EnemyBarsDraw;
import td.ui.render.EnemyBodyDraw;
import td.ui.render.EnemyBurstDraw;
import td.ui.render.EnemyBurstLook;
import td.ui.render.EnemyDotLook;
import td.ui.render.EnemyDotsDraw;
import td.ui.render.EnemyDraw;
import td.ui.render.EnemyEggDraw;
import td.ui.render.EnemyEmissionDraw;
import td.ui.render.EnemyEmissionLook;
import td.ui.render.EnemyFadeDraw;
import td.ui.render.EnemyIceDraw;
import td.ui.render.EnemyLook;
import td.ui.render.EnemyOverlayDraw;
import td.ui.render.EnemyRingDraw;
import td.ui.render.EnemyTintDraw;
import td.ui.render.EnemyTintLook;
import td.ui.render.HexGlyph;
import td.ui.render.HexRuneDraw;
import td.ui.render.IceLook;
import td.ui.render.MarkerLook;
import td.ui.render.MissMarkDraw;
import td.ui.render.PlacedDraw;
import td.ui.render.RankBadge;
import td.ui.render.RankBadgeDraw;
import td.ui.render.SilenceMarkDraw;
import td.ui.render.TollMarkDraw;
import td.util.ThreadConfined;

import java.util.ArrayList;
import java.util.EnumSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.OptionalInt;
import java.util.Set;

/**
 * Describes each enemy's body and effects as draw commands, switching on its
 * {@link BodyArchetype}. A live body is interpolated between ticks; a dying one is drawn where it
 * died, since it no longer moves.
 */
@ThreadConfined(value = ThreadConfined.Owner.ENCLOSING)
public final class EnemyFrameBuilder implements EnemyMobVisitor<Void> {

    static final int CRIT_SPARK_DURATION_TICKS = MomentLength.SHORT.ticks();
    /** Fixed, so a crit looks the same on every enemy. */
    private static final float CRIT_SPARK_FIXED_SCALE = 12f;
    /** Where Exposed's glint sits off the body's centre, and its size, as shares of the body. */
    private static final float GLINT_OFFSET_SHARE = 0.75f;
    private static final float GLINT_SIZE_SHARE = 0.45f;
    private static final Map<EffectKind, HexGlyph> RUNES = Map.of(
            EffectKind.DOOM, HexGlyph.DOOM, EffectKind.BLIGHT, HexGlyph.BLIGHT, EffectKind.BACKLASH, HexGlyph.BACKLASH);

    static {
        for (EffectKind kind : EffectKind.values()) {
            if (kind.category() == EffectCategory.HEX && !RUNES.containsKey(kind)) {
                throw new IllegalStateException("No rune for the hex " + kind);
            }
        }
    }

    static final int MISS_MARK_DURATION_TICKS = MomentLength.BEAT.ticks();
    static final int CLOAK_FADE_DURATION_TICKS = MomentLength.SHORT.ticks();
    static final int SHIELD_FLASH_DURATION_TICKS = MomentLength.BLINK.ticks();
    static final int SHIELD_POP_DURATION_TICKS = MomentLength.SHORT.ticks();
    static final int ICE_SHARDS_DURATION_TICKS = MomentLength.SHORT.ticks();
    /** How long plus signs keep rising after health is turned back at once. */
    static final int REWIND_HEAL_DURATION_TICKS = MomentLength.SLOW.ticks();
    /** The share of full health a second at which plus signs reach their most. */
    private static final float MOST_HEALING_PER_SECOND = 0.06f;
    private static final float DAZE_SWAY_RADIANS = 0.09f;
    private static final float DAZE_SWAY_RATE = 5.5f;
    /**
     * A body reaching further than this share of its scale is treated as larger by what must wrap around it; up to
     * here a square's corners still fit an egg made for its scale.
     */
    private static final float HULL_REACH = 1.41f;
    /** What the egg adds to a body's radius across and up: a share of it, up to a limit so a boss's doesn't cover the lane. */
    private static final float EGG_WIDTH_SHARE = 0.5f;
    private static final float EGG_HEIGHT_SHARE = 0.72f;
    private static final float EGG_MOST_WIDTH = 6f;
    private static final float EGG_MOST_HEIGHT = 8.6f;
    private static final float EGG_MARGIN = 2.5f;
    /** Ice grows with a body up to this radius, then more slowly for the same reason. */
    private static final float ICE_FULL_GROWTH_RADIUS = 12f;
    private static final float ICE_LATER_GROWTH = 0.72f;
    /** How far the egg's bottom sits from the centre, against its top. */
    private static final float EGG_BOTTOM_SHARE = 0.92f;
    /** How close the selection ring keeps to what it snaps around. */
    private static final float SELECTION_RING_MARGIN = 2f;
    /** The least of its width a shield's bar shows, so even a sliver of shield can be seen. */
    private static final float SHIELD_BAR_MIN_FILL = 0.08f;
    /** Enemies on one board can have nearby ids; the multiplier spreads their particle timing apart. */
    private static final float SEED_SPREAD = 3.7f;
    private static final int SEED_WRAP = 4096;
    private static final float SUPPORT_AURA_RING_ALPHA = 0.25f;
    private static final float SELECTION_RING_SCALE_FRACTION = 1.6f;
    private static final float SELECTION_RING_ALPHA = 0.9f;
    // Always on and only a few enemies have it, so it can stay faint: it says which towers are being harmed.
    private static final float DISRUPTION_RING_ALPHA = 0.2f;
    static final int EFFECT_PULSE_DURATION_TICKS = MomentLength.SHORT.ticks();
    /** Runes sit in a row over the body; their size is fixed. */
    private static final float RUNE_ROW_OFFSET_FRACTION = 0.6f;
    private static final float RUNE_FIXED_SCALE = 2.75f;
    private static final float RUNE_SPACING = 9.5f;
    /** Toll's ring has a segment for each stack a plain field builds, just outside the selection ring. */
    private static final int TOLL_SEGMENTS = 5;
    private static final float TOLL_RING_MARGIN = 2f;
    private static final float SILENCE_MARK_SIZE = 7f;
    private static final float SILENCE_MARK_GAP = 4f;
    /** How far a cast with no reach of its own rings out, relative to the body. */
    private static final float CAST_PULSE_RADIUS_FRACTION = 1.6f;
    /** Larger than a cast's: it marks a new mob, not a change on an existing one. */
    private static final float SPAWN_BURST_RADIUS_FRACTION = 2.2f;
    /** A bar's width against the body's scale, and the least it may be: a bar under a tiny body must still read. */
    private static final float BAR_WIDTH_SCALE_FRACTION = 1.8f;
    private static final float BAR_MIN_WIDTH = 8.2f;
    /** Under the furthest the body's art reaches, with room left for a pulsing body. */
    private static final float BAR_GAP = 3f;
    /** A dot's centre below the body's art, and the bars' top below the dots' centre when there are dots. */
    private static final float DOT_GAP = 3f;
    private static final float DOT_TO_BAR_GAP = 3.3f;
    /** The same on every enemy: a big body's size already says what its rank would. */
    private static final float RANK_BADGE_SIZE = 3.6f;
    private static final float RANK_BADGE_GAP = 5f;
    private static final float AFFIX_PIP_SIZE = RANK_BADGE_SIZE;
    private static final float AFFIX_PIP_STEP = 8.4f;
    /** Pips shrink with a body smaller than this, so a swarm's members aren't buried under them. */
    private static final float AFFIX_PIP_FULL_BODY_SCALE = 6f;
    private static final float AFFIX_PIP_LEAST_SHARE = 0.5f;
    /** A long tail or antenna shouldn't lift the badge off the body it belongs to. */
    private static final float RANK_BADGE_REACH_LIMIT = 1.3f;
    private final List<EnemyDraw> draws = new ArrayList<>();
    private final List<EnemyOverlayDraw> overlayDraws = new ArrayList<>();
    /** Read last, so every enemy's badge, runes, dots and bars stay readable over every enemy's effects. */
    private final List<EnemyOverlayDraw> markDraws = new ArrayList<>();
    private final List<EnemyOverlayDraw> badgeDraws = new ArrayList<>();
    /** Everything above, in the order it was added, each at the foot of the enemy it belongs to. */
    private final List<PlacedDraw> placed = new ArrayList<>();
    private final int gameTime;
    private final double interpolationAlpha;
    private final Optional<EnemyMob> selected;
    private final float animationSeconds;
    /** The foot of the enemy being visited. */
    private float foot;

    public EnemyFrameBuilder(int gameTime, double interpolationAlpha) {
        this(gameTime, interpolationAlpha, Optional.empty(), 0.0);
    }

    /** Also rings {@code selected}, the enemy the player is inspecting; emissions run on {@code animationSeconds}. */
    public EnemyFrameBuilder(int gameTime, double interpolationAlpha, Optional<EnemyMob> selected, double animationSeconds) {
        this.gameTime = gameTime;
        this.interpolationAlpha = interpolationAlpha;
        this.selected = selected;
        this.animationSeconds = (float) animationSeconds;
    }

    private static float lerp(double from, double to, double alpha) {
        return (float) (from + (to - from) * alpha);
    }

    public static MarkerLook markerLookFor(EffectKind kind) {
        return switch (kind) {
            case CHILL -> MarkerLook.CHILL;
            case BURN -> MarkerLook.BURN;
            case FREEZE -> MarkerLook.FREEZE;
            case SHIELD -> MarkerLook.SHIELD;
            case INVISIBLE -> MarkerLook.INVISIBLE;
            case HEAL -> MarkerLook.HEAL;
            case VULNERABLE -> MarkerLook.VULNERABLE;
            case REVEALED -> MarkerLook.REVEALED;
            case POISON -> MarkerLook.POISON;
            case IRRADIATED -> MarkerLook.IRRADIATED;
            case SCORCHED -> MarkerLook.SCORCHED;
            case SICKENED -> MarkerLook.SICKENED;
            case SUNDERED -> MarkerLook.SUNDERED;
            case EXPOSED -> MarkerLook.EXPOSED;
            case PRIORITY -> MarkerLook.PRIORITY;
            case DAZED -> MarkerLook.DAZED;
            case DOOM -> MarkerLook.DOOM;
            case BLIGHT -> MarkerLook.BLIGHT;
            case BACKLASH -> MarkerLook.BACKLASH;
            case SILENCED -> MarkerLook.SILENCED;
            case ANCHORED -> MarkerLook.ANCHORED;
            case UNRAVELED -> MarkerLook.UNRAVELED;
            case TOLL -> MarkerLook.TOLL;
            case DRAGGED -> MarkerLook.DRAGGED;
            case DEAD_ZONE -> MarkerLook.DEAD_ZONE;
            case WITHERED -> MarkerLook.WITHERED;
            case CRACKED -> MarkerLook.CRACKED;
            case SINGED -> MarkerLook.SINGED;
            case TARRED -> MarkerLook.TARRED;
            case BLEEDING -> MarkerLook.BLEEDING;
            case SOULFIRE -> MarkerLook.SOULFIRE;
            case SPRINTING, HASTENED -> MarkerLook.SPRINTING;
            case SPELLPROOF -> MarkerLook.SPELLPROOF;
            case UNYIELDING, RESOLVE -> MarkerLook.UNYIELDING;
        };
    }

    /** How far over a body of {@code scale} and {@code archetype} the top of its badge row stands, from its centre. */
    public static float badgeRowTop(BodyArchetype archetype, float scale) {
        // A pip's radius and a badge's reach are both at most the badge size.
        return badgeLift(scale * EnemyLooks.of(lookFor(archetype)).reach(), scale) + RANK_BADGE_GAP + RANK_BADGE_SIZE;
    }

    private static float badgeLift(float reach, float scale) {
        return Math.min(reach, scale * RANK_BADGE_REACH_LIMIT);
    }

    public static EnemyLook lookFor(BodyArchetype archetype) {
        return switch (archetype) {
            case CIRCLE -> EnemyLook.CIRCLE;
            case GHOST -> EnemyLook.GHOST;
            case SQUARE -> EnemyLook.SQUARE;
            case TRIANGLE -> EnemyLook.TRIANGLE;
            case WARDEN -> EnemyLook.WARDEN;
            case WARDEN_EGG -> EnemyLook.WARDEN_EGG;
            case MENDER -> EnemyLook.MENDER;
            case JUGGERNAUT -> EnemyLook.JUGGERNAUT;
            case MITE -> EnemyLook.MITE;
            case COURIER -> EnemyLook.COURIER;
            case SKIRMISHER -> EnemyLook.SKIRMISHER;
            case SALAMANDER -> EnemyLook.SALAMANDER;
            case YETI -> EnemyLook.YETI;
            case MAGMA -> EnemyLook.MAGMA;
            case GOLEM -> EnemyLook.GOLEM;
            case RELAY -> EnemyLook.RELAY;
            case TEMPLAR -> EnemyLook.TEMPLAR;
            case REAVER -> EnemyLook.REAVER;
            case COLOSSUS -> EnemyLook.COLOSSUS;
            case MOLTEN_CORE -> EnemyLook.MOLTEN_CORE;
            case EMBER -> EnemyLook.EMBER;
            case MONOLITH -> EnemyLook.MONOLITH;
            case ECLIPSE -> EnemyLook.ECLIPSE;
            case MIRAGE -> EnemyLook.MIRAGE;
            case MIRROR_IMAGE -> EnemyLook.MIRROR_IMAGE;
            case HERALD -> EnemyLook.HERALD;
            case TALOS -> EnemyLook.TALOS;
            case MINOTAUR -> EnemyLook.MINOTAUR;
            case BRONZE_BULL -> EnemyLook.BRONZE_BULL;
            case GLASS_SENTINEL -> EnemyLook.GLASS_SENTINEL;
            case SANDLING -> EnemyLook.SANDLING;
            case TIMEKEEPER -> EnemyLook.TIMEKEEPER;
            case KEEPER -> EnemyLook.KEEPER;
            case GALE -> EnemyLook.GALE;
            case RAINDROP -> EnemyLook.RAINDROP;
            case RAINCLOUD -> EnemyLook.RAINCLOUD;
            case LIGHTNING -> EnemyLook.LIGHTNING;
            case THUNDER -> EnemyLook.THUNDER;
            case HORNET -> EnemyLook.HORNET;
            case COCOON -> EnemyLook.COCOON;
            case LARVA -> EnemyLook.LARVA;
            case NURSE -> EnemyLook.NURSE;
            case HIVE_GUARD -> EnemyLook.HIVE_GUARD;
            case DRONE -> EnemyLook.DRONE;
        };
    }

    public static RankBadge badgeFor(Rank rank) {
        return switch (rank) {
            case GRUNT -> RankBadge.NONE;
            case SOLDIER -> RankBadge.ONE_CHEVRON;
            case VETERAN -> RankBadge.TWO_CHEVRON;
            case ELITE -> RankBadge.STAR;
            case BOSS -> RankBadge.SKULL;
        };
    }

    /** Every draw of every enemy, each with its place in the board's paint order. */
    public List<PlacedDraw> placed() {
        return this.placed;
    }

    private <T extends BoardDraw> void add(List<T> list, T draw) {
        list.add(draw);
        this.place(draw);
    }

    /** Places {@code draw} at the foot of the enemy being visited. */
    private void place(BoardDraw draw) {
        this.placed.add(PlacedDraw.of(draw, this.foot));
    }

    public List<EnemyDraw> build() {
        return this.draws;
    }

    public List<EnemyOverlayDraw> buildOverlays() {
        List<EnemyOverlayDraw> all = new ArrayList<>(this.overlayDraws.size() + this.badgeDraws.size() + this.markDraws.size());
        all.addAll(this.overlayDraws);
        all.addAll(this.badgeDraws);
        all.addAll(this.markDraws);
        return all;
    }

    /** The rank badges and affix pips alone, for a preview that shows a body and what it is and nothing around it. */
    public List<EnemyOverlayDraw> buildBadgeRows() {
        return this.badgeDraws;
    }

    private Void body(EnemyLook look, DefinedEnemyMob mob, float scale, double facingRadians,
            Optional<SupportAura> supportAura) {
        if (mob.isDead()) {
            this.foot = (float) mob.getY();
            int age = mob.moments().ticksSince(Moment.DEATH, this.gameTime).orElse(0);
            if (age <= fadeDurationTicks(mob.getRank())) {
                float fadeProgress = fadeProgress(mob.getRank(), age);
                this.add(this.draws, new EnemyFadeDraw(look, (float) mob.getX(), (float) mob.getY(), facingRadians, scale, age, fadeProgress));
            }
        } else if (!mob.isInactive()) {
            this.liveBody(look, mob, scale, facingRadians, supportAura);
        }
        return null;
    }

    private static IceLook iceLookOf(IceKind ice) {
        return switch (ice) {
            case FROST -> IceLook.FROST;
            case RUBY -> IceLook.RUBY;
            case SHADE -> IceLook.SHADE;
        };
    }

    private static EnemyTintLook tintOf(IceKind ice) {
        return switch (ice) {
            case FROST -> EnemyTintLook.FREEZE;
            case RUBY -> EnemyTintLook.RUBY_FREEZE;
            case SHADE -> EnemyTintLook.SHADE_FREEZE;
        };
    }

    private static EnemyBurstLook shardsOf(IceKind ice) {
        return switch (ice) {
            case FROST -> EnemyBurstLook.ICE_SHARDS;
            case RUBY -> EnemyBurstLook.RUBY_SHARDS;
            case SHADE -> EnemyBurstLook.SHADE_SHARDS;
        };
    }

    /** Adds what is drawn on a live enemy, back to front; a later layer never hides what an earlier one reports. */
    private void liveBody(EnemyLook look, DefinedEnemyMob mob, float scale, double facingRadians, Optional<SupportAura> supportAura) {
        float x = lerp(mob.getPrevX(), mob.getX(), this.interpolationAlpha);
        float y = lerp(mob.getPrevY(), mob.getY(), this.interpolationAlpha);
        this.foot = y;
        float visibility = 1f - this.cloakProgress(mob);
        Set<EffectKind> active = mob.activeEffectKinds();
        float reach = scale * EnemyLooks.of(look).reach();
        float seed = mob.id() % SEED_WRAP * SEED_SPREAD + 1f;
        float hull = Math.max(scale, reach / HULL_REACH);
        float eggX = hull + Math.min(hull * EGG_WIDTH_SHARE, EGG_MOST_WIDTH) + EGG_MARGIN;
        float eggY = hull + Math.min(hull * EGG_HEIGHT_SHARE, EGG_MOST_HEIGHT) + EGG_MARGIN;
        float iceScale = hull <= ICE_FULL_GROWTH_RADIUS ? hull
                : ICE_FULL_GROWTH_RADIUS + (hull - ICE_FULL_GROWTH_RADIUS) * ICE_LATER_GROWTH;
        EnemyLooks.Form form = EnemyLooks.of(look).form();
        float above = badgeLift(reach + scale * form.rise(), scale);
        float beneath = reach + scale * form.height();
        float ringRadius = scale * SELECTION_RING_SCALE_FRACTION;
        double facing = active.contains(EffectKind.DAZED)
                ? facingRadians + Math.sin(this.animationSeconds * DAZE_SWAY_RATE + seed) * DAZE_SWAY_RADIANS
                : facingRadians;
        float drawScale = mob.getDrawScale();

        if (active.contains(EffectKind.BLEEDING) && (mob.getX() != mob.getPrevX() || mob.getY() != mob.getPrevY())) {
            this.add(this.draws, new EnemyEmissionDraw(EnemyEmissionLook.BLEED, x, y, hull, 1f, seed, this.animationSeconds, visibility));
        }
        this.add(this.draws, new EnemyBodyDraw(look, x, y, facing, drawScale, 1f - visibility));
        if (active.contains(EffectKind.POISON)) {
            this.add(this.overlayDraws, new EnemyTintDraw(look, x, y, facing, drawScale, EnemyTintLook.POISON, 1f, visibility));
            this.emit(EnemyEmissionLook.POISON, x, y, hull, this.fullness(mob, EffectKind.POISON), seed, visibility);
        }
        if (active.contains(EffectKind.CHILL)) {
            float level = this.fullness(mob, EffectKind.CHILL);
            this.add(this.overlayDraws, new EnemyTintDraw(look, x, y, facing, drawScale, EnemyTintLook.CHILL, level, visibility));
            this.emit(EnemyEmissionLook.CHILL, x, y, hull, level, seed, visibility);
        }
        int iceVariant = (int) Math.floorMod(mob.id(), EnemyEffects.iceVariants());
        IceKind ice = mob.lastIce();
        if (active.contains(EffectKind.FREEZE)) {
            this.add(this.overlayDraws, new EnemyTintDraw(look, x, y, facing, drawScale, tintOf(ice), 1f, visibility));
            this.add(this.overlayDraws, new EnemyIceDraw(iceLookOf(ice), x, y, iceScale, iceVariant, seed, this.animationSeconds,
                    visibility));
            above = Math.max(above, EnemyEffects.iceAbove(iceVariant, iceScale));
            beneath = Math.max(beneath, EnemyEffects.iceBeneath(iceVariant, iceScale));
            ringRadius = Math.max(ringRadius, EnemyEffects.iceReach(iceVariant, iceScale) + SELECTION_RING_MARGIN);
        }
        // A burn reveals, so its art never fades with the cloak.
        if (active.contains(EffectKind.BURN)) {
            this.emit(EnemyEmissionLook.BURN, x, y, hull, this.fullness(mob, EffectKind.BURN), seed, 1f);
        }
        if (active.contains(EffectKind.SOULFIRE)) {
            this.emit(EnemyEmissionLook.SOULFIRE, x, y, hull, this.fullness(mob, EffectKind.SOULFIRE), seed, 1f);
        }
        float healing = this.healingAmount(mob);
        if (healing > 0f) {
            this.emit(EnemyEmissionLook.HEAL, x, y, hull, healing, seed, visibility);
        }
        if (active.contains(EffectKind.DAZED)) {
            this.emit(EnemyEmissionLook.DAZE, x, y, hull, 1f, seed, visibility);
        }
        if (active.contains(EffectKind.SHIELD)) {
            this.add(this.overlayDraws, new EnemyEggDraw(x, y, eggX, eggY, this.shieldFlash(mob), seed, this.animationSeconds, visibility));
            above = Math.max(above, eggY);
            beneath = Math.max(beneath, eggY * EGG_BOTTOM_SHARE);
            ringRadius = Math.max(ringRadius, Math.max(eggX, eggY) + SELECTION_RING_MARGIN);
        }
        OptionalInt broken = mob.moments().ticksSince(Moment.SHIELD_BROKEN, this.gameTime);
        if (within(broken, SHIELD_POP_DURATION_TICKS)) {
            this.add(this.overlayDraws, new EnemyBurstDraw(EnemyBurstLook.SHIELD_POP, x, y, eggX, eggY,
                    (float) broken.getAsInt() / SHIELD_POP_DURATION_TICKS, seed, visibility));
        }
        OptionalInt thawed = mob.moments().effectLostWithin(EffectKind.FREEZE, this.gameTime, ICE_SHARDS_DURATION_TICKS);
        if (thawed.isPresent() && !active.contains(EffectKind.FREEZE)) {
            this.add(this.overlayDraws, new EnemyBurstDraw(shardsOf(ice), x, y, eggX, eggY,
                    (float) thawed.getAsInt() / ICE_SHARDS_DURATION_TICKS, seed, visibility));
        }
        this.critSpark(mob, x, y);
        if (active.contains(EffectKind.EXPOSED)) {
            this.place(new CritSparkDraw(MarkerLook.EXPOSED_GLINT, x + scale * GLINT_OFFSET_SHARE,
                    y - scale * GLINT_OFFSET_SHARE, scale * GLINT_SIZE_SHARE, 0f, 0f));
        }
        this.overlays(mob, x, y, ringRadius, supportAura);
        if (active.contains(EffectKind.TOLL)) {
            int stacks = mob.effectStacks(EffectKind.TOLL);
            this.add(this.markDraws, new TollMarkDraw(x, y, ringRadius + TOLL_RING_MARGIN, Math.min(stacks, TOLL_SEGMENTS),
                    stacks >= TOLL_SEGMENTS, visibility));
        }
        if (active.contains(EffectKind.SILENCED)) {
            float top = Math.max(above + RANK_BADGE_GAP + RANK_BADGE_SIZE, ringRadius + TOLL_RING_MARGIN);
            this.add(this.markDraws, new SilenceMarkDraw(x, y - top - SILENCE_MARK_GAP - SILENCE_MARK_SIZE / 2f,
                    SILENCE_MARK_SIZE, visibility));
        }
        this.pulses(mob, x, y, scale);
        this.badge(mob, scale, x, y - above - RANK_BADGE_GAP, visibility);
        this.runes(active, x, y - scale * RUNE_ROW_OFFSET_FRACTION);
        this.missMark(mob, x + scale, y);
        float below = y + beneath;
        boolean dotted = this.dots(active, x, below + DOT_GAP, visibility);
        this.bars(mob, x, dotted ? below + DOT_GAP + DOT_TO_BAR_GAP : below + BAR_GAP, scale, visibility);
    }

    private void emit(EnemyEmissionLook look, float x, float y, float hull, float amount, float seed, float alpha) {
        this.add(this.overlayDraws, new EnemyEmissionDraw(look, x, y, hull, amount, seed, this.animationSeconds, alpha));
    }

    private float fullness(DefinedEnemyMob mob, EffectKind kind) {
        return (float) mob.effectFullness(kind).orElse(0.0);
    }

    /** How strongly plus signs rise, from {@code 0} for none: at the most for a while after health is turned back. */
    private float healingAmount(DefinedEnemyMob mob) {
        if (within(mob.moments().ticksSince(Moment.REWIND, this.gameTime), REWIND_HEAL_DURATION_TICKS)) {
            return 1f;
        }
        return Math.min(1f, mob.healingPerSecond() / MOST_HEALING_PER_SECOND);
    }

    /** The one place that decides which bars an enemy shows and where, at its still scale, so they ignore a pulse. */
    private void bars(DefinedEnemyMob mob, float x, float top, float scale, float visibility) {
        float health = mob.getHealthFraction();
        boolean hurt = health < 1f;
        boolean shielded = mob.hasEffect(EffectKind.SHIELD);
        if (!hurt && !shielded) {
            return;
        }
        EnemyBarsDraw.Bar healthBar = new EnemyBarsDraw.Bar(EnemyBarLook.HEALTH, health);
        List<EnemyBarsDraw.Bar> bars = !shielded ? List.of(healthBar)
                : hurt ? List.of(this.shieldBar(mob), healthBar) : List.of(this.shieldBar(mob));
        this.add(this.markDraws, new EnemyBarsDraw(x, top, Math.max(BAR_MIN_WIDTH, scale * BAR_WIDTH_SCALE_FRACTION),
                visibility, bars));
    }

    /** All its shields on the health bar's scale, so the two compare directly. */
    private EnemyBarsDraw.Bar shieldBar(DefinedEnemyMob mob) {
        float share = mob.shieldGauge().remaining() / mob.getMaxHealthPoints();
        return new EnemyBarsDraw.Bar(EnemyBarLook.SHIELD, Math.clamp(share, SHIELD_BAR_MIN_FILL, 1f));
    }

    private float shieldFlash(DefinedEnemyMob mob) {
        OptionalInt hit = mob.moments().ticksSince(Moment.SHIELD_HIT, this.gameTime);
        return within(hit, SHIELD_FLASH_DURATION_TICKS) ? 1f - (float) hit.getAsInt() / SHIELD_FLASH_DURATION_TICKS : 0f;
    }

    /**
     * The rank badge and the affix pips as one row centred over the body; a hidden enemy shows no affixes. The badge
     * keeps its size on every body, the pips shrink with a small one.
     */
    private void badge(DefinedEnemyMob mob, float scale, float x, float y, float visibility) {
        RankBadge badge = badgeFor(mob.getRank());
        List<CarriedAffix> affixes = mob.isHidden() ? List.of() : mob.definition().affixes();
        float share = Math.clamp(scale / AFFIX_PIP_FULL_BODY_SCALE, AFFIX_PIP_LEAST_SHARE, 1f);
        float pipStep = AFFIX_PIP_STEP * share;
        boolean ranked = badge != RankBadge.NONE;
        float badgeToPips = ranked && !affixes.isEmpty() ? (AFFIX_PIP_STEP + pipStep) / 2f : 0f;
        float width = badgeToPips + Math.max(0, affixes.size() - 1) * pipStep;
        float left = x - width / 2f;
        if (ranked) {
            this.add(this.badgeDraws, new RankBadgeDraw(badge, left, y, RANK_BADGE_SIZE, visibility));
        }
        if (!affixes.isEmpty()) {
            this.add(this.badgeDraws, new AffixPipsDraw(left + badgeToPips, y, AFFIX_PIP_SIZE * share, pipStep, visibility,
                    pipsOf(affixes)));
        }
    }

    private static List<AffixPip> pipsOf(List<CarriedAffix> affixes) {
        List<AffixPip> pips = new ArrayList<>(affixes.size());
        for (CarriedAffix carried : affixes) {
            Optional<AffixTier> tier = carried.tier();
            pips.add(new AffixPip(carried.affix(), tier.isPresent() ? tier.get().number() : 0));
        }
        return pips;
    }

    /** One dot per kind of dot the enemy's effects call for, in a fixed order; whether it drew any. */
    private boolean dots(Set<EffectKind> active, float x, float y, float visibility) {
        if (active.isEmpty()) {
            return false;
        }
        Set<EnemyDotLook> dots = EnumSet.noneOf(EnemyDotLook.class);
        for (EffectKind kind : active) {
            dotFor(kind).ifPresent(dots::add);
        }
        if (dots.isEmpty()) {
            return false;
        }
        this.add(this.markDraws, new EnemyDotsDraw(x, y, visibility, List.copyOf(dots)));
        return true;
    }

    /** The rings around an enemy: its selection and support aura while selected, and always its disruption. */
    private void overlays(DefinedEnemyMob mob, float x, float y, float selectionRadius, Optional<SupportAura> supportAura) {
        // A caster in daylight gives its allies nothing, so it shows no aura either.
        boolean leads = !mob.inDaylight();
        if (this.selected.isPresent() && this.selected.get() == mob) {
            this.add(this.overlayDraws, new EnemyRingDraw(MarkerLook.SELECTION, x, y, selectionRadius, SELECTION_RING_ALPHA));
            supportAura.filter(_ -> leads).ifPresent(aura -> this.add(this.overlayDraws,
                    new EnemyRingDraw(markerLookFor(aura.kind()), x, y, aura.radiusCells() * mob.cellSize(),
                            SUPPORT_AURA_RING_ALPHA)));
        }
        mob.definition().disruption().filter(_ -> leads).ifPresent(aura -> this.add(this.overlayDraws,
                new EnemyRingDraw(MarkerLook.DISRUPTION, x, y, aura.radius(), DISRUPTION_RING_ALPHA)));
    }

    /** A ring wherever the mob just cast an effect or arrived by an ability spawn. */
    private void pulses(DefinedEnemyMob mob, float x, float y, float scale) {
        mob.moments().lastAbilityCast().ifPresent(cast -> {
            int ticksSince = this.gameTime - cast.tick();
            if (ticksSince >= 0 && ticksSince <= EFFECT_PULSE_DURATION_TICKS) {
                float progress = (float) ticksSince / EFFECT_PULSE_DURATION_TICKS;
                // A zero radius would draw an invisible ring.
                float ringRadius = cast.radius() > 0 ? cast.radius() : scale * CAST_PULSE_RADIUS_FRACTION;
                this.add(this.overlayDraws, new EffectPulseDraw(markerLookFor(cast.kind()), x, y, ringRadius, progress));
            }
        });
        OptionalInt spawned = mob.moments().ticksSince(Moment.ABILITY_SPAWN, this.gameTime);
        if (within(spawned, EFFECT_PULSE_DURATION_TICKS)) {
            float progress = (float) spawned.getAsInt() / EFFECT_PULSE_DURATION_TICKS;
            this.add(this.overlayDraws, new EffectPulseDraw(MarkerLook.SPAWN_BURST, x, y, scale * SPAWN_BURST_RADIUS_FRACTION, progress));
        }
    }

    private void critSpark(DefinedEnemyMob mob, float x, float y) {
        OptionalInt crit = mob.moments().ticksSince(Moment.CRITICAL_HIT, this.gameTime);
        if (within(crit, CRIT_SPARK_DURATION_TICKS)) {
            float fadeProgress = (float) crit.getAsInt() / CRIT_SPARK_DURATION_TICKS;
            this.place(new CritSparkDraw(MarkerLook.CRIT_SPARK, x, y, CRIT_SPARK_FIXED_SCALE,
                    sparkRotation(mob.id(), this.gameTime - crit.getAsInt()), fadeProgress));
        }
    }

    /** How a crit's star is turned, from the enemy and the moment alone, so no draw of it can touch a game's results. */
    private static float sparkRotation(long id, int tick) {
        long mixed = (id * 0x9E3779B97F4A7C15L) ^ (tick * 0xC2B2AE3D27D4EB4FL);
        return ((mixed ^ (mixed >>> 29)) & Long.MAX_VALUE) % 628 / 100f;
    }

    /** Beside the body, since the badge and whatever an effect draws fill the space above it. */
    private void missMark(DefinedEnemyMob mob, float rightOfBody, float y) {
        OptionalInt dodged = mob.moments().ticksSince(Moment.DODGE, this.gameTime);
        if (within(dodged, MISS_MARK_DURATION_TICKS)) {
            this.add(this.markDraws, new MissMarkDraw(rightOfBody, y, (float) dodged.getAsInt() / MISS_MARK_DURATION_TICKS));
        }
    }

    /**
     * Whether {@code since} happened no more than {@code ticks} ago. Plain branches, not a lambda per query: a
     * capturing lambda is built even when nothing happened, for every enemy every frame.
     */
    private static boolean within(OptionalInt since, int ticks) {
        return since.isPresent() && since.getAsInt() <= ticks;
    }

    /**
     * 0 (solid) to 1 (cloaked): ramps up after invisibility is gained, holds, and ramps down after
     * it is lost.
     * <p>
     * Clamped at 0 because an ability can apply invisibility after this tick's transitions were
     * observed, leaving the gain unrecorded for one tick; unclamped, that produced an invalid
     * alpha.
     */
    private float cloakProgress(DefinedEnemyMob mob) {
        if (mob.activeEffectKinds().contains(EffectKind.REVEALED)) {
            return 0f;
        }
        if (mob.activeEffectKinds().contains(EffectKind.INVISIBLE)) {
            int ticksSinceGained = mob.moments().ticksSinceEffectGained(EffectKind.INVISIBLE, this.gameTime).orElse(0);
            return Math.min(1f, (float) ticksSinceGained / CLOAK_FADE_DURATION_TICKS);
        }
        OptionalInt lost = mob.moments().effectLostWithin(EffectKind.INVISIBLE, this.gameTime, CLOAK_FADE_DURATION_TICKS - 1);
        return lost.isPresent() ? 1f - (float) lost.getAsInt() / CLOAK_FADE_DURATION_TICKS : 0f;
    }

    /** A rune for each hex on {@code mob}, in a row centred on {@code (x, y)}. */
    private void runes(Set<EffectKind> active, float x, float y) {
        if (active.isEmpty()) {
            return;
        }
        List<HexGlyph> glyphs = active.stream()
                .map(EnemyFrameBuilder::runeFor)
                .flatMap(Optional::stream)
                .toList();
        float left = x - RUNE_SPACING * (glyphs.size() - 1) / 2f;
        for (int i = 0; i < glyphs.size(); i++) {
            this.add(this.markDraws, new HexRuneDraw(glyphs.get(i), left + RUNE_SPACING * i, y, RUNE_FIXED_SCALE,
                    this.animationSeconds));
        }
    }

    /** The rune a hex is drawn as; empty for every other kind. */
    public static Optional<HexGlyph> runeFor(EffectKind kind) {
        return Optional.ofNullable(RUNES.get(kind));
    }

    /** The dot an effect with no picture of its own earns, if it earns one; every kind is decided here. */
    static Optional<EnemyDotLook> dotFor(EffectKind kind) {
        return switch (kind) {
            case VULNERABLE, SUNDERED, CRACKED, SINGED, TARRED,
                 UNRAVELED, IRRADIATED, WITHERED -> Optional.of(EnemyDotLook.DEBUFF);
            case PRIORITY -> Optional.of(EnemyDotLook.SPOTTED);
            case SPRINTING, HASTENED, SPELLPROOF, UNYIELDING, RESOLVE -> Optional.of(EnemyDotLook.BUFF);
            // Drawn on the enemy.
            case BURN, SOULFIRE, POISON, BLEEDING, HEAL, SHIELD, CHILL, FREEZE, DAZED, INVISIBLE, TOLL,
                 SILENCED, EXPOSED -> Optional.empty();
            // A rune.
            case DOOM, BLIGHT, BACKLASH -> Optional.empty();
            // The Info pane's, or the field on the ground says it.
            case SCORCHED, SICKENED, REVEALED, ANCHORED, DRAGGED, DEAD_ZONE -> Optional.empty();
        };
    }

    static int fadeDurationTicks(Rank rank) {
        return 3 * rank.ordinal() + 6;
    }

    /** {@code 0} at death to {@code 1} when gone. */
    static float fadeProgress(Rank rank, int ticksSinceDeath) {
        int alpha = 255 - (ticksSinceDeath * (255 / (fadeDurationTicks(rank) + 1)));
        return 1f - (Math.clamp(alpha, 0, 255) / 255f);
    }

    /**
     * {@code enemy}'s body as it stands between the last two ticks, for what is drawn over it from elsewhere; a hidden
     * enemy's is fully cloaked, so it gives nothing away.
     */
    public static EnemyBodyDraw bodyOf(EnemyMob enemy, double interpolationAlpha) {
        return enemy.accept(mob -> {
            boolean dead = mob.isDead();
            float x = dead ? (float) mob.getX() : lerp(mob.getPrevX(), mob.getX(), interpolationAlpha);
            float y = dead ? (float) mob.getY() : lerp(mob.getPrevY(), mob.getY(), interpolationAlpha);
            return new EnemyBodyDraw(lookFor(mob.archetype()), x, y, mob.getFacingRadians(), mob.getDrawScale(),
                    mob.isHidden() ? 1f : 0f);
        });
    }

    public Void visitDefined(DefinedEnemyMob mob) {
        return this.body(lookFor(mob.archetype()), mob, mob.getBodyScale(), mob.getFacingRadians(), mob.supportAura());
    }
}
