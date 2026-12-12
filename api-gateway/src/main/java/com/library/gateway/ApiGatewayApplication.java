package com.library.gateway;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

/** scanBasePackages = "com.library" so Spring finds the shared classes (SecurityConfig, filters) too. */
@SpringBootApplication(scanBasePackages = "com.library")
public class ApiGatewayApplication {

    public static void main(String[] args) {
        SpringApplication.run(ApiGatewayApplication.class, args);
    }
}
