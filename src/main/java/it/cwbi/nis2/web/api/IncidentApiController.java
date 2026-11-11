package it.cwbi.nis2.web.api;

import it.cwbi.nis2.domain.DocumentType;
import it.cwbi.nis2.dto.ClassificationCommand;
import it.cwbi.nis2.dto.IncidentForm;
import it.cwbi.nis2.dto.MetricsForm;
import it.cwbi.nis2.service.ClassificationService;
import it.cwbi.nis2.service.DocumentService;
import it.cwbi.nis2.service.IncidentService;
import it.cwbi.nis2.service.SignificanceService;
import it.cwbi.nis2.web.api.ApiViews.AssessmentView;
import it.cwbi.nis2.web.api.ApiViews.ClassificationView;
import it.cwbi.nis2.web.api.ApiViews.DocumentView;
import it.cwbi.nis2.web.api.ApiViews.IncidentView;
import jakarta.validation.Valid;
import java.security.Principal;
import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/v1/incidents")
public class IncidentApiController {

    private final IncidentService incidents;
    private final ClassificationService classifications;
    private final DocumentService documents;
    private final SignificanceService significance;

    public IncidentApiController(IncidentService incidents, ClassificationService classifications,
                                 DocumentService documents, SignificanceService significance) {
        this.incidents = incidents;
        this.classifications = classifications;
        this.documents = documents;
        this.significance = significance;
    }

    @GetMapping
    public List<IncidentView> list() {
        return incidents.list().stream().map(IncidentView::of).toList();
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public IncidentView register(@Valid @RequestBody IncidentForm form, Principal user) {
        return IncidentView.of(incidents.register(form, user.getName()));
    }

    @GetMapping("/{id}")
    public IncidentView get(@PathVariable Long id) {
        return IncidentView.of(incidents.get(id));
    }

    @PutMapping("/{id}/metrics")
    public IncidentView updateMetrics(@PathVariable Long id, @Valid @RequestBody MetricsForm form, Principal user) {
        return IncidentView.of(incidents.updateMetrics(id, form, user.getName()));
    }

    @GetMapping("/{id}/assessments")
    public List<AssessmentView> assessments(@PathVariable Long id) {
        return significance.history(id).stream().map(AssessmentView::of).toList();
    }

    @PostMapping("/{id}/classifications")
    @ResponseStatus(HttpStatus.CREATED)
    @PreAuthorize("hasRole('REFERENTE')")
    public ClassificationView classify(@PathVariable Long id, @Valid @RequestBody ClassificationCommand cmd, Principal user) {
        return ClassificationView.of(classifications.classify(id, cmd, user.getName()));
    }

    @GetMapping("/{id}/classifications")
    public List<ClassificationView> classificationHistory(@PathVariable Long id) {
        return classifications.history(id).stream().map(ClassificationView::of).toList();
    }

    @GetMapping("/{id}/documents")
    public List<DocumentView> documents(@PathVariable Long id) {
        return documents.ofIncident(id).stream().map(DocumentView::of).toList();
    }

    @PostMapping("/{id}/documents")
    @ResponseStatus(HttpStatus.CREATED)
    public DocumentView createDraft(@PathVariable Long id, @RequestParam DocumentType type, Principal user) {
        return DocumentView.of(documents.createDraft(id, type, user.getName()));
    }
}
