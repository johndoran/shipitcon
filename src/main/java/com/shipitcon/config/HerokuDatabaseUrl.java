package com.shipitcon.config;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.env.EnvironmentPostProcessor;
import org.springframework.core.env.ConfigurableEnvironment;
import org.springframework.core.env.MapPropertySource;

import java.net.URI;
import java.net.URLDecoder;
import java.nio.charset.StandardCharsets;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

/**
 * Moving from H2 to a real database on Heroku is attaching a MySQL add-on: the add-on sets its own
 * config var (a {@code mysql://user:password@host:port/database} URL), and this turns it into the
 * datasource settings. An explicit {@code DB_URL} always wins; with neither, the app stays on H2.
 */
public class HerokuDatabaseUrl implements EnvironmentPostProcessor {

    /** The config vars Heroku's MySQL add-ons set, in the order they're tried. */
    static final List<String> ADD_ON_VARS = List.of("JAWSDB_URL", "JAWSDB_MARIA_URL", "CLEARDB_DATABASE_URL", "DATABASE_URL");

    record Datasource(String url, String username, String password) {
    }

    @Override
    public void postProcessEnvironment(ConfigurableEnvironment env, SpringApplication application) {
        if (hasText(env.getProperty("DB_URL"))) {
            return;
        }
        ADD_ON_VARS.stream()
                .map(env::getProperty)
                .map(HerokuDatabaseUrl::parse)
                .flatMap(Optional::stream)
                .findFirst()
                .ifPresent(ds -> {
                    Map<String, Object> props = new HashMap<>();
                    props.put("spring.datasource.url", ds.url());
                    props.put("spring.datasource.username", ds.username());
                    props.put("spring.datasource.password", ds.password());
                    env.getPropertySources().addFirst(new MapPropertySource("herokuDatabaseUrl", props));
                });
    }

    /** {@code mysql://u:p@host:3306/db?reconnect=true} → JDBC settings; anything else (postgres, junk) → empty. */
    static Optional<Datasource> parse(String value) {
        if (!hasText(value)) {
            return Optional.empty();
        }
        try {
            URI uri = URI.create(value.trim());
            if (!"mysql".equals(uri.getScheme()) || uri.getHost() == null || uri.getRawUserInfo() == null) {
                return Optional.empty();
            }
            String[] userInfo = uri.getRawUserInfo().split(":", 2);
            int port = uri.getPort() == -1 ? 3306 : uri.getPort();
            String url = "jdbc:mysql://" + uri.getHost() + ":" + port + uri.getRawPath() + "?serverTimezone=UTC";
            return Optional.of(new Datasource(url, decode(userInfo[0]), userInfo.length > 1 ? decode(userInfo[1]) : ""));
        } catch (IllegalArgumentException e) {
            return Optional.empty();
        }
    }

    private static String decode(String s) {
        return URLDecoder.decode(s, StandardCharsets.UTF_8);
    }

    private static boolean hasText(String s) {
        return s != null && !s.isBlank();
    }
}
