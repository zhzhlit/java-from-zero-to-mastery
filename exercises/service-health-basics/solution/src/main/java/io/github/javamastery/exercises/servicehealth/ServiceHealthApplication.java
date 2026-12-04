package io.github.javamastery.exercises.servicehealth;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.context.properties.ConfigurationPropertiesScan;

@SpringBootApplication
@ConfigurationPropertiesScan
public class ServiceHealthApplication {
    public static void main(String[] args) {
        SpringApplication.run(ServiceHealthApplication.class, args);
    }
}
