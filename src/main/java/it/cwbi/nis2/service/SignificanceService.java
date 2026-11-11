package it.cwbi.nis2.service;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import it.cwbi.nis2.config.OrganizationProperties;
import it.cwbi.nis2.domain.IncidentMetrics;
import it.cwbi.nis2.domain.Incident;
import it.cwbi.nis2.domain.RuleSet;
import it.cwbi.nis2.domain.SignificanceAssessment;
import it.cwbi.nis2.domain.SignificanceRule;
import it.cwbi.nis2.repository.RuleSetRepository;
import it.cwbi.nis2.repository.SignificanceAssessmentRepository;
import it.cwbi.nis2.service.SignificanceEngine.ConditionDef;
import it.cwbi.nis2.service.SignificanceEngine.Evaluation;
import it.cwbi.nis2.service.SignificanceEngine.RuleDef;
import java.time.Clock;
import java.util.Comparator;
import java.util.List;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** Applica l'insieme di regole attivo (caricato dal DB) e storicizza l'esito. */
@Service
public class SignificanceService {

    private final RuleSetRepository ruleSets;
    private final SignificanceAssessmentRepository assessments;
    private final ObjectMapper objectMapper;
    private final Clock clock;
    private final OrganizationProperties organization;

    public SignificanceService(RuleSetRepository ruleSets, SignificanceAssessmentRepository assessments,
                               ObjectMapper objectMapper, Clock clock, OrganizationProperties organization) {
        this.ruleSets = ruleSets;
        this.assessments = assessments;
        this.objectMapper = objectMapper;
        this.clock = clock;
        this.organization = organization;
    }

    @Transactional(readOnly = true)
    public RuleSet activeRuleSet() {
        return ruleSets.findByActiveTrue().orElseThrow(() -> new NotFoundException("Nessun insieme di regole attivo"));
    }

    /** Insieme di regole attivo, gia' convertito in definizioni immutabili (utilizzabile fuori transazione). */
    public record ActiveRules(String versionLabel, List<RuleDef> rules) { }

    @Transactional(readOnly = true)
    public ActiveRules activeRules() {
        RuleSet rs = activeRuleSet();
        return new ActiveRules(rs.getVersionLabel(), toDefinitions(rs));
    }

    public static List<RuleDef> toDefinitions(RuleSet ruleSet) {
        return ruleSet.getRules().stream()
                .sorted(Comparator.comparingInt(SignificanceRule::getPriority))
                .map(r -> new RuleDef(r.getCode(), r.getDescription(), r.getIsCategory(), r.getServiceCode(),
                        r.getConditions().stream()
                                .map(c -> new ConditionDef(c.getMetric(), c.getOperator(), c.getThreshold()))
                                .toList()))
                .toList();
    }

    /** Valuta l'incidente, registra la valutazione e restituisce l'esito. */
    @Transactional
    public Evaluation assess(Incident incident) {
        RuleSet ruleSet = activeRuleSet();
        IncidentMetrics metrics = incident.toMetrics(organization.turnover());
        Evaluation evaluation = SignificanceEngine.evaluate(toDefinitions(ruleSet), metrics);
        String snapshot;
        try {
            snapshot = objectMapper.writeValueAsString(metrics);
        } catch (JsonProcessingException e) {
            throw new IllegalStateException(e);
        }
        assessments.save(new SignificanceAssessment(incident, ruleSet, clock.instant(), evaluation.significant(),
                String.join(",", evaluation.matchedRuleCodes()),
                String.join(",", evaluation.suggestedIsCategories()),
                evaluation.explain(), snapshot));
        return evaluation;
    }

    @Transactional(readOnly = true)
    public List<SignificanceAssessment> history(Long incidentId) {
        return assessments.findByIncidentIdOrderByEvaluatedAtDescIdDesc(incidentId);
    }
}
