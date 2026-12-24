package td;

import td.enemy.EnemyMob;
import td.save.GameSaveText;
import td.tower.Tower;
import td.tower.upgrade.UpgradeNode;

import java.util.Arrays;
import java.util.List;
import java.util.TreeMap;
import java.util.TreeSet;

/** The board as one line: what two plays that should be one game must agree on, step by step. */
final class HuntDigest {

    private HuntDigest() {
    }

    static String of(GameEngine engine) {
        StringBuilder text = new StringBuilder(200);
        text.append(engine.getGameWorld().economy().state()).append(' ').append(engine.getCurrentWaveIndex()).append(' ')
                .append(engine.round().phase()).append(' ').append(new TreeSet<>(engine.round().leaked()))
                .append(new TreeMap<>(engine.round().bonusesPaid()));
        int hash = 1;
        for (EnemyMob mob : engine.getGameWorld().enemies().getEnemies()) {
            hash = hash * 31 + Arrays.hashCode(new Object[] {HuntPlay.name(mob), mob.damageTaken(), mob.getHealth(), mob.getX(),
                    mob.getY(), mob.fate()});
        }
        text.append(" enemies ").append(engine.getGameWorld().enemies().getEnemies().length).append(':').append(hash);
        hash = 1;
        for (Tower tower : engine.getTowers()) {
            hash = hash * 31 + tower.record().tally().hashCode();
            hash = hash * 31 + tower.upgrades().owned().stream().map(UpgradeNode::id).toList().hashCode();
        }
        text.append(" towers ").append(engine.getTowers().size()).append(':').append(hash);
        text.append(" shots ").append(engine.getGameWorld().projectiles().getProjectiles().size());
        text.append(" zones ").append(engine.getGameWorld().zones().zones().size());
        text.append(" spells ").append(engine.getGameWorld().spells().stock()).append(engine.getGameWorld().spells().slots())
                .append(engine.getGameWorld().spells().moraleMarks().size()).append(engine.getGameWorld().spells().breaches().size());
        if (engine.isWaveReady()) {
            engine.save().ifPresent(save -> text.append(" save ").append(GameSaveText.write(save).hashCode()));
        }
        engine.result().ifPresent(result -> text.append(" result ").append(List.of(result.won(), result.headline(),
                result.towers(), result.mvp(), result.bosses(), result.damage(), result.records()).hashCode()));
        return text.toString();
    }

    /** The first place where the board differs, in words, for a report. */
    static String detail(GameEngine engine) {
        StringBuilder text = new StringBuilder(of(engine)).append('\n');
        for (EnemyMob mob : engine.getGameWorld().enemies().getEnemies()) {
            text.append("  enemy ").append(HuntPlay.name(mob)).append(' ').append(mob.getHealth()).append('/')
                    .append(mob.getMaxHealthPoints()).append(' ').append(mob.getX()).append(',').append(mob.getY()).append(' ')
                    .append(mob.fate()).append(' ').append(mob.inspect().effects()).append('\n');
        }
        for (Tower tower : engine.getTowers()) {
            text.append("  tower ").append(tower.getType()).append(' ').append(tower.getX()).append(',').append(tower.getY())
                    .append(' ').append(tower.record().tally()).append(' ').append(tower.upgrades().owned().stream()
                            .map(UpgradeNode::id).toList()).append(' ').append(tower.liveReadout()).append('\n');
        }
        return text.toString();
    }
}
