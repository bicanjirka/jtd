package td.fixtures;

import org.junit.jupiter.api.extension.ExtensionContext;
import org.junit.jupiter.api.extension.InvocationInterceptor;
import org.junit.jupiter.api.extension.ReflectiveInvocationContext;
import td.ui.paint.KeptPictures;

import java.lang.reflect.Method;

/**
 * Runs each test inside a still paint of its own {@link KeptPictures}, as a renderer paints: for a test that drives a
 * part of a painter (the ground) without the renderer that opens the paint round it.
 */
public final class KeptPicturesExtension implements InvocationInterceptor {

    @Override
    public void interceptTestMethod(Invocation<Void> invocation, ReflectiveInvocationContext<Method> invocationContext,
                                    ExtensionContext extensionContext) {
        new KeptPictures().paint(UncheckedStep.unchecked(invocation::proceed));
    }
}
