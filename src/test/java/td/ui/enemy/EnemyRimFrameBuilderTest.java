package td.ui.enemy;

import org.junit.jupiter.api.Test;
import td.effect.DamageSink;
import td.effect.Effect;
import td.effect.EffectKind;
import td.effect.EnGardeTemplate;
import td.effect.KneelTemplate;
import td.effect.SealTemplate;
import td.enemy.EnemyMob;
import td.fixtures.EnemyFixtures;
import td.ui.render.EnemyRimDraw;
import td.ui.render.MarkerLook;

import java.util.List;
import java.util.Map;
import java.util.function.Supplier;
import java.util.stream.IntStream;

import static org.assertj.core.api.Assertions.assertThat;
import static td.ui.enemy.EnemyFrameBuilds.contextWithStraightPath;
import static td.ui.enemy.EnemyFrameBuilds.overlaysOf;

class EnemyRimFrameBuilderTest {

    private static final Map<EffectKind, Supplier<Effect>> BOONS = Map.of(
            EffectKind.SEALED, () -> new SealTemplate(100).toEffect(DamageSink.none()),
            EffectKind.KNEELING, () -> new KneelTemplate(100).toEffect(DamageSink.none()),
            EffectKind.UNYIELDING, () -> Effect.unyielding(100, DamageSink.none()),
            EffectKind.EN_GARDE, () -> new EnGardeTemplate().toEffect(DamageSink.none()),
            EffectKind.HASTENED, () -> Effect.hastened(100, DamageSink.none()),
            EffectKind.SPELLPROOF, () -> Effect.spellproof(1),
            EffectKind.RESOLVE, () -> Effect.resolve(1, 100, DamageSink.none()),
            EffectKind.SPRINTING, () -> Effect.sprinting(100, DamageSink.none()));

    /** The rims an enemy wears holding {@code held}, applied weakest first. */
    private static List<MarkerLook> rimsHolding(List<EffectKind> held) {
        EnemyMob enemy = EnemyFixtures.plainMob(contextWithStraightPath(), 50000, 3);
        held.reversed().forEach(kind -> enemy.applyEffect(BOONS.get(kind).get()));
        enemy.doTick(0);
        return overlaysOf(enemy, 0).stream().filter(EnemyRimDraw.class::isInstance)
                .map(draw -> ((EnemyRimDraw) draw).boon()).toList();
    }

    @Test
    void onlyTheStrongestBoonWearsTheRim() {
        List<EffectKind> boons = EnemyRimFrameBuilder.BOONS_STRONGEST_FIRST;

        List<List<MarkerLook>> worn = IntStream.range(0, boons.size())
                .mapToObj(strongest -> rimsHolding(boons.subList(strongest, boons.size()))).toList();

        assertThat(worn).isEqualTo(boons.stream().map(boon -> List.of(EnemyFrameBuilder.markerLookFor(boon))).toList());
    }
}
