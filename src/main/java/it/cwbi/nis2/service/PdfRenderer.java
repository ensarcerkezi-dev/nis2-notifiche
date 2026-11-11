package it.cwbi.nis2.service;

import com.openhtmltopdf.outputdevice.helper.BaseRendererBuilder;
import com.openhtmltopdf.pdfboxout.PdfRendererBuilder;
import it.cwbi.nis2.config.OrganizationProperties;
import it.cwbi.nis2.domain.DocumentType;
import it.cwbi.nis2.domain.IncidentClassification;
import it.cwbi.nis2.domain.NotificationDocument;
import it.cwbi.nis2.dto.NotificationPayload;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.time.Instant;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import org.springframework.beans.BeanWrapperImpl;
import org.springframework.stereotype.Component;
import org.thymeleaf.TemplateEngine;
import org.thymeleaf.spring6.SpringTemplateEngine;
import org.thymeleaf.context.Context;
import org.thymeleaf.templatemode.TemplateMode;
import org.thymeleaf.templateresolver.ClassLoaderTemplateResolver;

/**
 * Formato stampabile (PDF): template XHTML Thymeleaf renderizzato con OpenHTMLtoPDF.
 * Il PDF di un documento trasmesso viene generato una sola volta e congelato in base dati.
 */
@Component
public class PdfRenderer {

    public record Row(String label, String value, boolean required) { }

    public record Section(String title, List<Row> rows) { }

    private static final DateTimeFormatter FMT = DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm");

    private final TemplateEngine engine;
    private final FieldCatalog catalog;
    private final OrganizationProperties organization;
    private final ZoneId zone;

    public PdfRenderer(FieldCatalog catalog, OrganizationProperties organization) {
        ClassLoaderTemplateResolver resolver = new ClassLoaderTemplateResolver();
        resolver.setPrefix("templates/pdf/");
        resolver.setSuffix(".xhtml");
        resolver.setTemplateMode(TemplateMode.XML);
        resolver.setCharacterEncoding("UTF-8");
        this.engine = new SpringTemplateEngine();
        this.engine.setTemplateResolver(resolver);
        this.catalog = catalog;
        this.organization = organization;
        this.zone = organization.zone();
    }

    public byte[] render(NotificationDocument doc, NotificationPayload payload, IncidentClassification classification,
                         List<ReclassificationView> reclassifications, Instant transmittedAt, String transmittedBy,
                         String jsonSha256) {
        Context ctx = new Context();
        ctx.setVariable("doc", doc);
        ctx.setVariable("type", doc.getType());
        ctx.setVariable("draft", transmittedAt == null);
        ctx.setVariable("deadline", fmt(doc.getDeadlineAt()));
        ctx.setVariable("transmittedAt", fmt(transmittedAt));
        ctx.setVariable("transmittedBy", transmittedBy);
        ctx.setVariable("jsonSha256", jsonSha256);
        ctx.setVariable("sections", sections(doc.getType(), payload));
        ctx.setVariable("classification", classification);
        ctx.setVariable("classificationFrom", classification == null ? null : fmt(classification.getValidFrom()));
        ctx.setVariable("reclassifications", reclassifications.stream().map(r -> Map.of(
                "from", r.fromRevision(), "previous", r.previous(), "to", r.toRevision(), "current", r.current(),
                "moment", fmt(r.moment()), "reason", r.reason(), "by", r.changedBy(),
                "docs", String.join(", ", r.documentsAlreadyTransmitted()))).toList());
        ctx.setVariable("org", organization);
        String html = engine.process("documento", ctx);
        try (ByteArrayOutputStream out = new ByteArrayOutputStream()) {
            PdfRendererBuilder builder = new PdfRendererBuilder();
            builder.useFastMode();
            builder.useFont(() -> getClass().getResourceAsStream("/fonts/DejaVuSans.ttf"), "DejaVu Sans",
                    400, BaseRendererBuilder.FontStyle.NORMAL, true);
            builder.useFont(() -> getClass().getResourceAsStream("/fonts/DejaVuSans-Bold.ttf"), "DejaVu Sans",
                    700, BaseRendererBuilder.FontStyle.NORMAL, true);
            builder.withHtmlContent(html, null);
            builder.toStream(out);
            builder.run();
            return out.toByteArray();
        } catch (IOException e) {
            throw new IllegalStateException("Generazione PDF fallita per " + doc.getDocumentUid(), e);
        }
    }

    private List<Section> sections(DocumentType type, NotificationPayload payload) {
        BeanWrapperImpl bw = new BeanWrapperImpl(payload);
        List<Section> result = new ArrayList<>();
        for (Map.Entry<String, List<FieldCatalog.FieldMeta>> e : catalog.fieldsBySection(type).entrySet()) {
            List<Row> rows = new ArrayList<>();
            for (FieldCatalog.FieldMeta f : e.getValue()) {
                Object v = bw.getPropertyValue(f.name());
                String text = v == null ? "" : v instanceof LocalDateTime ldt ? ldt.format(FMT) : v.toString();
                rows.add(new Row(f.label(), text, f.requiredIn(type)));
            }
            result.add(new Section(e.getKey(), rows));
        }
        return result;
    }

    private String fmt(Instant i) {
        return i == null ? "" : i.atZone(zone).format(FMT);
    }

    /** Utilita' per i template web. */
    public static Map<String, String> labels() {
        Map<String, String> m = new LinkedHashMap<>();
        for (DocumentType t : DocumentType.values()) {
            m.put(t.name(), t.label());
        }
        return m;
    }
}
