package td.tower.obelisk;

import td.damage.Damage;
import td.damage.DamageUnits;
import td.effect.Effect;
import td.effect.EffectKind;
import td.enemy.EnemyMob;
import td.enemy.EnemyRegistry;
import td.tower.ShotArming;
import td.tower.TowerHits;
import td.tower.TowerSite;
import td.tower.TowerStats;
import td.tower.proc.HitAdjustment;
import td.tower.proc.HitKind;
import td.util.ThreadConfined;
import td.wave.WaveAnnouncer;

import java.util.List;

/**
 * A stone's shadows: where they point by the wave's clock, whom the Sundial's reaches, the hit of the sun's and the
 * moon's on each they pass, the Toll each gives under the one sky, and whom Yesterday puts back. A step of the shadow
 * belongs to the day it turns in, and so does everything it gives, so that each day passes every bearing exactly once
 * whichever way it turns.
 */
@ThreadConfined(value = ThreadConfined.Owner.GAME_LOOP)
final class ShadowCaster {

    private final TowerSite site;
    private final EnemyRegistry enemies;
    private final WaveAnnouncer waves;
    private final StoneSky sky;
    private final ShotArming arming;
    private final TowerHits hits;
    /** Where the shadow struck a moment ago: fight state, which {@link #endFight()} replaces. */
    private ShadowStrikes strikes = new ShadowStrikes();

    ShadowCaster(TowerSite site, EnemyRegistry enemies, WaveAnnouncer waves, StoneSky sky, ShotArming arming,
                 TowerHits hits) {
        this.site = site;
        this.enemies = enemies;
        this.waves = waves;
        this.sky = sky;
        this.arming = arming;
        this.hits = hits;
    }

    /** Refills {@code under} with everyone {@code sundial}'s shadow reaches, hidden ones included; nobody without it. */
    void gather(SundialSpec sundial, List<EnemyMob> under) {
        under.clear();
        if (!sundial.isActive()) {
            return;
        }
        float reach = sundial.reachCells() * this.site.cellPixels();
        float reach2 = reach * reach;
        double x = this.site.centerX();
        double y = this.site.centerY();
        for (EnemyMob enemy : this.enemies.getEnemies()) {
            double dx = enemy.getX() - x;
            double dy = enemy.getY() - y;
            if (dx * dx + dy * dy < reach2 && enemy.validTarget()) {
                under.add(enemy);
            }
        }
    }

    /**
     * The shadow's step that ends {@code tick} ticks into the wave: it turns by the {@link SunClock}, whatever the
     * stone's attack speed, and every enemy in {@code under} whose bearing it swept takes a hit no agility dodges and is
     * kept for the board to draw. A moon's shadow, opposite it, does the same. On a day Yesterday turns the stone's sun
     * backward both turn the other way, and the sun's shadow puts back whom it passes.
     */
    void cast(ObeliskSpec spec, List<EnemyMob> under, TowerStats shot, int tick, int gameTime) {
        if (under.isEmpty()) {
            return;
        }
        int stepDay = SunClock.dayOf(tick - 1);
        int dayBegan = gameTime - tick + stepDay * SunClock.DAY_TICKS;
        YesterdaySpec yesterday = spec.yesterday();
        boolean backward = yesterday.runsBackward(stepDay);
        boolean moon = spec.moon().rises();
        int step = SunClock.stepOfDay(tick);
        for (EnemyMob enemy : under) {
            double bearing = this.site.bearingTo(enemy);
            if (SunClock.stepCrossing(bearing, backward) == step && this.shadowHits(enemy, spec.sundial(), shot,
                    gameTime)) {
                if (this.sky.takeSunToll(enemy, dayBegan)) {
                    this.toll(enemy, spec, 1);
                }
                this.arming.report(enemy, HitKind.BEAM, enemy.isDead());
                if (backward) {
                    this.putBack(enemy, yesterday, dayBegan);
                }
            }
            if (moon && SunClock.stepCrossing(bearing + Math.PI, backward) == step
                    && this.shadowHits(enemy, spec.sundial(), shot, gameTime)) {
                if (this.sky.takeMoonToll(enemy, dayBegan)) {
                    this.toll(enemy, spec, enemy.hasEffect(EffectKind.REVEALED) ? spec.moon().revealedToll() : 1);
                }
                this.arming.report(enemy, HitKind.BEAM, enemy.isDead());
            }
        }
    }

    /** A shadow's hit on {@code enemy}, which no agility dodges; whether it landed, kept for the board to draw if so. */
    private boolean shadowHits(EnemyMob enemy, SundialSpec sundial, TowerStats shot, int gameTime) {
        HitAdjustment adjustment = this.arming.adjustment(enemy, HitKind.BEAM, shot);
        Damage hit = Damage.magic(DamageUnits.ofPoints(sundial.damagePoints())).scaledBy(adjustment.damageFactor());
        if (this.hits.land(enemy, hit, shot.attack().asShadow()).dodged()) {
            return false;
        }
        this.strikes.struck(enemy.position(), gameTime);
        return true;
    }

    /**
     * {@code stacks} of Toll from a shadow, up to the Toll the shadow builds; what passes it is counted all the same, so
     * every stack that reaches the enemy counts toward its rune.
     */
    private void toll(EnemyMob enemy, ObeliskSpec spec, int stacks) {
        int given = Math.clamp(spec.sunTollCap() - enemy.effectStacks(EffectKind.TOLL), 0, stacks);
        if (given > 0) {
            this.hits.apply(enemy, _ -> Effect.toll(given).withFadeTicks(spec.fadeTicks()));
        }
        if (given < stacks) {
            enemy.raiseTally(EffectKind.TOLL, stacks - given);
        }
    }

    /**
     * Yesterday: {@code enemy} is put back by the Toll it carries, once on the backward day that began on game tick
     * {@code dayBegan} however many stones' shadows pass it; never one that others do not sway.
     */
    private void putBack(EnemyMob enemy, YesterdaySpec yesterday, int dayBegan) {
        int ticks = yesterday.ticksBackFor(enemy.effectStacks(EffectKind.TOLL));
        if (ticks > 0 && !enemy.isDead() && enemy.getRank().swayedByOthers()
                && this.sky.takeYesterday(enemy, dayBegan)) {
            enemy.setBack(ticks);
        }
    }

    /**
     * The shadow's heading {@code interpolationAlpha} of the way from the tick before {@code gameTime} to it, in
     * radians, on the days {@code yesterday} turns back: the heading that decides hits at {@code gameTime}.
     */
    double headingAt(YesterdaySpec yesterday, int gameTime, double interpolationAlpha) {
        return SunClock.radiansAt(this.waves.tickOfWave(gameTime) - 1 + interpolationAlpha,
                this.runsBackward(yesterday, gameTime, interpolationAlpha));
    }

    /**
     * Whether the shadow turns backward {@code interpolationAlpha} of the way from the tick before {@code gameTime} to
     * it: on a day {@code yesterday} turns back, while a wave is out. Between waves no day runs backward.
     */
    boolean runsBackward(YesterdaySpec yesterday, int gameTime, double interpolationAlpha) {
        double tick = this.waves.tickOfWave(gameTime) - 1 + interpolationAlpha;
        return !this.waves.betweenWaves() && yesterday.runsBackward(SunClock.dayOf((int) Math.floor(tick)));
    }

    /**
     * How many of {@code yesterday}'s notches are full at {@code gameTime}: one filled at every noon, and while no wave
     * is out as many as when one starts.
     */
    int fullNotches(YesterdaySpec yesterday, int gameTime) {
        return this.waves.betweenWaves() ? yesterday.fullAtStart()
                : yesterday.notchesFullOn(SunClock.dayOf(this.waves.tickOfWave(gameTime) - 1));
    }

    /** Lets go of the strikes the board no longer draws. */
    void forgetOld(int gameTime) {
        this.strikes.forgetOld(gameTime);
    }

    /** Where the shadow struck a moment ago. */
    ShadowStrikes strikes() {
        return this.strikes;
    }

    void endFight() {
        this.strikes = new ShadowStrikes();
    }
}
