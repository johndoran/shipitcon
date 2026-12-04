package com.shipitcon;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.context.properties.ConfigurationPropertiesScan;

@SpringBootApplication
@ConfigurationPropertiesScan
public class ShipItConApplication {

    public static void main(String[] args) {
        SpringApplication.run(ShipItConApplication.class, args);
    }
}
