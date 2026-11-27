package io.github.javamastery.exercises.concurrency;

import java.util.Map;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;

public class SafePublicationDemo {
    public static void main(String[] args) throws Exception {
        PublishedCourseCatalog catalog = new PublishedCourseCatalog();
        try (var executor = Executors.newSingleThreadExecutor()) {
            executor.submit(() -> catalog.publish(Map.of(1L, "Java 内存模型"))).get(2, TimeUnit.SECONDS);
            var first = catalog.snapshot();
            catalog.publish(Map.of(2L, "Java 安全发布"));
            var current = catalog.snapshot();
            System.out.println("Retained version: " + first.version());
            System.out.println("Retained title: " + first.courses().get(1L));
            System.out.println("Current version: " + current.version());
            System.out.println("Current title: " + current.courses().get(2L));
        }
    }
}
