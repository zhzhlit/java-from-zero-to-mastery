package io.github.javamastery.exercises.jvm;

import java.lang.management.MemoryUsage;
import java.util.List;
import java.util.Objects;

public record JvmSnapshot(long pid, String vmName, String vmVersion, long uptimeMillis,
                          int processors, MemoryUsage heap, MemoryUsage nonHeap,
                          List<Collector> collectors) {
    public JvmSnapshot {
        if (pid <= 0 || uptimeMillis < 0 || processors < 1) {
            throw new IllegalArgumentException("Invalid runtime metadata");
        }
        requireName(vmName);
        requireName(vmVersion);
        Objects.requireNonNull(heap, "heap");
        Objects.requireNonNull(nonHeap, "nonHeap");
        collectors = List.copyOf(collectors);
    }

    public record Collector(String name, long collectionCount, long collectionTimeMillis) {
        public Collector {
            requireName(name);
            if (collectionCount < -1 || collectionTimeMillis < -1) {
                throw new IllegalArgumentException("GC metrics must be nonnegative or -1");
            }
        }
    }

    private static void requireName(String value) {
        if (Objects.requireNonNull(value, "name").isBlank()) {
            throw new IllegalArgumentException("Name must not be blank");
        }
    }
}
