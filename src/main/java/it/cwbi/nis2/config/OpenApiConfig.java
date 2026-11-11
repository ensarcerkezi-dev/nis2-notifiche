package it.cwbi.nis2.config;

import io.swagger.v3.oas.annotations.OpenAPIDefinition;
import io.swagger.v3.oas.annotations.enums.SecuritySchemeType;
import io.swagger.v3.oas.annotations.info.Info;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.security.SecurityScheme;
import org.springframework.context.annotation.Configuration;

/** Descrizione OpenAPI: le API sono senza stato e richiedono HTTP Basic a ogni chiamata. */
@Configuration
@OpenAPIDefinition(
        info = @Info(title = "NIS2 Notifiche - API REST", version = "v1",
                description = "Gestione delle notifiche di incidente significativo al CSIRT Italia (art. 25 D.Lgs. 138/2024). "
                        + "Dati interamente simulati."),
        security = @SecurityRequirement(name = "basicAuth"))
@SecurityScheme(name = "basicAuth", type = SecuritySchemeType.HTTP, scheme = "basic")
public class OpenApiConfig { }
