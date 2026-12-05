package com.shipitcon.team;

import com.shipitcon.config.AppProperties;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;

import java.util.Optional;

/**
 * On a fresh database nobody can sign in, so the first organiser comes from {@code ADMIN_USERNAME} and
 * {@code ADMIN_PASSWORD} (and, optionally, {@code ADMIN_EMAIL}). Only while there are no organisers: once there are, the variables do nothing and can be
 * unset, and changing them never resets anyone's password.
 */
@Component
@Order(0)
public class FirstOrganiser implements ApplicationRunner {

    private static final Logger log = LoggerFactory.getLogger(FirstOrganiser.class);

    private final Team team;
    private final AppProperties properties;

    public FirstOrganiser(Team team, AppProperties properties) {
        this.team = team;
        this.properties = properties;
    }

    @Override
    public void run(ApplicationArguments args) {
        if (!team.isEmpty()) {
            return;
        }
        String username = properties.adminUsername();
        String password = properties.adminPassword();
        if (username == null || username.isBlank() || password == null || password.isBlank()) {
            log.warn("No organisers yet and ADMIN_USERNAME/ADMIN_PASSWORD aren't set: nobody can sign in");
            return;
        }
        Optional<String> problem = team.add(username, username, password, properties.adminEmail());
        problem.ifPresentOrElse(
                p -> log.warn("Couldn't create the first organiser from ADMIN_USERNAME/ADMIN_PASSWORD: {}", p),
                () -> log.info("Created the first organiser, {}", TeamRules.normaliseUsername(username)));
    }
}
