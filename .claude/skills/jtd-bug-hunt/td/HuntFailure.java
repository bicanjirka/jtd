package td;

import java.util.Arrays;
import java.util.stream.Collectors;

/** A rule of the hunt broken in a play, or an exception the game threw in it. */
final class HuntFailure extends RuntimeException {

    private static final long serialVersionUID = 1L;

    private final String kind;

    HuntFailure(String kind, String message) {
        super(kind + ": " + message);
        this.kind = kind;
    }

    HuntFailure(String kind, Throwable cause) {
        super(kind + ": " + cause, cause);
        this.kind = kind;
    }

    /** What tells one defect from another: the rule broken, or where the exception came from. */
    String signature() {
        if (this.getCause() == null) {
            return this.kind;
        }
        Throwable root = this.getCause();
        while (root.getCause() != null) {
            root = root.getCause();
        }
        return this.kind + " " + root.getClass().getSimpleName() + " " + Arrays.stream(root.getStackTrace())
                .filter(frame -> frame.getClassName().startsWith("td.")).limit(2)
                .map(frame -> frame.getClassName().replaceAll(".*\\.", "") + "." + frame.getMethodName())
                .collect(Collectors.joining(" < "));
    }
}
