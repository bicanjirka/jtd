package td;

import java.lang.foreign.Arena;
import java.lang.foreign.FunctionDescriptor;
import java.lang.foreign.Linker;
import java.lang.foreign.MemorySegment;
import java.lang.foreign.SymbolLookup;
import java.lang.foreign.ValueLayout;
import java.lang.invoke.MethodHandle;
import java.lang.invoke.MethodHandleProxies;
import java.lang.invoke.MethodHandles;
import java.util.function.ToIntFunction;

/**
 * Windows' power throttling ("efficiency mode") of this process. The system puts it on a program and whatever that
 * starts while the rest of the PC runs at full speed, so a tool may read several times slow in one shell only.
 */
final class PowerThrottling {

    /** The handle by which a process names itself. */
    private static final MemorySegment THIS_PROCESS = MemorySegment.ofAddress(-1);
    /** {@code ProcessPowerThrottling} of {@code PROCESS_INFORMATION_CLASS}. */
    private static final int POWER_THROTTLING = 4;
    private static final int VERSION = 1;
    private static final int EXECUTION_SPEED = 1;
    private static final int OFF = 0;

    private PowerThrottling() {
    }

    /** Refuses it for this process from here on; whether the system agreed. Any system but Windows has none to refuse. */
    static boolean refuse() {
        if (!System.getProperty("os.name").startsWith("Windows")) {
            return true;
        }
        try (Arena arena = Arena.ofConfined()) {
            MemorySegment state = arena.allocateFrom(ValueLayout.JAVA_INT, VERSION, EXECUTION_SPEED, OFF);
            return setter((int) state.byteSize()).applyAsInt(state) != 0;
        }
    }

    /** {@code SetProcessInformation} of this process's power throttling, from a state of {@code size} bytes. */
    @SuppressWarnings("unchecked")
    private static ToIntFunction<MemorySegment> setter(int size) {
        MethodHandle set = Linker.nativeLinker().downcallHandle(
                SymbolLookup.libraryLookup("kernel32", Arena.global()).find("SetProcessInformation").orElseThrow(),
                FunctionDescriptor.of(ValueLayout.JAVA_INT, ValueLayout.ADDRESS, ValueLayout.JAVA_INT, ValueLayout.ADDRESS,
                        ValueLayout.JAVA_INT));
        MethodHandle ofThisProcess = MethodHandles.insertArguments(set, 0, THIS_PROCESS, POWER_THROTTLING);
        return MethodHandleProxies.asInterfaceInstance(ToIntFunction.class,
                MethodHandles.insertArguments(ofThisProcess, 1, size));
    }
}
