package td.dev;

import td.dev.WaveSheet.Dealt;
import td.save.GameSave;
import td.save.TowerSave;
import td.tower.BuiltTowers;
import td.tower.Tower;
import td.tower.TowerFactory;

import java.util.Arrays;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;

/**
 * What each type of tower dealt in the round out: what its towers dealt by now less what they had as the round was sent.
 * Both are kept anyway, so nothing is measured for it.
 */
public final class RoundDamage {

    private RoundDamage() {
    }

    /**
     * Every type that stands or dealt any, in the shop's order, so a row keeps its place whoever leads.
     *
     * @param sent the game as the round was sent
     */
    public static List<Dealt> since(GameSave sent, BuiltTowers now) {
        Map<TowerFactory.Type, Long> dealt = new EnumMap<>(TowerFactory.Type.class);
        now.standing().forEach(tower -> dealt.merge(tower.getType(), tower.getDamageDealt(), Long::sum));
        for (Tower sold : now.gone()) {
            dealt.merge(sold.getType(), sold.getDamageDealt(), Long::sum);
        }
        now.before().byType().forEach((type, total) -> dealt.merge(type, total.damage(), Long::sum));
        sent.sold().byType().forEach((type, total) -> dealt.merge(type, -total.damage(), Long::sum));
        for (TowerSave tower : sent.towers()) {
            dealt.merge(tower.type(), -tower.tally().damageDealt(), Long::sum);
        }
        return Arrays.stream(TowerFactory.Type.values())
                .filter(type -> dealt.getOrDefault(type, 0L) > 0 || now.standing().stream().anyMatch(tower -> tower.getType() == type))
                .map(type -> new Dealt(type, dealt.get(type))).toList();
    }
}
