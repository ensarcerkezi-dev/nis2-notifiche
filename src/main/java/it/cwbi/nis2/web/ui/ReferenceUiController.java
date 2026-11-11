package it.cwbi.nis2.web.ui;

import it.cwbi.nis2.service.FieldCatalog;
import it.cwbi.nis2.service.SignificanceService;
import it.cwbi.nis2.service.TaxonomyService;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;

@Controller
public class ReferenceUiController {

    private final TaxonomyService taxonomy;
    private final SignificanceService significance;
    private final FieldCatalog catalog;

    public ReferenceUiController(TaxonomyService taxonomy, SignificanceService significance, FieldCatalog catalog) {
        this.taxonomy = taxonomy;
        this.significance = significance;
        this.catalog = catalog;
    }

    @GetMapping("/tassonomia")
    public String taxonomy(Model model) {
        model.addAttribute("versions", taxonomy.allVersions());
        model.addAttribute("counts", taxonomy.countActive());
        model.addAttribute("tree", taxonomy.tree(TaxonomyService.TC_ACN));
        model.addAttribute("isTree", taxonomy.tree(TaxonomyService.IS_ACN));
        model.addAttribute("discrepancies", taxonomy.discrepancies(TaxonomyService.TC_ACN));
        return "admin/tassonomia";
    }

    @GetMapping("/regole")
    public String rules(Model model) {
        model.addAttribute("ruleSet", significance.activeRuleSet());
        return "admin/regole";
    }

    @GetMapping("/matrice")
    public String matrix(Model model) {
        model.addAttribute("rows", catalog.matrix());
        model.addAttribute("required", catalog.requiredCount());
        return "admin/matrice";
    }
}
