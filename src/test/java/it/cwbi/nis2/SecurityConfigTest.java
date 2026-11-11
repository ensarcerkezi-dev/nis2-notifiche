package it.cwbi.nis2;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import it.cwbi.nis2.config.AppSecurityProperties;
import it.cwbi.nis2.config.SecurityConfig;
import org.junit.jupiter.api.Test;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.crypto.password.PasswordEncoder;

/** Credenziali: nessuna password predefinita fuori dai profili dimostrativi. */
class SecurityConfigTest {

    private final SecurityConfig config = new SecurityConfig();
    private final PasswordEncoder encoder = config.passwordEncoder();

    @Test
    void withoutConfiguredPasswordsTheApplicationRefusesToStart() {
        assertThatThrownBy(() -> config.users(new AppSecurityProperties(false, "", null), encoder))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("NIS2_OPERATORE_PASSWORD");
        assertThatThrownBy(() -> config.users(new AppSecurityProperties(false, "segreta-1", " "), encoder))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("NIS2_REFERENTE_PASSWORD");
    }

    @Test
    void configuredPasswordsAreStoredOnlyAsBcryptHashes() {
        UserDetailsService users = config.users(new AppSecurityProperties(false, "Op3ratore!x", "{noop}gia-codificata"), encoder);
        UserDetails operatore = users.loadUserByUsername("operatore");
        assertThat(operatore.getPassword()).startsWith("{bcrypt}").doesNotContain("Op3ratore!x");
        assertThat(encoder.matches("Op3ratore!x", operatore.getPassword())).isTrue();
        assertThat(encoder.matches("operatore", operatore.getPassword())).as("la password dimostrativa non vale").isFalse();
        // un valore gia' provvisto di prefisso dell'algoritmo e' usato cosi' com'e'
        assertThat(users.loadUserByUsername("referente").getPassword()).isEqualTo("{noop}gia-codificata");
    }

    @Test
    void demoPasswordsExistOnlyWhenExplicitlyEnabled() {
        UserDetailsService users = config.users(new AppSecurityProperties(true, null, null), encoder);
        assertThat(encoder.matches("referente", users.loadUserByUsername("referente").getPassword())).isTrue();
        assertThat(users.loadUserByUsername("referente").getAuthorities()).extracting(Object::toString)
                .containsExactlyInAnyOrder("ROLE_OPERATORE", "ROLE_REFERENTE");
        assertThat(users.loadUserByUsername("operatore").getAuthorities()).extracting(Object::toString)
                .containsExactly("ROLE_OPERATORE");
    }
}
