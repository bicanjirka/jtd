package td.enemy;

public sealed interface EffectTarget permits SelfTarget, RadiusTarget, TwinTarget, MarchTarget {
}
