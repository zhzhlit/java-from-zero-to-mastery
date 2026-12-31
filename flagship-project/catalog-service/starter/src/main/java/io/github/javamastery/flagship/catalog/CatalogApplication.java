package io.github.javamastery.flagship.catalog;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

@SpringBootApplication
public class CatalogApplication {
    public static void main(String[] args) {
        if (args.length > 0 && CatalogSnapshotCheck.COMMAND.equals(args[0])) {
            System.exit(CatalogSnapshotCheck.run(args, System.out, System.err));
        } else {
            SpringApplication.run(CatalogApplication.class, args);
        }
    }
}
