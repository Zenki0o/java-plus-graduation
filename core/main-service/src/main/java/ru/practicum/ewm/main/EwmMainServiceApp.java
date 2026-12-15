package ru.practicum.ewm.main;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.cloud.client.discovery.EnableDiscoveryClient;

@SpringBootApplication
@EnableDiscoveryClient
public class EwmMainServiceApp {
    public static void main(String[] args) {
        SpringApplication.run(EwmMainServiceApp.class, args);
    }
}
