package it.cwbi.nis2.dto;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.time.LocalDateTime;
import org.springframework.format.annotation.DateTimeFormat;

/** Registrazione di un evento: dati descrittivi + grandezze per la valutazione di significativita'. */
public class IncidentForm {

    @NotBlank @Size(max = 200)
    private String title;
    @NotBlank @Size(max = 4000)
    private String description;
    @NotBlank
    private String serviceCode;
    @NotNull @DateTimeFormat(pattern = "yyyy-MM-dd'T'HH:mm")
    private LocalDateTime detectedAt;
    @NotNull @DateTimeFormat(pattern = "yyyy-MM-dd'T'HH:mm")
    private LocalDateTime awareAt;
    @Valid @NotNull
    private MetricsForm metrics = new MetricsForm();

    public String getTitle() { return title; }
    public void setTitle(String v) { this.title = v; }
    public String getDescription() { return description; }
    public void setDescription(String v) { this.description = v; }
    public String getServiceCode() { return serviceCode; }
    public void setServiceCode(String v) { this.serviceCode = v; }
    public LocalDateTime getDetectedAt() { return detectedAt; }
    public void setDetectedAt(LocalDateTime v) { this.detectedAt = v; }
    public LocalDateTime getAwareAt() { return awareAt; }
    public void setAwareAt(LocalDateTime v) { this.awareAt = v; }
    public MetricsForm getMetrics() { return metrics; }
    public void setMetrics(MetricsForm v) { this.metrics = v; }
}
