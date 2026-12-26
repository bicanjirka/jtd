package td.sound.listen;

import td.enemy.DefinedEnemyMob;
import td.enemy.MobCrossingStops;
import td.enemy.MobCrossingStops.Stand;
import td.sound.scene.Cue;
import td.sound.scene.SoundSource;

import java.util.Optional;

/** What only the Iron Colossus lets be heard: the door of its furnace, which opens at each crossing, and the fire behind it. */
final class ColossusSoundings implements BossReader {

    @Override
    public void list(DefinedEnemyMob mob, SoundingList heard) {
        Optional<MobCrossingStops> stops = mob.appearance().mechanic(MobCrossingStops.class);
        if (stops.isEmpty() || mob.isDead()) {
            return;
        }
        SoundSource source = new SoundSource.Enemy(mob.id());
        switch (stops.get().stand()) {
            case Stand.Open(int _, int since) -> {
                heard.addRecent(Cue.BOSS_COLOSSUS_OPENS, source, since, mob.getX());
                heard.addStanding(Cue.BOSS_COLOSSUS_FURNACE, source, mob.getX());
            }
            case Stand.Walking _ -> heard.addRecent(Cue.BOSS_COLOSSUS_SLAMS, source, stops.get().shutAt(), mob.getX());
            // A door that shuts because it is emptied is told by that phase.
            case Stand.Waiting _, Stand.Emptied _, Stand.GaveWay _ -> {
            }
        }
    }
}
