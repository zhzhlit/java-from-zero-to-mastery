package io.github.javamastery.exercises.jvm;

import java.lang.management.ManagementFactory;
import java.lang.management.MemoryUsage;
import java.util.Objects;
import java.util.OptionalDouble;

public final class JvmMemoryDiagnostics {
    private JvmMemoryDiagnostics() {
    }

    public static JvmSnapshot capture() {
        var runtime = ManagementFactory.getRuntimeMXBean();
        var memory = ManagementFactory.getMemoryMXBean();
        // Separate bean reads are observations, not a globally atomic snapshot.
        return new JvmSnapshot(ProcessHandle.current().pid(), runtime.getVmName(),
                runtime.getVmVersion(), runtime.getUptime(), Runtime.getRuntime().availableProcessors(),
                memory.getHeapMemoryUsage(), memory.getNonHeapMemoryUsage(),
                ManagementFactory.getGarbageCollectorMXBeans().stream()
                        .map(gc -> new JvmSnapshot.Collector(gc.getName(), gc.getCollectionCount(),
                                gc.getCollectionTime()))
                        .toList());
    }

    public static String describeMemory(MemoryUsage usage) {
        Objects.requireNonNull(usage, "usage");
        return "init=" + memoryValue(usage.getInit()) + ", used=" + usage.getUsed()
                + ", committed=" + usage.getCommitted() + ", max=" + memoryValue(usage.getMax())
                + " (bytes)";
    }

    public static OptionalDouble usedFraction(MemoryUsage usage) {
        Objects.requireNonNull(usage, "usage");
        return usage.getMax() > 0
                ? OptionalDouble.of((double) usage.getUsed() / usage.getMax())
                : OptionalDouble.empty();
    }

    public static String format(JvmSnapshot snapshot) {
        Objects.requireNonNull(snapshot, "snapshot");
        StringBuilder report = new StringBuilder()
                .append("PID: ").append(snapshot.pid()).append('\n')
                .append("VM: ").append(snapshot.vmName()).append(' ').append(snapshot.vmVersion()).append('\n')
                .append("Uptime (ms): ").append(snapshot.uptimeMillis()).append('\n')
                .append("Available processors: ").append(snapshot.processors()).append('\n')
                .append("Heap: ").append(describeMemory(snapshot.heap())).append('\n')
                .append("Non-heap: ").append(describeMemory(snapshot.nonHeap())).append('\n');
        for (var collector : snapshot.collectors()) {
            report.append("GC ").append(collector.name())
                    .append(": count=").append(counterValue(collector.collectionCount()))
                    .append(", time(ms)=").append(counterValue(collector.collectionTimeMillis())).append('\n');
        }
        return report.toString();
    }

    private static String memoryValue(long value) {
        return value == -1 ? "undefined" : Long.toString(value);
    }

    private static String counterValue(long value) {
        return value == -1 ? "unavailable" : Long.toString(value);
    }
}
