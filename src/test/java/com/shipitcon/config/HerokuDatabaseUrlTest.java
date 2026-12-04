package com.shipitcon.config;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.boot.SpringApplication;
import org.springframework.mock.env.MockEnvironment;

import static org.assertj.core.api.Assertions.assertThat;

class HerokuDatabaseUrlTest {

    @org.junit.jupiter.api.Test
    void theConnectionPoolStaysUnderJawsDbsFreeLimit() throws Exception {
        var yaml = new org.springframework.boot.env.YamlPropertySourceLoader()
                .load("app", new org.springframework.core.io.ClassPathResource("application.yml")).get(0);
        assertThat(yaml.getProperty("spring.datasource.hikari.maximum-pool-size").toString()).isEqualTo("${DB_POOL_SIZE:5}");
    }


    @Test
    void aJawsDbUrlBecomesTheDatasource() {
        var ds = HerokuDatabaseUrl.parse("mysql://u1x:p%40ss%3Aword@abc.cbetxkdyhwsb.us-east-1.rds.amazonaws.com:3306/wq9ohb2l?reconnect=true").orElseThrow();
        assertThat(ds.url()).isEqualTo("jdbc:mysql://abc.cbetxkdyhwsb.us-east-1.rds.amazonaws.com:3306/wq9ohb2l?serverTimezone=UTC");
        assertThat(ds.username()).isEqualTo("u1x");
        assertThat(ds.password()).isEqualTo("p@ss:word");
    }

    @Test
    void theDefaultPortIs3306() {
        assertThat(HerokuDatabaseUrl.parse("mysql://u:p@db.example.com/sambos").orElseThrow().url())
                .isEqualTo("jdbc:mysql://db.example.com:3306/sambos?serverTimezone=UTC");
    }

    @ParameterizedTest
    @ValueSource(strings = {"", "   ", "postgres://u:p@host:5432/db", "not a url", "mysql://host-without-user/db", "mysql:///db"})
    void anythingElseIsIgnored(String value) {
        assertThat(HerokuDatabaseUrl.parse(value)).isEmpty();
    }

    @Test
    void anAddOnSetsTheDatasourceWhenThereIsNoDbUrl() {
        MockEnvironment env = new MockEnvironment().withProperty("JAWSDB_URL", "mysql://u:p@host:3306/db");
        new HerokuDatabaseUrl().postProcessEnvironment(env, new SpringApplication());
        assertThat(env.getProperty("spring.datasource.url")).isEqualTo("jdbc:mysql://host:3306/db?serverTimezone=UTC");
        assertThat(env.getProperty("spring.datasource.username")).isEqualTo("u");
        assertThat(env.getProperty("spring.datasource.password")).isEqualTo("p");
    }

    @Test
    void anExplicitDbUrlWins() {
        MockEnvironment env = new MockEnvironment()
                .withProperty("DB_URL", "jdbc:mysql://mine:3306/db")
                .withProperty("JAWSDB_URL", "mysql://u:p@host:3306/db");
        new HerokuDatabaseUrl().postProcessEnvironment(env, new SpringApplication());
        assertThat(env.getProperty("spring.datasource.url")).isNull();
    }

    @Test
    void withNeitherTheAppStaysOnH2() {
        MockEnvironment env = new MockEnvironment();
        new HerokuDatabaseUrl().postProcessEnvironment(env, new SpringApplication());
        assertThat(env.getProperty("spring.datasource.url")).isNull();
    }
}
