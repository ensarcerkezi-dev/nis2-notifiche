package it.cwbi.nis2.service;

import it.cwbi.nis2.dto.NotificationPayload;
import org.springframework.stereotype.Component;
import tools.jackson.databind.SerializationFeature;
import tools.jackson.databind.json.JsonMapper;

/** Serializzazione del contenuto compilato (colonna payload). Date e ore in formato ISO-8601. */
@Component
public class PayloadMapper {

    private final JsonMapper mapper;

    public PayloadMapper(JsonMapper jsonMapper) {
        this.mapper = jsonMapper.rebuild().disable(SerializationFeature.INDENT_OUTPUT).build();
    }

    public String write(NotificationPayload payload) {
        return mapper.writeValueAsString(payload);
    }

    public NotificationPayload read(String json) {
        return mapper.readValue(json, NotificationPayload.class);
    }

    public NotificationPayload copy(NotificationPayload payload) {
        return read(write(payload));
    }
}
