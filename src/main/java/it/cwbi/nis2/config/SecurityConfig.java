package it.cwbi.nis2.config;

import jakarta.servlet.DispatcherType;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.core.annotation.Order;
import org.springframework.security.config.Customizer;
import org.springframework.security.config.annotation.method.configuration.EnableMethodSecurity;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.core.userdetails.User;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.crypto.factory.PasswordEncoderFactories;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.provisioning.InMemoryUserDetailsManager;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.header.writers.ReferrerPolicyHeaderWriter.ReferrerPolicy;

/**
 * Sicurezza dell'applicazione.
 * <p>
 * <b>Segregazione dei compiti</b>: l'OPERATORE registra eventi e compila le bozze; solo il REFERENTE
 * (referente CSIRT, la figura designata dal punto di contatto per le notifiche al CSIRT Italia)
 * classifica, trasmette e ricarica la tassonomia.
 * <p>
 * <b>Due catene di filtri distinte</b>, perche' interfaccia e API hanno modelli di minaccia diversi:
 * <ul>
 *   <li>{@code /api/**}: senza stato, autenticazione HTTP Basic a ogni richiesta, nessun cookie di sessione
 *       accettato. Non essendoci credenziali che il browser invii da solo, la protezione CSRF non serve;</li>
 *   <li>tutto il resto (interfaccia Thymeleaf): sessione con form di login e token CSRF obbligatorio su ogni
 *       richiesta che modifica lo stato, piu' Content-Security-Policy restrittiva.</li>
 * </ul>
 * Nella versione precedente un'unica catena accettava la sessione anche sulle API, dove il CSRF era
 * disattivato: una pagina ostile avrebbe potuto far trasmettere un documento al browser del referente.
 * <p>
 * Gli utenti in memoria sono per la sola dimostrazione: in esercizio si integra l'IdP aziendale.
 */
@Configuration
@EnableMethodSecurity
public class SecurityConfig {

    private static final Logger log = LoggerFactory.getLogger(SecurityConfig.class);

    public static final String ROLE_OPERATORE = "OPERATORE";
    public static final String ROLE_REFERENTE = "REFERENTE";

    /**
     * Solo risorse della stessa origine, senza deroghe: nessuno script e nessuno stile in linea
     * (i template non usano attributi {@code style}; Bootstrap e' servito dall'applicazione come WebJar).
     */
    static final String CONTENT_SECURITY_POLICY = policy("style-src 'self'");

    /**
     * Deroga limitata alla documentazione interattiva delle API: Swagger UI (componente di terze parti)
     * applica stili in linea e senza {@code 'unsafe-inline'} non funziona correttamente. Gli script in linea
     * restano vietati anche qui; in esercizio la documentazione interattiva si disattiva (vedi docs/sicurezza.md).
     */
    static final String SWAGGER_UI_CONTENT_SECURITY_POLICY = policy("style-src 'self' 'unsafe-inline'");

    private static String policy(String styleSrc) {
        return "default-src 'self'; " + styleSrc + "; img-src 'self' data:; object-src 'none'; base-uri 'self'; "
                + "form-action 'self'; frame-ancestors 'none'";
    }

    @Bean
    @Order(1)
    public SecurityFilterChain apiSecurity(HttpSecurity http) throws Exception {
        http
            .securityMatcher("/api/**")
            .authorizeHttpRequests(auth -> auth.anyRequest().hasRole(ROLE_OPERATORE))
            .sessionManagement(session -> session.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
            .httpBasic(Customizer.withDefaults())
            .csrf(csrf -> csrf.disable());
        return http.build();
    }

    @Bean
    @Order(2)
    public SecurityFilterChain uiSecurity(HttpSecurity http) throws Exception {
        http
            .authorizeHttpRequests(auth -> auth
                // la pagina di errore del contenitore deve poter rispondere anche a chi non e' autenticato:
                // altrimenti il 401 delle API verrebbe sostituito da un rinvio alla pagina di login
                .dispatcherTypeMatchers(DispatcherType.ERROR).permitAll()
                .requestMatchers("/css/**", "/webjars/bootstrap/**", "/login", "/error", "/actuator/health").permitAll()
                .anyRequest().hasRole(ROLE_OPERATORE))
            .formLogin(form -> form.loginPage("/login").defaultSuccessUrl("/", true).permitAll())
            .logout(Customizer.withDefaults())
            .headers(headers -> headers
                .addHeaderWriter((request, response) -> response.setHeader("Content-Security-Policy",
                        request.getRequestURI().startsWith(request.getContextPath() + "/swagger-ui/")
                                ? SWAGGER_UI_CONTENT_SECURITY_POLICY : CONTENT_SECURITY_POLICY))
                .referrerPolicy(referrer -> referrer.policy(ReferrerPolicy.SAME_ORIGIN)));
        return http.build();
    }

    @Bean
    public PasswordEncoder passwordEncoder() {
        return PasswordEncoderFactories.createDelegatingPasswordEncoder();
    }

    @Bean
    public UserDetailsService users(AppSecurityProperties properties, PasswordEncoder encoder) {
        if (properties.demoUsers()) {
            log.warn("UTENTI DIMOSTRATIVI ATTIVI (operatore/operatore, referente/referente): "
                    + "configurazione ammessa solo per prove e valutazione, mai in esercizio");
        }
        return new InMemoryUserDetailsManager(
                User.withUsername("operatore").password(password("operatore", properties.operatorePassword(), properties, encoder))
                        .roles(ROLE_OPERATORE).build(),
                User.withUsername("referente").password(password("referente", properties.referentePassword(), properties, encoder))
                        .roles(ROLE_OPERATORE, ROLE_REFERENTE).build());
    }

    /**
     * Password dell'utente: quella configurata (gia' cifrata se inizia con un prefisso {@code {bcrypt}},
     * altrimenti cifrata con BCrypt all'avvio e mai conservata in chiaro); in assenza, la password
     * dimostrativa solo se esplicitamente abilitata, altrimenti l'applicazione non parte.
     */
    private static String password(String username, String configured, AppSecurityProperties properties, PasswordEncoder encoder) {
        if (configured != null && !configured.isBlank()) {
            return configured.startsWith("{") ? configured : encoder.encode(configured);
        }
        if (properties.demoUsers()) {
            return encoder.encode(username);
        }
        throw new IllegalStateException("Password dell'utente '" + username + "' non configurata: impostare la variabile "
                + "d'ambiente NIS2_" + username.toUpperCase() + "_PASSWORD oppure, per una prova, avviare con il profilo "
                + "demo o seed (utenti dimostrativi)");
    }
}
