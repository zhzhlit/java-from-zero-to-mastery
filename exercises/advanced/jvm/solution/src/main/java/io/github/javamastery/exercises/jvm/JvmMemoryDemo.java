package io.github.javamastery.exercises.jvm;

import java.util.concurrent.TimeUnit;

public final class JvmMemoryDemo {
    private JvmMemoryDemo() {
    }

    public static void main(String[] args) throws InterruptedException {
        int holdSeconds = parseHoldSeconds(args);
        System.out.print(JvmMemoryDiagnostics.format(JvmMemoryDiagnostics.capture()));
        if (holdSeconds > 0) {
            System.out.println("Holding for observation (seconds): " + holdSeconds);
            TimeUnit.SECONDS.sleep(holdSeconds);
        }
    }

    static int parseHoldSeconds(String[] args) {
        if (args.length == 0) {
            return 0;
        }
        if (args.length != 2 || !"--hold-seconds".equals(args[0])) {
            throw new IllegalArgumentException("Usage: JvmMemoryDemo [--hold-seconds 1..60]");
        }
        int seconds = Integer.parseInt(args[1]);
        if (seconds < 1 || seconds > 60) {
            throw new IllegalArgumentException("Hold seconds must be between 1 and 60");
        }
        return seconds;
    }
}
