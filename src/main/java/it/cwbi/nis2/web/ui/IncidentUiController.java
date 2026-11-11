package it.cwbi.nis2.web.ui;

import it.cwbi.nis2.domain.DocumentType;
import it.cwbi.nis2.domain.Incident;
import it.cwbi.nis2.domain.IncidentClassification;
import it.cwbi.nis2.domain.IncidentStatus;
import it.cwbi.nis2.domain.NotificationDocument;
import it.cwbi.nis2.dto.ClassificationCommand;
import it.cwbi.nis2.dto.IncidentForm;
import it.cwbi.nis2.dto.MetricsForm;
import it.cwbi.nis2.repository.AuditEventRepository;
import it.cwbi.nis2.service.BusinessRuleException;
import it.cwbi.nis2.service.ClassificationService;
import it.cwbi.nis2.service.DeadlineService;
import it.cwbi.nis2.service.DocumentIncompleteException;
import it.cwbi.nis2.service.DocumentService;
import it.cwbi.nis2.service.IncidentService;
import it.cwbi.nis2.service.SignificanceService;
import it.cwbi.nis2.service.TaxonomyService;
import jakarta.validation.Valid;
import java.security.Principal;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

@Controller
public class IncidentUiController {

    private final IncidentService incidents;
    private final DocumentService documents;
    private final ClassificationService classifications;
    private final SignificanceService significance;
    private final DeadlineService deadlines;
    private final TaxonomyService taxonomy;
    private final AuditEventRepository auditEvents;

    public IncidentUiController(IncidentService incidents, DocumentService documents,
                                ClassificationService classifications, SignificanceService significance,
                                DeadlineService deadlines, TaxonomyService taxonomy, AuditEventRepository auditEvents) {
        this.incidents = incidents;
        this.documents = documents;
        this.classifications = classifications;
        this.significance = significance;
        this.deadlines = deadlines;
        this.taxonomy = taxonomy;
        this.auditEvents = auditEvents;
    }

    public record DashboardRow(Incident incident, List<DeadlineService.DeadlineView> deadlines, boolean progressDue) { }

    @GetMapping("/")
    public String dashboard(Model model) {
        model.addAttribute("rows", incidents.list().stream().map(i -> {
            List<NotificationDocument> docs = documents.ofIncident(i.getId());
            return new DashboardRow(i, deadlines.overview(i, docs), deadlines.progressReportDue(i, docs));
        }).toList());
        return "index";
    }

    @GetMapping("/incidenti/nuovo")
    public String newIncident(Model model) {
        IncidentForm form = new IncidentForm();
        LocalDateTime now = LocalDateTime.now(ZoneId.of("Europe/Rome")).withSecond(0).withNano(0);
        form.setDetectedAt(now);
        form.setAwareAt(now);
        model.addAttribute("form", form);
        model.addAttribute("services", incidents.services());
        return "incidenti/nuovo";
    }

    @PostMapping("/incidenti/nuovo")
    public String register(@Valid @ModelAttribute("form") IncidentForm form, BindingResult binding, Model model,
                           Principal user, RedirectAttributes redirect) {
        if (binding.hasErrors()) {
            model.addAttribute("services", incidents.services());
            return "incidenti/nuovo";
        }
        try {
            Incident incident = incidents.register(form, user.getName());
            redirect.addFlashAttribute("message", incident.isSignificant()
                    ? "Evento " + incident.getCode() + " registrato: INCIDENTE SIGNIFICATIVO, flusso di notifica attivato."
                    : "Evento " + incident.getCode() + " registrato: sotto le soglie, flusso di notifica NON attivato.");
            return "redirect:/incidenti/" + incident.getId();
        } catch (BusinessRuleException e) {
            model.addAttribute("services", incidents.services());
            model.addAttribute("error", e.getMessage());
            return "incidenti/nuovo";
        }
    }

    @GetMapping("/incidenti/{id}")
    public String detail(@PathVariable Long id, Model model) {
        Incident incident = incidents.get(id);
        List<NotificationDocument> docs = documents.ofIncident(id);
        model.addAttribute("incident", incident);
        model.addAttribute("documents", docs);
        model.addAttribute("deadlines", deadlines.overview(incident, docs));
        model.addAttribute("progressDue", deadlines.progressReportDue(incident, docs));
        model.addAttribute("assessments", significance.history(id));
        model.addAttribute("classification", classifications.current(id));
        model.addAttribute("history", classifications.history(id));
        model.addAttribute("audit", auditEvents.findByIncidentIdOrderByOccurredAtAscIdAsc(id));
        model.addAttribute("types", DocumentType.values());
        model.addAttribute("closed", incident.getStatus() == IncidentStatus.CHIUSO);
        MetricsForm mf = new MetricsForm();
        mf.setDurationMinutes(incident.getDurationMinutes());
        mf.setTotalOutage(incident.isTotalOutage());
        mf.setAffectedUsers(incident.getAffectedUsers());
        mf.setFailedRequestsPct(incident.getFailedRequestsPct());
        mf.setConfidentialityLoss(incident.isConfidentialityLoss());
        mf.setIntegrityLoss(incident.isIntegrityLoss());
        mf.setSuspectedMalicious(incident.isSuspectedMalicious());
        mf.setUnauthorizedAccess(incident.isUnauthorizedAccess());
        mf.setFinancialLossEur(incident.getFinancialLossEur());
        model.addAttribute("metricsForm", mf);
        return "incidenti/dettaglio";
    }

    @PostMapping("/incidenti/{id}/grandezze")
    public String updateMetrics(@PathVariable Long id, @Valid @ModelAttribute("metricsForm") MetricsForm form,
                                BindingResult binding, Principal user, RedirectAttributes redirect) {
        if (binding.hasErrors()) {
            redirect.addFlashAttribute("error", "Grandezze non valide: " + binding.getFieldErrors().stream()
                    .map(e -> e.getField() + " " + e.getDefaultMessage()).toList());
        } else {
            try {
                Incident i = incidents.updateMetrics(id, form, user.getName());
                redirect.addFlashAttribute("message", "Grandezze aggiornate. Esito: " + (i.isSignificant() ? "significativo" : "non significativo"));
            } catch (BusinessRuleException e) {
                redirect.addFlashAttribute("error", e.getMessage());
            }
        }
        return "redirect:/incidenti/" + id;
    }

    @PostMapping("/incidenti/{id}/documenti")
    public String createDraft(@PathVariable Long id, @RequestParam DocumentType type, Principal user,
                              RedirectAttributes redirect) {
        try {
            NotificationDocument d = documents.createDraft(id, type, user.getName());
            return "redirect:/documenti/" + d.getId();
        } catch (BusinessRuleException e) {
            redirect.addFlashAttribute("error", e.getMessage());
            return "redirect:/incidenti/" + id;
        }
    }

    @GetMapping("/incidenti/{id}/classificazione")
    public String classificationForm(@PathVariable Long id, Model model) {
        Incident incident = incidents.get(id);
        IncidentClassification current = classifications.current(id);
        ClassificationCommand cmd = new ClassificationCommand();
        if (current != null) {
            cmd.setIsCategories(List.of(current.getIsCategory().split(",")));
            cmd.setValueCodes(current.valueCodes());
            Map<String, String> notes = new LinkedHashMap<>();
            current.getValues().stream().filter(v -> v.getNote() != null)
                    .forEach(v -> notes.put(v.getNode().getCode(), v.getNote()));
            cmd.setNotes(notes);
        } else {
            String suggested = significance.history(id).stream().findFirst().map(a -> a.getIsCategories()).orElse("");
            if (!suggested.isBlank()) {
                cmd.setIsCategories(List.of(suggested.split(",")));
            }
        }
        prepareClassificationModel(model, incident, current, cmd);
        return "incidenti/classificazione";
    }

    @PostMapping("/incidenti/{id}/classificazione")
    @PreAuthorize("hasRole('REFERENTE')")
    public String classify(@PathVariable Long id, @ModelAttribute("cmd") ClassificationCommand cmd, Model model,
                           Principal user, RedirectAttributes redirect) {
        try {
            IncidentClassification c = classifications.classify(id, cmd, user.getName());
            redirect.addFlashAttribute("message", "Classificazione salvata: revisione " + c.getRevision() + " (" + c.summary() + ")");
            return "redirect:/incidenti/" + id;
        } catch (DocumentIncompleteException e) {
            model.addAttribute("violations", e.getViolations());
            prepareClassificationModel(model, incidents.get(id), classifications.current(id), cmd);
            return "incidenti/classificazione";
        } catch (BusinessRuleException e) {
            redirect.addFlashAttribute("error", e.getMessage());
            return "redirect:/incidenti/" + id;
        }
    }

    private void prepareClassificationModel(Model model, Incident incident, IncidentClassification current,
                                            ClassificationCommand cmd) {
        model.addAttribute("incident", incident);
        model.addAttribute("current", current);
        model.addAttribute("cmd", cmd);
        model.addAttribute("isValues", taxonomy.tree(TaxonomyService.IS_ACN));
        model.addAttribute("tree", taxonomy.tree(TaxonomyService.TC_ACN));
        model.addAttribute("tcVersion", taxonomy.activeVersion(TaxonomyService.TC_ACN));
        model.addAttribute("homonyms", taxonomy.homonymPredicates(TaxonomyService.TC_ACN));
        model.addAttribute("afterTransmission", classifications.hasTransmittedDocuments(incident.getId()));
    }
}
