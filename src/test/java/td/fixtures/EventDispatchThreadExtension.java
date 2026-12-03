package td.fixtures;

import org.junit.jupiter.api.extension.ExtensionContext;
import org.junit.jupiter.api.extension.InvocationInterceptor;
import org.junit.jupiter.api.extension.ReflectiveInvocationContext;

import javax.swing.SwingUtilities;

import java.lang.reflect.Constructor;
import java.lang.reflect.InvocationTargetException;
import java.lang.reflect.Method;
import java.util.concurrent.atomic.AtomicReference;

/**
 * Builds the test class and runs each test on the EDT, as the game builds and drives Swing. Off it, the work a
 * component posts to the EDT (a caret laying its text out again) races the test's own calls on that component.
 */
public final class EventDispatchThreadExtension implements InvocationInterceptor {

    @Override
    public <T> T interceptTestClassConstructor(Invocation<T> invocation,
                                               ReflectiveInvocationContext<Constructor<T>> invocationContext,
                                               ExtensionContext extensionContext) throws Throwable {
        return onEventDispatchThread(invocation);
    }

    @Override
    public void interceptTestMethod(Invocation<Void> invocation, ReflectiveInvocationContext<Method> invocationContext,
                                    ExtensionContext extensionContext) throws Throwable {
        onEventDispatchThread(invocation);
    }

    private static <T> T onEventDispatchThread(Invocation<T> invocation) throws Throwable {
        AtomicReference<T> result = new AtomicReference<>();
        try {
            // invokeAndWait reports what the step throws as the cause of an InvocationTargetException.
            SwingUtilities.invokeAndWait(UncheckedStep.unchecked(() -> result.set(invocation.proceed())));
        } catch (InvocationTargetException failed) {
            throw failed.getCause();
        }
        // What the test left queued runs now, not while the next test runs.
        SwingUtilities.invokeAndWait(() -> { });
        return result.get();
    }
}
