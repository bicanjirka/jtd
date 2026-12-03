package td.fixtures;

/** A step that may throw anything, as a JUnit invocation's {@code proceed} does, run where only a {@link Runnable} fits. */
interface UncheckedStep<E extends Throwable> {

    void run() throws E;

    /**
     * {@code step} as a {@link Runnable}. Checked exceptions exist only for the compiler, so the cast lets whatever the
     * step throws pass through whatever runs it.
     */
    @SuppressWarnings("unchecked")
    static Runnable unchecked(UncheckedStep<? extends Throwable> step) {
        return ((UncheckedStep<RuntimeException>) step)::run;
    }
}
