package com.hospital.gateway;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

/**
 * Single entry point for the React frontend (http://localhost:8080).
 * Routes are defined in config-repo/api-gateway.yml and use "lb://service-name"
 * so Eureka + the load balancer decide where each request goes.
 */
@SpringBootApplication
public class ApiGatewayApplication {
    public static void main(String[] args) {
        SpringApplication.run(ApiGatewayApplication.class, args);
    }
}
