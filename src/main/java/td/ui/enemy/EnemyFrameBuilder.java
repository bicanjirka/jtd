package td.ui.enemy;

import td.effect.EffectKind;
import td.enemy.BodyArchetype;
import td.enemy.DefinedEnemyMob;
import td.enemy.EnemyMob;
import td.enemy.EnemyMobVisitor;
import td.enemy.MobMoments.Moment;
import td.enemy.Rank;
import td.enemy.SupportAura;
import td.path.Path;
import td.path.Vec2;
import td.stat.DisruptionAura;
import td.ui.being.BodyExtent;
import td.ui.render.BoardDraw;
import td.ui.render.BoardReadouts;
import td.ui.render.BodyRow;
import td.ui.render.BossDraw;
import td.ui.render.EnemyBeltDraw;
import td.ui.render.EnemyBodyDraw;
import td.ui.render.EnemyBurstDraw;
import td.ui.render.EnemyDraw;
import td.ui.render.EnemyEggDraw;
import td.ui.render.EnemyFadeDraw;
import td.ui.render.EnemyHeatDraw;
import td.ui.render.EnemyLook;
import td.ui.render.EnemyOverlayDraw;
import td.ui.render.EnemyRimDraw;
import td.ui.render.EnemyRingDraw;
import td.ui.render.MarkerLook;
import td.ui.render.PlacedDraw;
import td.ui.render.RankBadgeDraw;
import td.ui.render.RuneMark;
import td.ui.render.TowerSpriteDraw;
import td.ui.render.Underpasses;
import td.util.ThreadConfined;
import td.util.TickRate;

import java.util.ArrayList;
import java.util.IdentityHashMap;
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

    /**
     * A body reaching further than this share of its scale is treated as larger by what must wrap around it; up to
     * here a square's corners still fit an egg made for its scale.
     */
    private static final float HULL_REACH = 1.41f;
    /** Enemies on one board can have nearby ids; the multiplier spreads their particle timing apart. */
    private static final float SEED_SPREAD = 3.7f;
    private static final int SEED_WRAP = 4096;
    private static final float SUPPORT_AURA_RING_ALPHA = 0.25f;
    private static final float SELECTION_RING_SCALE_FRACTION = 1.6f;
    private static final float SELECTION_RING_ALPHA = 0.9f;
    // Always on and only a few enemies have it, so it can stay faint: it says which towers are being harmed.
    private static final float DISRUPTION_RING_ALPHA = 0.2f;
    /** Under the furthest the body's art or its belt reaches, with room left for a pulsing body. */
    private static final float BAR_GAP = 3f;

    /** Where a crit bursts off a bare body, as a share of its radius. */
    private static final float CRIT_FROM = 0.85f;

    /** Nearer the eye than any effect laid on the body, by too little to come before what stands nearer. */
    private static final float BEFORE_BODY = 0.015f;

    private final List<EnemyDraw> draws = new ArrayList<>();
    private final List<EnemyOverlayDraw> overlayDraws = new ArrayList<>();
    /** Read last, so every enemy's badge, runes, belt and bars stay readable over every enemy's effects. */
    private final List<EnemyOverlayDraw> markDraws = new ArrayList<>();
    /** What waits for the other enemies: how it shows hangs on the room they leave it. */
    private final EnemyCrowdFrameBuilder crowd = new EnemyCrowdFrameBuilder();
    private final List<EnemyOverlayDraw> badgeDraws = new ArrayList<>();
    /** Everything above but what the crowd parts, in the order it was added, each at the row of the enemy it belongs to. */
    private final List<PlacedDraw> placed = new ArrayList<>();
    private final int gameTime;
    private final double interpolationAlpha;
    private final Optional<EnemyMob> selected;
    /** What the selected tower applies: these come forward on every belt. */
    private final Set<EffectKind> focus;
    private final float animationSeconds;
    private final HeatSources heat;
    private final AuraBreaths breaths;
    private final HexMarks hexMarks;
    private final BoardReadouts readouts;
    private final Map<EnemyMob, RuneMark> runes;
    private final BossGround ground;
    private final Underpasses underpasses;
    private final Drenching drenching;
    /** The row the enemy being visited is painted at, with all that belongs to it. */
    private BodyRow row;

    public EnemyFrameBuilder(int gameTime, double interpolationAlpha) {
        this(gameTime, interpolationAlpha, Optional.empty(), Set.of(), 0.0, new HeatSources(), AuraBreaths.none(),
                new HexMarks(), BoardReadouts.ON, Map.of(), BossGround.none(), Underpasses.none(), Drenching.none());
    }

    /**
     * Also rings {@code selected}, the enemy the player is inspecting, brings {@code focus}, what the selected tower
     * applies, forward on every belt, burns each enemy {@code heat} names, lights the allies {@code breaths} names and fades
     * the shield's egg and shows on each health bar what {@code hexMarks} name; emissions run on
     * {@code animationSeconds}; a belt shows as {@code readouts} has it; a rune's count shows over each enemy
     * {@code runes} names. What a boss leaves lies on {@code ground}.
     * An enemy under what stands on the level's place, by {@code underpasses}, is painted under it. Who is wet shows it as
     * {@code drenching} reaches them.
     */
    public EnemyFrameBuilder(int gameTime, double interpolationAlpha, Optional<EnemyMob> selected, Set<EffectKind> focus,
            double animationSeconds, HeatSources heat, AuraBreaths breaths, HexMarks hexMarks, BoardReadouts readouts,
            Map<EnemyMob, RuneMark> runes, BossGround ground, Underpasses underpasses, Drenching drenching) {
        this.gameTime = gameTime;
        this.interpolationAlpha = interpolationAlpha;
        this.selected = selected;
        this.focus = Set.copyOf(focus);
        this.animationSeconds = (float) animationSeconds;
        this.heat = heat;
        this.breaths = breaths;
        this.hexMarks = hexMarks;
        this.readouts = readouts;
        this.runes = runes;
        this.ground = ground;
        this.underpasses = underpasses;
        this.drenching = drenching;
    }

    /**
     * What the Hexers' hexes tell the enemies of a frame, gathered before they are visited: where something drawn over
     * one covers its shield's egg, which fades by the share covered so no lip of it shows from under the cover, and what
     * its Dooms will take of its health, which its health bar shows.
     */
    @ThreadConfined(value = ThreadConfined.Owner.ENCLOSING)
    public static final class HexMarks {

        private final Map<EnemyMob, Float> covered = new IdentityHashMap<>();
        private final Map<EnemyMob, Float> doomed = new IdentityHashMap<>();

        /** {@code enemy}'s egg covered by {@code share}, 0 to 1; of several covers, the fullest counts. */
        public void cover(EnemyMob enemy, float share) {
            if (share > 0f) {
                this.covered.merge(enemy, share, Math::max);
            }
        }

        /** {@code enemy} will lose {@code share} of its full health to a Doom; the Dooms of several Hexers add up. */
        public void doom(EnemyMob enemy, float share) {
            if (share > 0f) {
                this.doomed.merge(enemy, share, Float::sum);
            }
        }
    }

    /**
     * Where fire reaches the enemies of a frame, gathered before they are visited: a stream feeding one, a blast that
     * sets it alight, burning ground under it. Of several on one enemy, the hottest shows.
     */
    @ThreadConfined(value = ThreadConfined.Owner.ENCLOSING)
    public static final class HeatSources {

        /** Burning ground smoulders: the coolest a fire shows. */
        private static final float GROUND_HEAT = 0f;

        private final Map<EnemyMob, Heat> burning = new IdentityHashMap<>();

        /**
         * {@code enemy} in a fire {@code heat} hot (0 just touched, 1 as hot as fire gets) that comes from
         * {@code fromX, fromY}, a soul's fire if {@code soul}, its flames licking round the enemy if {@code licks}.
         */
        public void add(EnemyMob enemy, float heat, float fromX, float fromY, boolean soul, boolean licks) {
            this.burning.merge(enemy, new Heat(heat, Optional.of(new Vec2(fromX, fromY)), soul, licks), Heat::hotter);
        }

        /** {@code enemy} standing on burning ground, the fire rising from under it. */
        public void onBurningGround(EnemyMob enemy) {
            this.burning.merge(enemy, new Heat(GROUND_HEAT, Optional.empty(), false, false), Heat::hotter);
        }

        private Heat of(EnemyMob enemy) {
            return this.burning.get(enemy);
        }
    }

    /**
     * The allies each support aura lights, gathered before the enemies are visited: a breath lights the top of every
     * ally it has swelled past, briefly, and a selected caster's aura lights every ally it covers while it is selected.
     * Of several lights on one ally, the strongest shows.
     */
    @ThreadConfined(value = ThreadConfined.Owner.ENCLOSING)
    public static final class AuraBreaths implements EnemyMobVisitor<Void> {

        private static final float SELECTED_LIGHT = 0.6f;
        /** A breath lights an ally a little before it swells to its reach, and lets it go as it fades. */
        private static final float LIGHT_RISE = 1.25f;

        private final Map<EnemyMob, Lit> lit = new IdentityHashMap<>();
        private final EnemyMob[] enemies;
        private final Optional<EnemyMob> selected;
        private final int gameTime;
        private final double interpolationAlpha;
        private final double seconds;

        private AuraBreaths(EnemyMob[] enemies, Optional<EnemyMob> selected, int gameTime, double interpolationAlpha,
                double seconds) {
            this.enemies = enemies;
            this.selected = selected;
            this.gameTime = gameTime;
            this.interpolationAlpha = interpolationAlpha;
            this.seconds = seconds;
        }

        /** No aura lights anyone. */
        public static AuraBreaths none() {
            return new AuraBreaths(new EnemyMob[0], Optional.empty(), 0, 0.0, 0.0);
        }

        /**
         * What the auras of {@code enemies} light at {@code gameTime} and {@code seconds}, {@code selected}'s steadily; a
         * hidden caster's as faintly as its other signs show.
         */
        public static AuraBreaths of(EnemyMob[] enemies, Optional<EnemyMob> selected, int gameTime,
                double interpolationAlpha, double seconds) {
            AuraBreaths breaths = new AuraBreaths(enemies, selected, gameTime, interpolationAlpha, seconds);
            for (EnemyMob enemy : enemies) {
                enemy.accept(breaths);
            }
            return breaths;
        }

        @Override
        public Void visitDefined(DefinedEnemyMob caster) {
            Optional<SupportAura> aura = caster.definition().supportAura();
            // A caster in daylight gives its allies nothing, so its aura lights no one either.
            if (aura.isEmpty() || caster.isDead() || caster.isInactive() || caster.inDaylight()) {
                return null;
            }
            boolean chosen = this.selected.isPresent() && this.selected.get() == caster;
            float progress = chosen ? 1f : EnemyMomentFrameBuilder.breathProgress(caster.id(), this.seconds);
            if (progress < 0f) {
                return null;
            }
            float light = (chosen ? SELECTED_LIGHT : (float) Math.sin(Math.min(1f, progress * LIGHT_RISE) * Math.PI))
                    * EnemyStatusSpot.signAlpha(1f - EnemyBadgeFrameBuilder.cloakProgress(caster, this.gameTime, this.interpolationAlpha));
            float swell = aura.get().radiusCells() * caster.cellSize() * progress;
            double x = lerp(caster.appearance().prevX(), caster.getX(), this.interpolationAlpha);
            double y = lerp(caster.appearance().prevY(), caster.getY(), this.interpolationAlpha);
            Lit by = new Lit(EffectMarkerLooks.of(aura.get().kind()), light);
            for (EnemyMob ally : this.enemies) {
                if (ally != caster && !ally.isDead() && !ally.isInactive()
                        && Math.hypot(ally.getX() - x, ally.getY() - y) <= swell) {
                    this.lit.merge(ally, by, Lit::stronger);
                }
            }
            return null;
        }

        /** The light on {@code ally}'s {@code body}, as strongly as a sign on it shows ({@code seen}), or {@code null}. */
        private EnemyRimDraw rimOn(EnemyMob ally, EnemyBodyDraw body, float seen) {
            Lit on = this.lit.get(ally);
            return on == null ? null : new EnemyRimDraw(body, on.look(), on.strength() * seen, false);
        }
    }

    /** An aura's light on an ally. */
    private record Lit(MarkerLook look, float strength) {

        Lit stronger(Lit other) {
            return other.strength() > this.strength() ? other : this;
        }
    }

    /** One fire on an enemy, coming {@code from} a point, or from the ground under it wherever it walks. */
    private record Heat(float heat, Optional<Vec2> from, boolean soul, boolean licks) {

        /** The fire that shows of this and {@code other}: the hotter, and of two as hot, the one that licks. */
        Heat hotter(Heat other) {
            return other.heat() > this.heat() || other.heat() == this.heat() && other.licks() && !this.licks() ? other : this;
        }
    }

    private static float lerp(double from, double to, double alpha) {
        return (float) (from + (to - from) * alpha);
    }

    /** Whether something of its own stands before {@code body}, over the shock on it. */
    public static boolean standsOverShock(EnemyBodyDraw body) {
        return BossFrameBuilder.standsOverShock(body.look());
    }

    public static EnemyLook lookFor(BodyArchetype archetype) {
        return EnemyBodyLooks.lookFor(archetype);
    }

    /**
     * Every draw of every enemy, each with its place in the board's paint order; among them the outlines of those that
     * others or {@code towers}, on cells of {@code scale}, hide.
     */
    public List<PlacedDraw> placed(List<TowerSpriteDraw> towers, int scale) {
        List<PlacedDraw> all = new ArrayList<>(this.placed);
        this.crowd.place(towers, scale, all);
        all.replaceAll(draw -> draw.overEdge(scale));
        return all;
    }

    private <T extends BoardDraw> void add(List<T> list, T draw) {
        list.add(draw);
        this.place(draw);
    }

    /** Adds {@code draw} unless a builder had nothing to draw. */
    private <T extends BoardDraw> void addIfAny(List<T> list, T draw) {
        if (draw != null) {
            this.add(list, draw);
        }
    }

    private void addBoss(List<BossDraw> draws) {
        for (BossDraw draw : draws) {
            this.overlayDraws.add(draw);
            this.placed.add(this.row.place(draw, draw.floatsBefore() ? BEFORE_BODY : 0f));
        }
    }

    private void placeIfAny(BoardDraw draw) {
        if (draw != null) {
            this.place(draw);
        }
    }

    /** Places {@code draw} with the enemy being visited. */
    private void place(BoardDraw draw) {
        this.placed.add(this.row.place(draw));
    }

    public List<EnemyDraw> build() {
        return this.draws;
    }

    public List<EnemyOverlayDraw> buildOverlays() {
        List<EnemyOverlayDraw> all = new ArrayList<>(this.overlayDraws);
        all.addAll(this.badgeDraws);
        this.crowd.addUnparted(all);
        all.addAll(this.markDraws);
        return all;
    }

    /** The rank badges and affix pips alone, for a preview that shows a body and what it is and nothing around it. */
    public List<EnemyOverlayDraw> buildBadgeRows() {
        return this.badgeDraws;
    }

    /** A number of {@code mob}'s own, the same for as long as it is on the board. */
    private static float seedOf(DefinedEnemyMob mob) {
        return mob.id() % SEED_WRAP * SEED_SPREAD + 1f;
    }

    private Void body(EnemyLook look, DefinedEnemyMob mob, float scale, Optional<SupportAura> supportAura) {
        this.row = rowOf(mob, (float) mob.getX(), (float) mob.getY(), scale, this.underpasses);
        // Its caller's death fells one that still waits too: the player never saw it, so it leaves no corpse.
        if (!mob.hasEntered()) {
            return null;
        }
        if (mob.isDead()) {
            int age = mob.moments().ticksSince(Moment.DEATH, this.gameTime).orElse(0);
            if (SplitBodies.isParting(mob, this.gameTime)) {
                this.parting(look, mob, scale);
                return null;
            }
            if (age <= fadeDurationTicks(mob.getRank()) && !SplitBodies.leavesNoBody(mob)) {
                float fadeProgress = fadeProgress(mob.getRank(), (float) (age + this.interpolationAlpha));
                EnemyBodyDraw corpse = EnemyBodyFrameBuilder.drawn(look, mob, (float) mob.getX(), (float) mob.getY(),
                        mob.appearance().headingRadians(), scale, 0f, 1.0);
                this.add(this.draws, new EnemyFadeDraw(corpse, fadeProgress));
            }
            // What it cast as it died is released where it fell, for as long as a release lasts.
            float middle = (float) mob.getY() - scale * EnemyExtents.of(look, EnemyBodyFrameBuilder.rankOf(mob.getRank())).centre();
            this.addIfAny(this.overlayDraws, EnemyMomentFrameBuilder.release(mob, (float) mob.getX(), middle, scale,
                    this.gameTime, this.interpolationAlpha, 1f, seedOf(mob)));
            if (mob.appearance().phase().isFight()) {
                this.addBoss(this.bossOf(mob, look).fallen(this.animationSeconds));
            }
        } else if (mob.appearance().errand().isAway()) {
            if (mob.appearance().phase().isFight()) {
                this.addBoss(this.bossOf(mob, look).away(this.animationSeconds));
            }
        } else if (!BossFrameBuilder.isUnseen(mob, this.gameTime)) {
            this.liveBody(look, mob, scale, supportAura);
        }
        return null;
    }

    /**
     * The row {@code mob} is painted at where it stands at {@code x, y}: under what stands over its road there, unless it
     * is a boss, or in the air as it flies or is carried, which nothing that stands hides.
     */
    private static BodyRow rowOf(DefinedEnemyMob mob, float x, float y, float scale, Underpasses underpasses) {
        float own = PlacedDraw.rowOf(y, scale);
        Path road = mob.appearance().lane().authored();
        boolean shown = mob.getRank() == Rank.BOSS || mob.isCarried() || mob.appearance().tookOffAt().isPresent();
        return shown ? underpasses.before(road, x, y, own) : underpasses.inside(road, x, y, own);
    }

    private BossFrameBuilder bossOf(DefinedEnemyMob mob, EnemyLook look) {
        return new BossFrameBuilder(mob, look, this.gameTime, this.interpolationAlpha, this.ground);
    }

    /** Adds a body that was killed and still stands as it breaks apart. */
    private void parting(EnemyLook look, DefinedEnemyMob mob, float scale) {
        float x = (float) mob.getX() + BossFrameBuilder.shake(mob, scale, this.animationSeconds);
        float y = (float) mob.getY();
        EnemyStatusSpot at = EnemyStatusSpot.of(x, y, scale, 1f).seenAt(this.animationSeconds, 1f);
        BossFrameBuilder boss = this.bossOf(mob, look);
        this.addBoss(boss.under(at, y));
        this.add(this.draws, EnemyBodyFrameBuilder.drawn(look, mob, x, y, mob.appearance().headingRadians(), scale, 0f, 1.0));
        this.addBoss(boss.before(at, y));
    }

    /** Adds what is drawn on a live enemy, back to front; a later layer never hides what an earlier one reports. */
    private void liveBody(EnemyLook look, DefinedEnemyMob mob, float scale, Optional<SupportAura> supportAura) {
        float x = lerp(mob.appearance().prevX(), mob.getX(), this.interpolationAlpha)
                + BossFrameBuilder.shake(mob, scale, this.animationSeconds);
        float y = lerp(mob.appearance().prevY(), mob.getY(), this.interpolationAlpha);
        this.row = rowOf(mob, x, y, scale, this.underpasses);
        Optional<Vec2> flight = BossFrameBuilder.flight(mob, x, y, this.gameTime, (float) this.interpolationAlpha);
        if (flight.isPresent()) {
            x += (float) flight.get().x();
            y += (float) flight.get().y();
        }
        float visibility = 1f - EnemyBadgeFrameBuilder.cloakProgress(mob, this.gameTime, this.interpolationAlpha);
        Set<EffectKind> active = mob.appearance().effects();
        BodyExtent extent = EnemyExtents.of(look, EnemyBodyFrameBuilder.rankOf(mob.getRank()));
        float reach = scale * extent.reach();
        // What wraps the body, or bursts from it, is centred on its art, which may stand above its point.
        float middle = y - scale * extent.centre();
        float seed = seedOf(mob);
        float hull = Math.max(scale, reach / HULL_REACH);
        EnemyStatusSpot at = EnemyStatusSpot.of(x, middle, hull, seed).seenAt(this.animationSeconds, visibility);
        float eggWidth = EnemyStateFrameBuilder.eggWidth(hull);
        float eggHeight = EnemyStateFrameBuilder.eggHeight(hull);
        float iceScale = EnemyStateFrameBuilder.iceScale(hull);
        int iceVariant = EnemyStateFrameBuilder.iceVariant(mob);
        float above = EnemyStateFrameBuilder.above(active, EnemyStateFrameBuilder.aboveFire(mob, active,
                scale * extent.signs(), hull), iceVariant, iceScale, eggHeight);
        float beneath = EnemyStateFrameBuilder.beneath(active, scale * extent.beneath(), iceVariant, iceScale, eggHeight);
        float ringRadius = EnemyStateFrameBuilder.ringRadius(active, scale * SELECTION_RING_SCALE_FRACTION, iceVariant,
                iceScale, eggWidth, eggHeight);
        EnemyBodyDraw body = EnemyBodyFrameBuilder.drawn(look, mob, x, y,
                mob.appearance().headingRadians() + EnemyStateFrameBuilder.sway(active, at)
                        + EnemyMomentFrameBuilder.missLean(mob, this.gameTime), scale, 1f - visibility,
                this.interpolationAlpha);

        // Only a boss has anything round it: no other enemy builds the means to ask.
        List<BossDraw> before = List.of();
        float badgeX = x;
        float badgeBottom = y - above;
        if (mob.appearance().phase().isFight()) {
            BossFrameBuilder boss = this.bossOf(mob, look);
            this.addBoss(boss.under(at, y));
            before = boss.before(at, y);
            Vec2 row = boss.badgeRow(body, above);
            badgeX = (float) row.x();
            badgeBottom = (float) row.y();
        }
        float deep = active.contains(EffectKind.WET) ? this.drenching.depth(x, y) : 0f;
        this.addIfAny(this.draws, EnemyRisingFrameBuilder.bleeding(mob, active, at, this.gameTime, this.interpolationAlpha));
        for (int i = 0; i < EnemyHoldFrameBuilder.HOLDS.size(); i++) {
            this.addIfAny(this.overlayDraws, EnemyHoldFrameBuilder.hold(mob, active, EnemyHoldFrameBuilder.HOLDS.get(i), body, at, false,
                    this.held(mob, EnemyHoldFrameBuilder.HOLDS.get(i), body), deep));
        }
        EnemyEggDraw egg = EnemyStateFrameBuilder.egg(mob, active, at, eggWidth, eggHeight, this.gameTime,
                this.interpolationAlpha,
                this.hexMarks.covered.getOrDefault(mob, 0f));
        this.addIfAny(this.overlayDraws, EnemyMomentFrameBuilder.arrival(mob, x, middle, scale, this.gameTime, this.interpolationAlpha));
        this.addIfAny(this.overlayDraws, EnemyStateFrameBuilder.mouth(egg));
        this.add(this.draws, body);
        this.crowd.addBody(body, this.row);
        this.addIfAny(this.overlayDraws, EnemyRimFrameBuilder.rim(mob, active, body, at));
        this.addIfAny(this.overlayDraws, this.breaths.rimOn(mob, body, at.signAlpha()));
        this.addIfAny(this.overlayDraws, this.burning(mob, body));
        this.addIfAny(this.overlayDraws, EnemyStateFrameBuilder.poisoned(mob, active, body, at));
        this.addIfAny(this.overlayDraws, EnemyRisingFrameBuilder.poison(mob, active, at, this.gameTime, this.interpolationAlpha));
        for (int i = 0; i < EnemyHoldFrameBuilder.SOAKS.size(); i++) {
            this.addIfAny(this.overlayDraws, EnemyHoldFrameBuilder.hold(mob, active, EnemyHoldFrameBuilder.SOAKS.get(i), body, at, true,
                    this.held(mob, EnemyHoldFrameBuilder.SOAKS.get(i), body), deep));
        }
        this.addIfAny(this.overlayDraws, EnemyHoldFrameBuilder.chill(mob, active, body, at, this.gameTime, this.interpolationAlpha));
        EnemyBurstDraw thaw = EnemyStateFrameBuilder.thaw(mob, active, at, eggWidth, eggHeight, this.gameTime,
                this.interpolationAlpha);
        this.addIfAny(this.overlayDraws, EnemyStateFrameBuilder.frozen(mob, active, body, at, thaw));
        this.addIfAny(this.overlayDraws, EnemyStateFrameBuilder.ice(mob, active, at, iceVariant, iceScale));
        this.addIfAny(this.overlayDraws, EnemyRisingFrameBuilder.burn(mob, active, at, this.gameTime, this.interpolationAlpha));
        this.addIfAny(this.overlayDraws, EnemyRisingFrameBuilder.soulfire(mob, active, at, this.gameTime, this.interpolationAlpha));
        this.addIfAny(this.overlayDraws, EnemyRisingFrameBuilder.irradiated(mob, active, at, this.gameTime, this.interpolationAlpha));
        this.addIfAny(this.overlayDraws, EnemyRisingFrameBuilder.healing(mob, at, this.gameTime, this.interpolationAlpha));
        this.addIfAny(this.overlayDraws, EnemyRisingFrameBuilder.daze(mob, active, at, this.held(mob, EffectKind.DAZED, body), this.gameTime,
                this.interpolationAlpha));
        this.addIfAny(this.overlayDraws, egg);
        this.addBoss(before);
        this.addIfAny(this.overlayDraws, EnemyStateFrameBuilder.shieldBreak(mob, at, eggWidth, eggHeight, this.gameTime,
                this.interpolationAlpha));
        this.addIfAny(this.overlayDraws, thaw);
        this.addIfAny(this.overlayDraws, EnemyStateFrameBuilder.tollRipple(mob, at, y, this.gameTime,
                this.interpolationAlpha));
        this.placeIfAny(EnemyMomentFrameBuilder.critSpark(mob, x, middle,
                EnemyStateFrameBuilder.wrapEdge(active, scale * CRIT_FROM, iceScale, egg, eggWidth),
                EnemyStateFrameBuilder.wrapEdge(active, scale * CRIT_FROM, iceScale, egg, eggHeight), this.gameTime,
                this.interpolationAlpha));
        this.overlays(mob, x, y, ringRadius, supportAura, at.signAlpha());
        this.addIfAny(this.markDraws, EnemySignFrameBuilder.silence(mob, active, x, y, above, visibility, this.gameTime, this.interpolationAlpha));
        this.addIfAny(this.markDraws, EnemySignFrameBuilder.rune(mob, this.runes.get(mob), active, x, y, above, visibility));
        this.addIfAny(this.overlayDraws, EnemyMomentFrameBuilder.shoved(mob, x, middle, scale, body.headingRadians(),
                this.gameTime, this.interpolationAlpha));
        this.addIfAny(this.overlayDraws, EnemyMomentFrameBuilder.gather(mob, at, this.gameTime, this.interpolationAlpha));
        this.addIfAny(this.overlayDraws, EnemyMomentFrameBuilder.release(mob, x, middle, scale, this.gameTime, this.interpolationAlpha,
                at.signAlpha(), at.seed()));
        int badged = this.badgeDraws.size();
        RankBadgeDraw badge = EnemyBadgeFrameBuilder.addRow(mob, scale, badgeX,
                badgeBottom - EnemyBadgeFrameBuilder.RANK_BADGE_GAP, visibility, this.badgeDraws);
        this.crowd.addBadge(badge, this.row);
        for (int i = badge != null ? badged + 1 : badged; i < this.badgeDraws.size(); i++) {
            this.place(this.badgeDraws.get(i));
        }
        this.addIfAny(this.markDraws, EnemyMomentFrameBuilder.missMark(mob, x, middle, scale, this.gameTime,
                this.interpolationAlpha));
        boolean inspected = this.selected.isPresent() && this.selected.get() == mob;
        EnemyBeltDraw belt = this.readouts.shows(inspected) ? EnemySignFrameBuilder.belt(mob, active, this.focus,
                inspected, x, y, visibility, this.gameTime, this.interpolationAlpha) : null;
        this.crowd.addBelt(belt, this.row, y - above);
        float below = belt != null ? Math.max(beneath, EnemySignFrameBuilder.beltBottom(mob)) : beneath;
        this.crowd.addBars(EnemyBarsFrameBuilder.bars(mob, x, y + below + BAR_GAP, scale, visibility, this.gameTime, this.interpolationAlpha,
                this.hexMarks.doomed.getOrDefault(mob, 0f)), this.row);
    }

    /** How far what {@code kind} grips {@code mob} with has come over its {@code body}: water with the wave that brings it. */
    private float held(DefinedEnemyMob mob, EffectKind kind, EnemyBodyDraw body) {
        // The water that wets a body is what dazes it too.
        if (kind == EffectKind.WET || kind == EffectKind.DAZED && mob.hasEffect(EffectKind.WET)) {
            return this.drenching.share(body.x(), body.y());
        }
        if (kind == EffectKind.AMBERED) {
            // Imposed by a spell, it is told as gained only once the body has ticked.
            OptionalInt gained = mob.moments().ticksSinceEffectGained(kind, this.gameTime);
            return gained.isPresent() ? SignNews.settled(gained, this.interpolationAlpha) : 0f;
        }
        return 1f;
    }

    /** {@code body} burning in the hottest fire that reaches {@code mob}, or {@code null} when none does. */
    private EnemyHeatDraw burning(EnemyMob mob, EnemyBodyDraw body) {
        Heat fire = this.heat.of(mob);
        if (fire == null) {
            return null;
        }
        float seconds = (this.gameTime + (float) this.interpolationAlpha) / TickRate.TICKS_PER_SECOND;
        // Read without a lambda: the frame build allocates nothing it can help.
        Vec2 from = fire.from().isPresent() ? fire.from().get() : new Vec2(body.x(), body.y() + body.scale());
        return new EnemyHeatDraw(body, fire.heat(), (float) from.x(), (float) from.y(), fire.soul(), fire.licks(), seconds);
    }

    /**
     * The rings around an enemy: its selection, and its support aura and disruption steady while selected; unselected,
     * each aura breathes now and then. An aura shows as strongly as {@code seen}: a hidden caster's as faint as its
     * other signs.
     */
    private void overlays(DefinedEnemyMob mob, float x, float y, float selectionRadius, Optional<SupportAura> aura,
            float seen) {
        // A caster in daylight gives its allies nothing, so it shows no aura either.
        boolean dark = !mob.inDaylight();
        Optional<SupportAura> supportAura = dark ? aura : Optional.empty();
        Optional<DisruptionAura> disruption = dark ? mob.definition().disruption() : Optional.empty();
        if (this.selected.isPresent() && this.selected.get() == mob) {
            this.add(this.overlayDraws, new EnemyRingDraw(MarkerLook.SELECTION, x, y, selectionRadius, SELECTION_RING_ALPHA));
            if (supportAura.isPresent()) {
                this.add(this.overlayDraws, new EnemyRingDraw(EffectMarkerLooks.of(supportAura.get().kind()), x, y,
                        supportAura.get().radiusCells() * mob.cellSize(), SUPPORT_AURA_RING_ALPHA * seen));
            }
            if (disruption.isPresent()) {
                this.add(this.overlayDraws, new EnemyRingDraw(MarkerLook.DISRUPTION, x, y,
                        disruption.get().radiusCells() * mob.cellSize(), DISRUPTION_RING_ALPHA * seen));
            }
            return;
        }
        if (supportAura.isPresent()) {
            this.addIfAny(this.overlayDraws, EnemyMomentFrameBuilder.breath(EffectMarkerLooks.of(supportAura.get().kind()), x, y,
                    supportAura.get().radiusCells() * mob.cellSize(), mob.id(), this.animationSeconds, seen));
        }
        if (disruption.isPresent()) {
            this.addIfAny(this.overlayDraws, EnemyMomentFrameBuilder.breath(MarkerLook.DISRUPTION, x, y,
                    disruption.get().radiusCells() * mob.cellSize(), mob.id(), this.animationSeconds, seen));
        }
    }

    static int fadeDurationTicks(Rank rank) {
        return 3 * rank.ordinal() + 6;
    }

    /** {@code 0} at death to {@code 1} when gone. */
    static float fadeProgress(Rank rank, float ticksSinceDeath) {
        return Math.clamp(ticksSinceDeath / (fadeDurationTicks(rank) + 1), 0f, 1f);
    }

    /**
     * {@code enemy}'s body as it stands between the last two ticks, for what is drawn over it from elsewhere; a hidden
     * enemy's is fully cloaked, so it gives nothing away.
     */
    public static EnemyBodyDraw bodyOf(EnemyMob enemy, double interpolationAlpha) {
        return enemy.accept(mob -> {
            boolean dead = mob.isDead();
            float x = dead ? (float) mob.getX() : lerp(mob.appearance().prevX(), mob.getX(), interpolationAlpha);
            float y = dead ? (float) mob.getY() : lerp(mob.appearance().prevY(), mob.getY(), interpolationAlpha);
            return EnemyBodyFrameBuilder.drawn(lookFor(mob.definition().archetype()), mob, x, y,
                    mob.appearance().headingRadians(), mob.getBodyScale(), mob.isHidden() ? 1f : 0f,
                    dead ? 1.0 : interpolationAlpha);
        });
    }

    /**
     * The row {@code enemy}'s {@code body}, as {@link #bodyOf} gives it, is painted at among what stands on the place,
     * whose {@code underpasses} it may be in: where whatever is drawn on it from elsewhere goes too.
     */
    public static BodyRow rowOf(EnemyMob enemy, EnemyBodyDraw body, Underpasses underpasses) {
        return rowOf(enemy.accept(EnemyMobVisitor.AS_DEFINED), body.x(), body.y(), body.scale(), underpasses);
    }

    public Void visitDefined(DefinedEnemyMob mob) {
        return this.body(lookFor(mob.definition().archetype()), mob, mob.getBodyScale(), mob.definition().supportAura());
    }
}
