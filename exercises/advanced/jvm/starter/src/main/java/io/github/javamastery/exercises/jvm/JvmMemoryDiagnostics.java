package io.github.javamastery.exercises.jvm;

import java.lang.management.MemoryUsage;
import java.util.OptionalDouble;

public final class JvmMemoryDiagnostics {
    private JvmMemoryDiagnostics() {
    }

    public static JvmSnapshot capture() {
        throw new UnsupportedOperationException("练习：通过 MXBeans 读取自身 JVM，保留不可用指标");
    }

    public static String describeMemory(MemoryUsage usage) {
        throw new UnsupportedOperationException("练习：按字节显示内存，保留 undefined");
    }

    public static OptionalDouble usedFraction(MemoryUsage usage) {
        throw new UnsupportedOperationException("练习：仅在 max 大于零时计算比例");
    }

    public static String format(JvmSnapshot snapshot) {
        throw new UnsupportedOperationException("练习：格式化运行时与 GC 指标，明确单位");
    }
}
