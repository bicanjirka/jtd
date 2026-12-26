package td.sound.listen;

import td.enemy.DefinedEnemyMob;
import td.enemy.MobHorde;
import td.enemy.MobMoments.Moment;
import td.sound.scene.Cue;
import td.sound.scene.SoundSource;

import java.util.Optional;
import java.util.OptionalInt;

/** What only the Keeper of Hours lets be heard: its turning back of time and the hordes it lets in. */
final class KeeperSoundings implements BossReader {

    @Override
    public void list(DefinedEnemyMob mob, SoundingList heard) {
        if (mob.isDead()) {
            return;
        }
        SoundSource source = new SoundSource.Enemy(mob.id());
        if (mob.moments().casting().turnsTime()) {
            heard.addStanding(Cue.BOSS_KEEPER_WINDS, source, mob.getX());
        }
        listTurn(mob, source, heard);
        listHorde(mob, source, heard);
    }

    /** Not the turns far back, which are part of its phases: one falls together with its stand, one with the turn of its glass. */
    private static void listTurn(DefinedEnemyMob mob, SoundSource source, SoundingList heard) {
        OptionalInt since = mob.moments().ticksSince(Moment.TURNED_BACK, heard.time());
        if (since.isPresent() && !since.equals(mob.moments().ticksSince(Moment.STOOD, heard.time()))
                && !since.equals(mob.moments().ticksSince(Moment.TURNED_ABOUT, heard.time()))) {
            heard.addRecent(Cue.BOSS_KEEPER_TURNS, source, heard.tickOf(since.getAsInt()), mob.getX());
        }
    }

    /** Where the first of the lanes lets it in: they all pass one crossing. */
    private static void listHorde(DefinedEnemyMob mob, SoundSource source, SoundingList heard) {
        Optional<MobHorde> horde = mob.appearance().mechanic(MobHorde.class);
        if (horde.isPresent() && horde.get().brought() > 0) {
            heard.addRecent(Cue.BOSS_KEEPER_HORDE, source, horde.get().broughtAt(), horde.get().mouths().getFirst().x());
        }
    }
}
