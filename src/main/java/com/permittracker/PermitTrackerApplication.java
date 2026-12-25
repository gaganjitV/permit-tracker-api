package com.permittracker;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

/** Starts the program. Run this file, then open http://localhost:8080/swagger-ui.html */
@SpringBootApplication
public class PermitTrackerApplication {

    public static void main(String[] args) {
        SpringApplication.run(PermitTrackerApplication.class, args);
    }
}
