package td.enemy;

import td.term.TermNumbers;

/** Whom an ability reaches, as its sentence names them. */
final class TargetText {

    private TargetText() {
    }

    /** Them: "itself", "all it called". */
    static String of(EffectTarget target) {
        return switch (target) {
            case SelfTarget _ -> "itself";
            case RadiusTarget radius -> "every other enemy within " + TermNumbers.number(radius.radiusCells()) + " cells";
            case MarchTarget _ -> "itself and all it called";
            case BoardTarget _ -> "every enemy on the board";
            case CalledTarget _ -> "all it called";
            case TwinTarget _ -> "the other half of what it broke off";
            case CallerTarget _ -> "what called it";
        };
    }

    /** What is theirs: "its health", "the health of all it called". */
    static String healthOf(EffectTarget target) {
        return switch (target) {
            case SelfTarget _ -> "its health";
            case MarchTarget _ -> "its health and that of all it called";
            case RadiusTarget _, BoardTarget _, CalledTarget _, TwinTarget _, CallerTarget _ -> "the health of " + of(target);
        };
    }
}
