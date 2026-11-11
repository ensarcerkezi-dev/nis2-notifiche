package it.cwbi.nis2.config;

import org.springframework.boot.context.properties.ConfigurationProperties;

/**
 * Credenziali degli utenti applicativi.
 *
 * @param demoUsers          abilita le password dimostrative (uguali al nome utente): vero solo nei profili demo, seed e test
 * @param operatorePassword  password dell'utente "operatore" (in chiaro da variabile d'ambiente o gia' cifrata {bcrypt}...)
 * @param referentePassword  password dell'utente "referente"
 */
@ConfigurationProperties(prefix = "app.security")
public record AppSecurityProperties(boolean demoUsers, String operatorePassword, String referentePassword) { }
