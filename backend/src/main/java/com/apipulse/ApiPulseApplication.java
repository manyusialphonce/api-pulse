package com.apipulse;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.scheduling.annotation.EnableScheduling;

@SpringBootApplication
@EnableScheduling
public class ApiPulseApplication {
    public static void main(String[] args) { SpringApplication.run(ApiPulseApplication.class, args); }
}
