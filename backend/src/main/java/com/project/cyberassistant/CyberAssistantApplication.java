package com.project.cyberassistant;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.context.properties.ConfigurationPropertiesScan;
import org.springframework.scheduling.annotation.EnableAsync;

@SpringBootApplication
@EnableAsync
@ConfigurationPropertiesScan
public class CyberAssistantApplication {

    public static void main(String[] args) {
        SpringApplication.run(CyberAssistantApplication.class, args);
    }
}
