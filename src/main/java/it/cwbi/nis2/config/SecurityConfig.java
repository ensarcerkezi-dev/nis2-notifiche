package it.cwbi.nis2.config;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.config.Customizer;
import org.springframework.security.config.annotation.method.configuration.EnableMethodSecurity;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.core.userdetails.User;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.crypto.factory.PasswordEncoderFactories;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.provisioning.InMemoryUserDetailsManager;
import org.springframework.security.web.SecurityFilterChain;

/**
 * Segregazione dei compiti: l'OPERATORE registra eventi e compila le bozze; solo il REFERENTE
 * (punto di contatto CSIRT) trasmette e riclassifica. UI con form login, API REST con HTTP Basic.
 * Gli utenti in memoria sono per la sola dimostrazione: in esercizio si integra l'IdP aziendale.
 */
@Configuration
@EnableMethodSecurity
public class SecurityConfig {

    public static final String ROLE_OPERATORE = "OPERATORE";
    public static final String ROLE_REFERENTE = "REFERENTE";

    @Bean
    public SecurityFilterChain securityFilterChain(HttpSecurity http) throws Exception {
        http
            .authorizeHttpRequests(auth -> auth
                .requestMatchers("/css/**", "/login", "/actuator/health").permitAll()
                .anyRequest().hasRole(ROLE_OPERATORE))
            .formLogin(form -> form.loginPage("/login").defaultSuccessUrl("/", true).permitAll())
            .logout(Customizer.withDefaults())
            .httpBasic(Customizer.withDefaults())
            .csrf(csrf -> csrf.ignoringRequestMatchers("/api/**"));
        return http.build();
    }

    @Bean
    public PasswordEncoder passwordEncoder() {
        return PasswordEncoderFactories.createDelegatingPasswordEncoder();
    }

    @Bean
    public UserDetailsService users(@Value("${app.security.operatore-password}") String operatore,
                                    @Value("${app.security.referente-password}") String referente) {
        return new InMemoryUserDetailsManager(
                User.withUsername("operatore").password(operatore).roles(ROLE_OPERATORE).build(),
                User.withUsername("referente").password(referente).roles(ROLE_OPERATORE, ROLE_REFERENTE).build());
    }
}
