package it.cwbi.nis2.service;

import it.cwbi.nis2.domain.TaxonomyDiscrepancy;
import it.cwbi.nis2.domain.TaxonomyLevel;
import it.cwbi.nis2.domain.TaxonomyNode;
import it.cwbi.nis2.domain.TaxonomyVersion;
import it.cwbi.nis2.repository.TaxonomyDiscrepancyRepository;
import it.cwbi.nis2.repository.TaxonomyNodeRepository;
import it.cwbi.nis2.repository.TaxonomyVersionRepository;
import java.util.ArrayList;
import java.util.Collection;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional(readOnly = true)
public class TaxonomyService {

    public static final String TC_ACN = "TC-ACN";
    public static final String IS_ACN = "IS-ACN";

    /** Riga dell'output della query di conteggio. */
    public record CountRow(String scheme, String versionLabel, String level, long total) { }

    /** Predicato con i suoi valori, per la presentazione ad albero. */
    public record PredicateView(TaxonomyNode predicate, List<TaxonomyNode> values) { }

    public record MacroView(TaxonomyNode macro, List<PredicateView> predicates, List<TaxonomyNode> directValues) { }

    private final TaxonomyVersionRepository versions;
    private final TaxonomyNodeRepository nodes;
    private final TaxonomyDiscrepancyRepository discrepancies;

    public TaxonomyService(TaxonomyVersionRepository versions, TaxonomyNodeRepository nodes,
                           TaxonomyDiscrepancyRepository discrepancies) {
        this.versions = versions;
        this.nodes = nodes;
        this.discrepancies = discrepancies;
    }

    public TaxonomyVersion activeVersion(String scheme) {
        return versions.findBySchemeAndActiveTrue(scheme)
                .orElseThrow(() -> new NotFoundException("Nessuna versione attiva della tassonomia " + scheme));
    }

    public List<TaxonomyVersion> allVersions() {
        return versions.findAllByOrderBySchemeAscImportedAtDesc();
    }

    public List<TaxonomyNode> activeNodes(String scheme) {
        return nodes.findByVersionIdOrderBySortOrder(activeVersion(scheme).getId());
    }

    public List<TaxonomyNode> findActiveByCodes(String scheme, Collection<String> codes) {
        return nodes.findByVersionIdAndCodeIn(activeVersion(scheme).getId(), codes);
    }

    public List<CountRow> countActive() {
        return nodes.countActiveByLevel().stream()
                .map(r -> new CountRow((String) r[0], (String) r[1], (String) r[2], ((Number) r[3]).longValue()))
                .toList();
    }

    public List<TaxonomyDiscrepancy> discrepancies(String scheme) {
        return discrepancies.findByVersionIdOrderById(activeVersion(scheme).getId());
    }

    /**
     * Valori che hanno la stessa denominazione di un predicato della <b>stessa macrocategoria</b>
     * (es. TT:FR:BR "brand abuse" e il predicato TT:BA "Brand abuse"): codice del valore -> predicato omonimo.
     * E' ricavato dai dati, non cablato: l'interfaccia lo usa per rimandare al predicato di dettaglio e
     * un test verifica che coincida con le voci DUPLICAZIONE della tabella delle discrepanze.
     */
    public Map<String, TaxonomyNode> homonymPredicates(String scheme) {
        return homonyms(scheme, true);
    }

    /** Come {@link #homonymPredicates(String)} ma fra macrocategorie diverse (voci OMONIMIA della tabella). */
    public Map<String, TaxonomyNode> crossMacroHomonyms(String scheme) {
        return homonyms(scheme, false);
    }

    private Map<String, TaxonomyNode> homonyms(String scheme, boolean sameMacro) {
        List<TaxonomyNode> all = activeNodes(scheme);
        Map<String, List<TaxonomyNode>> predicatesByLabel = new LinkedHashMap<>();
        for (TaxonomyNode n : all) {
            if (n.getLevel() == TaxonomyLevel.PREDICATE) {
                predicatesByLabel.computeIfAbsent(n.getLabelEn().toLowerCase(Locale.ROOT), k -> new ArrayList<>()).add(n);
            }
        }
        Map<String, TaxonomyNode> result = new LinkedHashMap<>();
        for (TaxonomyNode v : all) {
            if (v.getLevel() != TaxonomyLevel.VALUE || v.getParent() == null) {
                continue;
            }
            String macro = macroCode(v.getParent());
            for (TaxonomyNode p : predicatesByLabel.getOrDefault(v.getLabelEn().toLowerCase(Locale.ROOT), List.of())) {
                if (macro.equals(macroCode(p)) == sameMacro && !p.getCode().equals(v.getParent().getCode())) {
                    result.put(v.getCode(), p);
                }
            }
        }
        return result;
    }

    private static String macroCode(TaxonomyNode predicate) {
        return predicate.getCode().substring(0, predicate.getCode().indexOf(':'));
    }

    /** Albero macrocategoria -> predicato -> valori della versione attiva. */
    public List<MacroView> tree(String scheme) {
        List<TaxonomyNode> all = activeNodes(scheme);
        Map<String, List<TaxonomyNode>> children = new LinkedHashMap<>();
        for (TaxonomyNode n : all) {
            if (n.getParent() != null) {
                children.computeIfAbsent(n.getParent().getCode(), k -> new ArrayList<>()).add(n);
            }
        }
        List<MacroView> result = new ArrayList<>();
        for (TaxonomyNode macro : all.stream().filter(n -> n.getLevel() == TaxonomyLevel.MACRO).toList()) {
            List<PredicateView> preds = new ArrayList<>();
            List<TaxonomyNode> direct = new ArrayList<>();
            for (TaxonomyNode child : children.getOrDefault(macro.getCode(), List.of())) {
                if (child.getLevel() == TaxonomyLevel.PREDICATE) {
                    preds.add(new PredicateView(child, children.getOrDefault(child.getCode(), List.of())));
                } else {
                    direct.add(child);
                }
            }
            result.add(new MacroView(macro, preds, direct));
        }
        return result;
    }
}
