package td.tower.obelisk;

import td.damage.Damage;
import td.damage.DamageUnits;
import td.effect.Effect;
import td.effect.EffectKind;
import td.enemy.EnemyMob;
import td.tower.ShotArming;
import td.tower.TowerHits;
import td.tower.TowerStatPublisher;
import td.tower.TowerStats;
import td.tower.proc.HitAdjustment;
import td.tower.proc.HitKind;
import td.util.ThreadConfined;

/** How an Obelisk's rune lands on one enemy: the strikes its Toll made due, and each strike's effects and damage. */
@ThreadConfined(value = ThreadConfined.Owner.GAME_LOOP)
final class RuneStriker {

    private final TowerStatPublisher published;
    private final ShotArming arming;
    private final TowerHits hits;
    private final StoneSky sky;

    RuneStriker(TowerStatPublisher published, ShotArming arming, TowerHits hits, StoneSky sky) {
        this.published = published;
        this.arming = arming;
        this.hits = hits;
        this.sky = sky;
    }

    /** The strikes due on {@code enemy} that the sky lets this stone's rune answer, each one landing in turn; whether any did. */
    boolean strikeDue(EnemyMob enemy, ObeliskSpec spec) {
        boolean struck = false;
        for (int owed = this.sky.strikesFor(enemy, spec.rune()); owed > 0 && !enemy.isDead(); owed--) {
            this.strike(enemy, spec.strike());
            struck = true;
        }
        return struck;
    }

    /** One strike of the rune on {@code enemy}: what it puts on, then its Shadow damage. It takes no Toll away. */
    void strike(EnemyMob enemy, RuneStrike strike) {
        if (strike.dazeTicks() > 0) {
            this.hits.apply(enemy, sink -> Effect.dazed(strike.dazeTicks(), sink));
        }
        if (strike.agesTicks() > 0) {
            this.hits.apply(enemy, sink -> Effect.aged(strike.agesTicks(), sink));
        }
        if (strike.crackStacks() > 0) {
            this.hits.apply(enemy, sink -> Effect.cracked(strike.crackStacks(), strike.crackTicks(), sink));
            this.hits.apply(enemy, sink -> Effect.shares(EffectKind.SINGED, strike.crackStacks(), strike.crackTicks(),
                    sink));
        }
        if (strike.shadowPoints() > 0f) {
            TowerStats shot = this.published.stats();
            HitAdjustment adjustment = this.arming.adjustment(enemy, HitKind.FIELD, shot);
            Damage hit = Damage.magic(DamageUnits.ofPoints(strike.shadowPoints())).scaledBy(adjustment.damageFactor());
            if (!this.hits.land(enemy, hit, shot.attack().asShadow()).dodged()) {
                this.arming.report(enemy, HitKind.FIELD, enemy.isDead());
            }
        }
    }
}
