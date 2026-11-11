package it.cwbi.nis2.service;

import it.cwbi.nis2.domain.IncidentClassification;
import it.cwbi.nis2.domain.NotificationDocument;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;

/**
 * Passaggio fra due revisioni di classificazione, come esposto nella relazione finale:
 * classificazione precedente, nuova, momento e motivazione, documenti gia' trasmessi a quella data.
 */
public record ReclassificationView(int fromRevision, String previous, int toRevision, String current,
                                   Instant moment, String reason, String changedBy,
                                   List<String> documentsAlreadyTransmitted, boolean afterNotification) {

    public static List<ReclassificationView> of(List<IncidentClassification> history, List<NotificationDocument> documents) {
        List<ReclassificationView> result = new ArrayList<>();
        for (int i = 1; i < history.size(); i++) {
            IncidentClassification prev = history.get(i - 1);
            IncidentClassification next = history.get(i);
            Instant moment = next.getValidFrom();
            List<NotificationDocument> sentBefore = documents.stream()
                    .filter(d -> d.isTransmitted() && !d.getTransmittedAt().isAfter(moment)).toList();
            if (sentBefore.isEmpty()) {
                continue; // affinamento prima di qualsiasi invio: non e' una riclassificazione da esporre
            }
            boolean afterNotification = sentBefore.stream()
                    .anyMatch(d -> d.getType() == it.cwbi.nis2.domain.DocumentType.NOTIFICA);
            result.add(new ReclassificationView(prev.getRevision(), prev.summary(), next.getRevision(), next.summary(),
                    moment, next.getReason(), next.getChangedBy(),
                    sentBefore.stream().map(NotificationDocument::getDocumentUid).toList(), afterNotification));
        }
        return result;
    }
}
