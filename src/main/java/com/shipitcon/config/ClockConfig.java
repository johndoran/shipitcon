package com.shipitcon.config;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.time.Clock;
import java.time.ZoneId;

/** "Today" is Dublin's today. Tests replace this bean to stand on a fixed day. */
@Configuration
public class ClockConfig {

    public static final ZoneId DUBLIN = ZoneId.of("Europe/Dublin");

    @Bean
    public Clock clock() {
        return Clock.system(DUBLIN);
    }
}
