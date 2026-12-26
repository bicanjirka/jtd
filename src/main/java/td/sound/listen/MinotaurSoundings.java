package td.sound.listen;

import td.enemy.ChargeSpeedTrait;
import td.enemy.DefinedEnemyMob;
import td.enemy.MobWallCharge;
import td.enemy.MobWallCharge.Ended;
import td.enemy.MobWallCharge.Run;
import td.sound.scene.Cue;
import td.sound.scene.SoundSource;
import td.util.TickRate;

import java.util.Optional;

/** What only the Minotaur lets be heard: its bellow, how fast it runs at a wall, that its hide broke, and what came of the run. */
final class MinotaurSoundings implements BossReader {

    /** For how long it stumbles as its hide breaks. Its run is unheard meanwhile, so that it is heard to begin anew. */
    private static final int STUMBLE_TICKS = Math.round(TickRate.TICKS_PER_SECOND * 0.4f);
    /** How long before a wall a hide that breaks is not told any more. */
    private static final int IMPACT_TICKS = Math.round(TickRate.TICKS_PER_SECOND * 0.5f);

    @Override
    public void list(DefinedEnemyMob mob, SoundingList heard) {
        Optional<MobWallCharge> charge = mob.appearance().mechanic(MobWallCharge.class);
        if (charge.isEmpty() || mob.isDead()) {
            return;
        }
        SoundSource source = new SoundSource.Enemy(mob.id());
        Optional<Run> run = charge.get().run();
        if (run.isPresent()) {
            listRun(mob, charge.get(), run.get(), source, heard);
        } else if (mob.validTarget() && !mob.inDaylight()) {
            heard.addStanding(Cue.BOSS_MINOTAUR_BELLOW, source, mob.getX());
        }
        if (!charge.get().ended().isEmpty()) {
            Ended last = charge.get().ended().getLast();
            heard.addRecent(last.through() ? Cue.BOSS_MINOTAUR_WALL : Cue.BOSS_MINOTAUR_STOPPED, source, last.tick(), last.at().x());
        }
    }

    /** Nothing of it in a standstill: a loop runs on unheard there and would be ahead, and a hide that broke with it is told after it. */
    private static void listRun(DefinedEnemyMob mob, MobWallCharge charge, Run run, SoundSource source, SoundingList heard) {
        if (mob.appearance().phase().turnShare() < 1f) {
            return;
        }
        boolean bare = charge.hideBroke().isPresent();
        if (bare && !isAtTheWall(mob, charge, run)) {
            heard.addRecent(Cue.BOSS_MINOTAUR_HIDE, source, charge.hideBroke().getAsInt(), mob.getX());
        }
        if (!bare || charge.ran() > STUMBLE_TICKS) {
            heard.addStanding(isAtFullSpeed(mob, charge) ? Cue.BOSS_MINOTAUR_CHARGE : Cue.BOSS_MINOTAUR_GATHERS, source, mob.getX());
        }
    }

    private static boolean isAtFullSpeed(DefinedEnemyMob mob, MobWallCharge charge) {
        Optional<ChargeSpeedTrait> gathers = mob.definition().trait(ChargeSpeedTrait.class);
        return gathers.isEmpty() || gathers.get().isFullAfter(charge.ran());
    }

    /** Whether it is so near that the impact has to be heard alone. */
    private static boolean isAtTheWall(DefinedEnemyMob mob, MobWallCharge charge, Run run) {
        return (1 - charge.share()) * (run.wall() - run.from()) < mob.getSpeed() * IMPACT_TICKS;
    }
}
