package it.cwbi.nis2.service;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.SerializationFeature;
import it.cwbi.nis2.dto.NotificationPayload;
import org.springframework.stereotype.Component;

/** Serializzazione del contenuto compilato (colonna payload). */
@Component
public class PayloadMapper {

    private final ObjectMapper mapper;

    public PayloadMapper(ObjectMapper objectMapper) {
        this.mapper = objectMapper.copy()
                .disable(SerializationFeature.WRITE_DATES_AS_TIMESTAMPS)
                .disable(SerializationFeature.INDENT_OUTPUT);
    }

    public String write(NotificationPayload payload) {
        try {
            return mapper.writeValueAsString(payload);
        } catch (JsonProcessingException e) {
            throw new IllegalStateException(e);
        }
    }

    public NotificationPayload read(String json) {
        try {
            return mapper.readValue(json, NotificationPayload.class);
        } catch (JsonProcessingException e) {
            throw new IllegalStateException(e);
        }
    }

    public NotificationPayload copy(NotificationPayload payload) {
        return read(write(payload));
    }
}
