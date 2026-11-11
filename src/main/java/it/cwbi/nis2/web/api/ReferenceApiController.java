package it.cwbi.nis2.web.api;

import it.cwbi.nis2.domain.TaxonomyDiscrepancy;
import it.cwbi.nis2.service.FieldCatalog;
import it.cwbi.nis2.service.SignificanceService;
import it.cwbi.nis2.service.TaxonomyImporter;
import it.cwbi.nis2.service.TaxonomyService;
import java.io.IOException;
import java.util.List;
import java.util.Map;
import org.springframework.http.MediaType;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

/** Dati di riferimento: tassonomie, discrepanze, regole, matrice dei campi. */
@RestController
@RequestMapping("/api/v1")
public class ReferenceApiController {

    public record NodeView(String level, String code, String parent, String labelEn, String labelIt, boolean selectable,
                           boolean multiValue, boolean requiresNote) { }

    public record DiscrepancyView(String officialCode, String officialLabel, String kind, String adaptation, String motivation) { }

    public record RuleView(String code, String description, String legalBasis, String isCategory, String serviceCode,
                           List<String> conditions) { }

    private final TaxonomyService taxonomy;
    private final TaxonomyImporter importer;
    private final SignificanceService significance;
    private final FieldCatalog catalog;

    public ReferenceApiController(TaxonomyService taxonomy, TaxonomyImporter importer, SignificanceService significance,
                                  FieldCatalog catalog) {
        this.taxonomy = taxonomy;
        this.importer = importer;
        this.significance = significance;
        this.catalog = catalog;
    }

    @GetMapping("/taxonomies/{scheme}")
    public List<NodeView> taxonomy(@PathVariable String scheme) {
        return taxonomy.activeNodes(scheme).stream().map(n -> new NodeView(n.getLevel().name(), n.getCode(),
                n.getParent() == null ? null : n.getParent().getCode(), n.getLabelEn(), n.getLabelIt(), n.isSelectable(),
                n.isMultiValue(), n.isRequiresNote())).toList();
    }

    @GetMapping("/taxonomies/counts")
    public List<TaxonomyService.CountRow> counts() {
        return taxonomy.countActive();
    }

    @GetMapping("/taxonomies/{scheme}/discrepancies")
    public List<DiscrepancyView> discrepancies(@PathVariable String scheme) {
        return taxonomy.discrepancies(scheme).stream().map((TaxonomyDiscrepancy d) -> new DiscrepancyView(
                d.getOfficialCode(), d.getOfficialLabel(), d.getKind(), d.getAdaptation(), d.getMotivation())).toList();
    }

    @PostMapping("/admin/taxonomy/reload")
    @PreAuthorize("hasRole('REFERENTE')")
    public Map<String, List<String>> reload() throws IOException {
        return Map.of("importate", importer.importAll());
    }

    @GetMapping("/rules")
    public List<RuleView> rules() {
        return significance.activeRuleSet().getRules().stream()
                .map(r -> new RuleView(r.getCode(), r.getDescription(), r.getLegalBasis(), r.getIsCategory(),
                        r.getServiceCode(), r.getConditions().stream().map(c -> c.getMetric() + " "
                                + c.getOperator().symbol() + " " + c.getThreshold().stripTrailingZeros().toPlainString())
                        .toList()))
                .toList();
    }

    @GetMapping("/field-matrix")
    public List<FieldCatalog.MatrixRow> matrix() {
        return catalog.matrix();
    }

    @GetMapping(value = "/field-matrix.md", produces = MediaType.TEXT_PLAIN_VALUE)
    public String matrixMarkdown() {
        return catalog.matrixMarkdown();
    }
}
