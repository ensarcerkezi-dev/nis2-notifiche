package it.cwbi.nis2.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.Size;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/** Richiesta di (ri)classificazione: fattispecie IS, valori TC-ACN, note per i valori "other", motivazione. */
public class ClassificationCommand {

    @NotEmpty(message = "selezionare almeno una fattispecie IS")
    private List<String> isCategories = new ArrayList<>();
    private List<String> valueCodes = new ArrayList<>();
    private Map<String, String> notes = new LinkedHashMap<>();
    @NotBlank(message = "la motivazione e' obbligatoria")
    @Size(max = 2000)
    private String reason;

    public ClassificationCommand() { }

    public ClassificationCommand(List<String> isCategories, List<String> valueCodes, Map<String, String> notes, String reason) {
        this.isCategories = new ArrayList<>(isCategories);
        this.valueCodes = new ArrayList<>(valueCodes);
        this.notes = notes == null ? new LinkedHashMap<>() : new LinkedHashMap<>(notes);
        this.reason = reason;
    }

    public List<String> getIsCategories() { return isCategories; }
    public void setIsCategories(List<String> v) { this.isCategories = v; }
    public List<String> getValueCodes() { return valueCodes; }
    public void setValueCodes(List<String> v) { this.valueCodes = v; }
    public Map<String, String> getNotes() { return notes; }
    public void setNotes(Map<String, String> v) { this.notes = v; }
    public String getReason() { return reason; }
    public void setReason(String v) { this.reason = v; }
}
