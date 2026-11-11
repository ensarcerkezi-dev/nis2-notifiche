package it.cwbi.nis2;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.context.properties.ConfigurationPropertiesScan;

@SpringBootApplication
@ConfigurationPropertiesScan
public class Nis2NotificheApplication {
    public static void main(String[] args) {
        java.util.Locale.setDefault(java.util.Locale.ITALIAN); // messaggi di validazione in italiano
        SpringApplication.run(Nis2NotificheApplication.class, args);
    }
}
