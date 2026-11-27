package io.github.javamastery.exercises.jvm;

import java.lang.management.MemoryUsage;
import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.Disabled;

import static org.junit.jupiter.api.Assertions.*;

@Disabled("完成 JVM 内存诊断练习后启用")
class JvmMemoryDiagnosticsTest {
    private static final MemoryUsage HEAP = new MemoryUsage(32, 64, 128, 256);
    private static final MemoryUsage NON_HEAP = new MemoryUsage(-1, 16, 32, -1);

    @Test
    void describesBytesWithoutRounding() {
        assertEquals("init=32, used=64, committed=128, max=256 (bytes)",
                JvmMemoryDiagnostics.describeMemory(HEAP));
        assertEquals(0.25, JvmMemoryDiagnostics.usedFraction(HEAP).orElseThrow());
    }

    @Test
    void preservesUndefinedAndZeroLimits() {
        assertEquals("init=undefined, used=16, committed=32, max=undefined (bytes)",
                JvmMemoryDiagnostics.describeMemory(NON_HEAP));
        assertTrue(JvmMemoryDiagnostics.usedFraction(NON_HEAP).isEmpty());
        assertTrue(JvmMemoryDiagnostics.usedFraction(new MemoryUsage(0, 0, 0, 0)).isEmpty());
        assertEquals(0.0, JvmMemoryDiagnostics.usedFraction(new MemoryUsage(0, 0, 0, 8)).orElseThrow());
        assertThrows(NullPointerException.class, () -> JvmMemoryDiagnostics.describeMemory(null));
        assertThrows(NullPointerException.class, () -> JvmMemoryDiagnostics.usedFraction(null));
    }

    @Test
    void distinguishesUnavailableGcCountersFromZero() {
        var missing = new JvmSnapshot.Collector("missing", -1, -1);
        var zero = new JvmSnapshot.Collector("zero", 0, 0);
        String report = JvmMemoryDiagnostics.format(snapshot(List.of(missing, zero)));
        assertTrue(report.contains("GC missing: count=unavailable, time(ms)=unavailable\n"));
        assertTrue(report.contains("GC zero: count=0, time(ms)=0\n"));
    }

    @Test
    void copiesCollectorListAndRetainsMetadata() {
        var input = new ArrayList<>(List.of(new JvmSnapshot.Collector("sample", 2, 3)));
        var snapshot = snapshot(input);
        input.clear();
        assertEquals(1, snapshot.collectors().size());
        assertThrows(UnsupportedOperationException.class, () -> snapshot.collectors().clear());
        assertEquals(7, snapshot.pid());
        assertEquals(123, snapshot.uptimeMillis());
        assertEquals(2, snapshot.processors());
        assertSame(HEAP, snapshot.heap());
        assertSame(NON_HEAP, snapshot.nonHeap());
    }

    @Test
    void rejectsInvalidSnapshotAndCollectorValues() {
        assertThrows(IllegalArgumentException.class,
                () -> new JvmSnapshot(0, "VM", "21", 0, 1, HEAP, NON_HEAP, List.of()));
        assertThrows(IllegalArgumentException.class,
                () -> new JvmSnapshot(1, "VM", "21", -1, 1, HEAP, NON_HEAP, List.of()));
        assertThrows(IllegalArgumentException.class,
                () -> new JvmSnapshot(1, "VM", "21", 0, 0, HEAP, NON_HEAP, List.of()));
        assertThrows(IllegalArgumentException.class,
                () -> new JvmSnapshot(1, " ", "21", 0, 1, HEAP, NON_HEAP, List.of()));
        assertThrows(NullPointerException.class,
                () -> new JvmSnapshot(1, "VM", null, 0, 1, HEAP, NON_HEAP, List.of()));
        assertThrows(NullPointerException.class,
                () -> new JvmSnapshot(1, "VM", "21", 0, 1, null, NON_HEAP, List.of()));
        assertThrows(NullPointerException.class, () -> snapshot(null));
        assertThrows(IllegalArgumentException.class, () -> new JvmSnapshot.Collector("gc", -2, 0));
        assertThrows(IllegalArgumentException.class, () -> new JvmSnapshot.Collector("gc", 0, -2));
        assertThrows(IllegalArgumentException.class, () -> new JvmSnapshot.Collector(" ", 0, 0));
    }

    @Test
    void capturesOnlyPortableLiveInvariants() {
        var snapshot = JvmMemoryDiagnostics.capture();
        assertEquals(ProcessHandle.current().pid(), snapshot.pid());
        assertFalse(snapshot.vmName().isBlank());
        assertFalse(snapshot.vmVersion().isBlank());
        assertTrue(snapshot.uptimeMillis() >= 0);
        assertTrue(snapshot.processors() >= 1);
        for (var memory : List.of(snapshot.heap(), snapshot.nonHeap())) {
            assertTrue(memory.getUsed() >= 0);
            assertTrue(memory.getCommitted() >= memory.getUsed());
            assertTrue(memory.getMax() == -1 || memory.getMax() >= memory.getCommitted());
        }
        for (var gc : snapshot.collectors()) {
            assertTrue(gc.collectionCount() >= -1);
            assertTrue(gc.collectionTimeMillis() >= -1);
        }
    }

    @Test
    void formatsRuntimeAndMemoryWithExplicitUnits() {
        String report = JvmMemoryDiagnostics.format(snapshot(List.of(new JvmSnapshot.Collector("sample", 2, 3))));
        assertEquals("PID: 7\nVM: Test VM 21\nUptime (ms): 123\nAvailable processors: 2\n"
                + "Heap: init=32, used=64, committed=128, max=256 (bytes)\n"
                + "Non-heap: init=undefined, used=16, committed=32, max=undefined (bytes)\n"
                + "GC sample: count=2, time(ms)=3\n", report);
        assertThrows(NullPointerException.class, () -> JvmMemoryDiagnostics.format(null));
    }

    @Test
    void validatesObservationDurationBeforeStarting() {
        assertEquals(0, JvmMemoryDemo.parseHoldSeconds(new String[0]));
        assertEquals(1, JvmMemoryDemo.parseHoldSeconds(new String[]{"--hold-seconds", "1"}));
        assertEquals(60, JvmMemoryDemo.parseHoldSeconds(new String[]{"--hold-seconds", "60"}));
        for (String[] args : List.of(new String[]{"--other", "1"}, new String[]{"--hold-seconds"},
                new String[]{"--hold-seconds", "0"}, new String[]{"--hold-seconds", "-1"},
                new String[]{"--hold-seconds", "61"}, new String[]{"--hold-seconds", "text"},
                new String[]{"--hold-seconds", "1", "extra"})) {
            assertThrows(IllegalArgumentException.class, () -> JvmMemoryDemo.parseHoldSeconds(args));
        }
    }

    private static JvmSnapshot snapshot(List<JvmSnapshot.Collector> collectors) {
        return new JvmSnapshot(7, "Test VM", "21", 123, 2, HEAP, NON_HEAP, collectors);
    }
}
