package com.shipitcon.config;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.core.userdetails.User;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.crypto.factory.PasswordEncoderFactories;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.oauth2.client.oidc.userinfo.OidcUserService;
import org.springframework.security.oauth2.client.registration.ClientRegistrationRepository;
import org.springframework.security.provisioning.InMemoryUserDetailsManager;
import org.springframework.security.web.SecurityFilterChain;

import java.util.Arrays;
import java.util.List;

/**
 * Everything needs sign-in: the app holds budgets, contracts and phone numbers.
 * <ul>
 * <li><b>Google</b> (when {@code GOOGLE_CLIENT_ID}/{@code GOOGLE_CLIENT_SECRET} are set), for the emails in
 * {@code SHIPITCON_PEOPLE} only.</li>
 * <li><b>Local logins</b> (when {@code LOCAL_USERS} and {@code LOCAL_PASSWORD} are set, which the {@code local}
 * profile does): a username and password each. For running on a laptop, never production.</li>
 * </ul>
 */
@Configuration
@EnableWebSecurity
public class SecurityConfig {

    private static final Logger log = LoggerFactory.getLogger(SecurityConfig.class);

    /** Everything from the app itself; scripts only from /js. */
    static final String CSP = "default-src 'self'; script-src 'self'; style-src 'self' 'unsafe-inline'; "
            + "img-src 'self' data:; form-action 'self' https://accounts.google.com; frame-ancestors 'none'; base-uri 'self'";

    @Bean
    public SecurityFilterChain securityFilterChain(HttpSecurity http, AppProperties properties,
                                                   ObjectProvider<ClientRegistrationRepository> google,
                                                   LocalLogins localLogins) throws Exception {
        http
            .authorizeHttpRequests(auth -> auth
                .requestMatchers("/login", "/css/**", "/js/**", "/favicon.svg", "/error").permitAll()
                .anyRequest().authenticated()
            )
            .logout(logout -> logout.logoutSuccessUrl("/login?logout"))
            .exceptionHandling(e -> e.authenticationEntryPoint(
                    new org.springframework.security.web.authentication.LoginUrlAuthenticationEntryPoint("/login")))
            .headers(headers -> headers
                .contentSecurityPolicy(csp -> csp.policyDirectives(CSP))
                .frameOptions(frame -> frame.deny())
            );

        ClientRegistrationRepository registrations = google.getIfAvailable();
        PeopleAllowList people = new PeopleAllowList(properties.people());
        if (registrations != null) {
            if (people.isEmpty()) {
                log.warn("Google sign-in is on but SHIPITCON_PEOPLE is empty: nobody can sign in");
            }
            http.oauth2Login(oauth -> oauth
                .loginPage("/login")
                .clientRegistrationRepository(registrations)
                .userInfoEndpoint(info -> info.oidcUserService(new AllowListedGoogleUsers(new OidcUserService(), people)))
                .failureUrl("/login?denied")
            );
        }
        if (localLogins.enabled()) {
            http.formLogin(form -> form.loginPage("/login").failureUrl("/login?error").permitAll());
        }
        if (registrations == null && !localLogins.enabled()) {
            log.warn("Neither Google sign-in nor LOCAL_USERS is set: nobody can sign in");
        }
        return http.build();
    }

    @Bean
    public PasswordEncoder passwordEncoder() {
        return PasswordEncoderFactories.createDelegatingPasswordEncoder();
    }

    @Bean
    public LocalLogins localLogins(AppProperties properties) {
        return new LocalLogins(properties.localUsers(), properties.localPassword());
    }

    /** The local logins, if any. A user details service always exists so Spring doesn't invent one with a random password. */
    @Bean
    public UserDetailsService userDetailsService(LocalLogins localLogins, PasswordEncoder encoder) {
        List<UserDetails> users = localLogins.usernames().stream()
                .map(name -> User.withUsername(name).password(encoder.encode(localLogins.password())).roles("ORGANISER").build())
                .toList();
        return new InMemoryUserDetailsManager(users);
    }

    /** Username/password sign-in for running locally: on only with both usernames and a password. */
    public record LocalLogins(String users, String password) {
        public List<String> usernames() {
            if (!enabled()) {
                return List.of();
            }
            return Arrays.stream(users.split(",")).map(String::trim).filter(s -> !s.isEmpty()).toList();
        }

        public boolean enabled() {
            return users != null && !users.isBlank() && password != null && !password.isBlank();
        }
    }
}
