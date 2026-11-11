package it.cwbi.nis2.dto;

import static it.cwbi.nis2.domain.DocumentType.NOTIFICA;
import static it.cwbi.nis2.domain.DocumentType.PRE_NOTIFICA;
import static it.cwbi.nis2.domain.DocumentType.RELAZIONE_FINALE;

import it.cwbi.nis2.validation.Adempimento.Notifica;
import it.cwbi.nis2.validation.Adempimento.PreNotifica;
import it.cwbi.nis2.validation.Adempimento.RelazioneFinale;
import it.cwbi.nis2.validation.Campo;
import it.cwbi.nis2.validation.RichiestoSe;
import it.cwbi.nis2.validation.StatoIncidente;
import it.cwbi.nis2.validation.TipologiaSoggetto;
import it.cwbi.nis2.validation.Valutazione;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.PositiveOrZero;
import jakarta.validation.constraints.Size;
import java.time.LocalDateTime;
import org.springframework.format.annotation.DateTimeFormat;

/**
 * Contenuto compilabile di un documento di adempimento (pre-notifica, notifica, relazione finale).
 * <p>
 * Un'unica classe per i tre adempimenti consente il riuso dei dati: la notifica nasce
 * precompilata dalla pre-notifica trasmessa e la relazione finale dalla notifica. L'obbligatorieta'
 * e' differenziata tramite i gruppi di validazione ({@link PreNotifica}, {@link Notifica},
 * {@link RelazioneFinale}); la matrice campo/adempimento e' generata da queste annotazioni.
 * Date e ore sono espresse nel fuso Europe/Rome.
 */
@RichiestoSe(campo = "impattoTransfrontalieroDescrizione", se = "possibileImpattoTransfrontaliero", valore = "SI",
        groups = RelazioneFinale.class, message = "descrivere l'impatto transfrontaliero (art. 25, c. 5, lett. d), n. 4)")
@RichiestoSe(campo = "dataOraRisoluzione", se = "statoIncidente", valore = "RISOLTO",
        groups = {Notifica.class, RelazioneFinale.class}, message = "indicare data e ora di risoluzione")
@RichiestoSe(campo = "riferimentoNotificaGarante", se = "datiPersonaliCoinvolti", valore = "SI",
        groups = RelazioneFinale.class, message = "indicare gli estremi della notifica di violazione al Garante (art. 33 GDPR)")
public class NotificationPayload {

    public static final String SEZ_SOGGETTO = "A. Soggetto notificante";
    public static final String SEZ_EVENTO = "B. Evento";
    public static final String SEZ_IMPATTO = "C. Valutazione e impatto";
    public static final String SEZ_FINALE = "D. Relazione finale";

    // ------------------------------------------------------------------ A. Soggetto
    @Campo(etichetta = "Denominazione del soggetto", sezione = SEZ_SOGGETTO, ordine = 1,
            previstoIn = {PRE_NOTIFICA, NOTIFICA, RELAZIONE_FINALE}, bloccatoDopoInvio = true,
            fonte = "Identificazione del soggetto NIS (art. 7 D.Lgs. 138/2024)")
    @NotBlank(groups = {PreNotifica.class, Notifica.class, RelazioneFinale.class})
    @Size(max = 200)
    private String denominazioneSoggetto;

    @Campo(etichetta = "Codice fiscale del soggetto", sezione = SEZ_SOGGETTO, ordine = 2,
            previstoIn = {PRE_NOTIFICA, NOTIFICA, RELAZIONE_FINALE}, bloccatoDopoInvio = true)
    @NotBlank(groups = {PreNotifica.class, Notifica.class, RelazioneFinale.class})
    @Pattern(regexp = "\\d{11}", message = "11 cifre",
            groups = {PreNotifica.class, Notifica.class, RelazioneFinale.class})
    private String codiceFiscaleSoggetto;

    @Campo(etichetta = "Tipologia di soggetto", sezione = SEZ_SOGGETTO, ordine = 3,
            previstoIn = {PRE_NOTIFICA, NOTIFICA, RELAZIONE_FINALE}, bloccatoDopoInvio = true,
            fonte = "Soggetto essenziale/importante (art. 6 D.Lgs. 138/2024)")
    @NotNull(groups = {PreNotifica.class, Notifica.class, RelazioneFinale.class})
    private TipologiaSoggetto tipologiaSoggetto;

    @Campo(etichetta = "Settore / sottosettore", sezione = SEZ_SOGGETTO, ordine = 4,
            previstoIn = {PRE_NOTIFICA, NOTIFICA, RELAZIONE_FINALE}, bloccatoDopoInvio = true)
    @NotBlank(groups = {PreNotifica.class, Notifica.class, RelazioneFinale.class})
    private String settore;

    @Campo(etichetta = "Referente CSIRT - nome", sezione = SEZ_SOGGETTO, ordine = 5,
            previstoIn = {PRE_NOTIFICA, NOTIFICA, RELAZIONE_FINALE},
            fonte = "Referente CSIRT designato dal punto di contatto (Det. ACN n. 127437/2026)")
    @NotBlank(groups = {PreNotifica.class, Notifica.class, RelazioneFinale.class})
    private String referenteNome;

    @Campo(etichetta = "Referente CSIRT - e-mail", sezione = SEZ_SOGGETTO, ordine = 6,
            previstoIn = {PRE_NOTIFICA, NOTIFICA, RELAZIONE_FINALE})
    @NotBlank(groups = {PreNotifica.class, Notifica.class, RelazioneFinale.class})
    @Email(groups = {PreNotifica.class, Notifica.class, RelazioneFinale.class})
    private String referenteEmail;

    @Campo(etichetta = "Referente CSIRT - telefono", sezione = SEZ_SOGGETTO, ordine = 7,
            previstoIn = {PRE_NOTIFICA, NOTIFICA, RELAZIONE_FINALE})
    @NotBlank(groups = {PreNotifica.class, Notifica.class, RelazioneFinale.class})
    private String referenteTelefono;

    // ------------------------------------------------------------------ B. Evento
    @Campo(etichetta = "Data/ora di conoscenza dell'incidente significativo", sezione = SEZ_EVENTO, ordine = 10,
            previstoIn = {PRE_NOTIFICA, NOTIFICA, RELAZIONE_FINALE}, bloccatoDopoInvio = true,
            fonte = "Decorrenza dei termini 24h/72h (art. 25, c. 5)")
    @NotNull(groups = {PreNotifica.class, Notifica.class, RelazioneFinale.class})
    @DateTimeFormat(pattern = "yyyy-MM-dd'T'HH:mm")
    private LocalDateTime dataOraConoscenza;

    @Campo(etichetta = "Data/ora di rilevamento", sezione = SEZ_EVENTO, ordine = 11,
            previstoIn = {PRE_NOTIFICA, NOTIFICA, RELAZIONE_FINALE})
    @NotNull(groups = {Notifica.class, RelazioneFinale.class})
    @DateTimeFormat(pattern = "yyyy-MM-dd'T'HH:mm")
    private LocalDateTime dataOraRilevamento;

    @Campo(etichetta = "Data/ora stimata di inizio", sezione = SEZ_EVENTO, ordine = 12,
            previstoIn = {NOTIFICA, RELAZIONE_FINALE})
    @NotNull(groups = RelazioneFinale.class)
    @DateTimeFormat(pattern = "yyyy-MM-dd'T'HH:mm")
    private LocalDateTime dataOraInizioStimata;

    @Campo(etichetta = "Servizio impattato", sezione = SEZ_EVENTO, ordine = 13,
            previstoIn = {PRE_NOTIFICA, NOTIFICA, RELAZIONE_FINALE}, bloccatoDopoInvio = true)
    @NotBlank(groups = {PreNotifica.class, Notifica.class, RelazioneFinale.class})
    private String servizioImpattato;

    @Campo(etichetta = "Descrizione sintetica", sezione = SEZ_EVENTO, ordine = 14, multilinea = true,
            previstoIn = {PRE_NOTIFICA, NOTIFICA, RELAZIONE_FINALE})
    @NotBlank(groups = {PreNotifica.class, Notifica.class, RelazioneFinale.class})
    @Size(max = 2000, groups = {PreNotifica.class, Notifica.class, RelazioneFinale.class})
    private String descrizioneSintetica;

    @Campo(etichetta = "Sospetto di atti illegittimi o malevoli", sezione = SEZ_EVENTO, ordine = 15,
            previstoIn = {PRE_NOTIFICA, NOTIFICA, RELAZIONE_FINALE}, fonte = "art. 25, c. 5, lett. a)")
    @NotNull(groups = {PreNotifica.class, Notifica.class, RelazioneFinale.class})
    private Valutazione sospettoAttoMalevolo;

    @Campo(etichetta = "Possibile impatto transfrontaliero", sezione = SEZ_EVENTO, ordine = 16,
            previstoIn = {PRE_NOTIFICA, NOTIFICA, RELAZIONE_FINALE}, fonte = "art. 25, c. 5, lett. a)")
    @NotNull(groups = {PreNotifica.class, Notifica.class, RelazioneFinale.class})
    private Valutazione possibileImpattoTransfrontaliero;

    // ------------------------------------------------------------------ C. Valutazione e impatto
    @Campo(etichetta = "Valutazione iniziale di gravita' e impatto", sezione = SEZ_IMPATTO, ordine = 20, multilinea = true,
            previstoIn = {NOTIFICA, RELAZIONE_FINALE}, fonte = "art. 25, c. 5, lett. b)")
    @NotBlank(groups = {Notifica.class, RelazioneFinale.class})
    @Size(max = 4000, groups = {Notifica.class, RelazioneFinale.class})
    private String valutazioneImpatto;

    @Campo(etichetta = "Utenti impattati", sezione = SEZ_IMPATTO, ordine = 21, previstoIn = {NOTIFICA, RELAZIONE_FINALE})
    @NotNull(groups = {Notifica.class, RelazioneFinale.class})
    @PositiveOrZero(groups = {Notifica.class, RelazioneFinale.class})
    private Integer utentiImpattati;

    @Campo(etichetta = "Durata dell'interruzione (minuti)", sezione = SEZ_IMPATTO, ordine = 22,
            previstoIn = {NOTIFICA, RELAZIONE_FINALE})
    @NotNull(groups = {Notifica.class, RelazioneFinale.class})
    @PositiveOrZero(groups = {Notifica.class, RelazioneFinale.class})
    private Integer durataInterruzioneMinuti;

    @Campo(etichetta = "Stato dell'incidente", sezione = SEZ_IMPATTO, ordine = 23, previstoIn = {NOTIFICA, RELAZIONE_FINALE})
    @NotNull(groups = {Notifica.class, RelazioneFinale.class})
    private StatoIncidente statoIncidente;

    @Campo(etichetta = "Data/ora di risoluzione", sezione = SEZ_IMPATTO, ordine = 24, previstoIn = {NOTIFICA, RELAZIONE_FINALE})
    @DateTimeFormat(pattern = "yyyy-MM-dd'T'HH:mm")
    private LocalDateTime dataOraRisoluzione;

    @Campo(etichetta = "Indicatori di compromissione (IoC)", sezione = SEZ_IMPATTO, ordine = 25, multilinea = true,
            previstoIn = {NOTIFICA, RELAZIONE_FINALE}, fonte = "art. 25, c. 5, lett. b) - ove disponibili")
    @Size(max = 4000, groups = {Notifica.class, RelazioneFinale.class})
    private String indicatoriCompromissione;

    @Campo(etichetta = "Misure di contenimento adottate", sezione = SEZ_IMPATTO, ordine = 26, multilinea = true,
            previstoIn = {NOTIFICA, RELAZIONE_FINALE})
    @NotBlank(groups = Notifica.class)
    @Size(max = 4000, groups = {Notifica.class, RelazioneFinale.class})
    private String misureContenimento;

    @Campo(etichetta = "Coinvolgimento di dati personali", sezione = SEZ_IMPATTO, ordine = 27,
            previstoIn = {NOTIFICA, RELAZIONE_FINALE}, fonte = "Coordinamento con art. 33 GDPR")
    @NotNull(groups = {Notifica.class, RelazioneFinale.class})
    private Valutazione datiPersonaliCoinvolti;

    // ------------------------------------------------------------------ D. Relazione finale
    @Campo(etichetta = "Descrizione dettagliata (gravita' e impatto)", sezione = SEZ_FINALE, ordine = 30, multilinea = true,
            previstoIn = RELAZIONE_FINALE, fonte = "art. 25, c. 5, lett. d), n. 1")
    @NotBlank(groups = RelazioneFinale.class)
    @Size(min = 200, max = 8000, groups = RelazioneFinale.class)
    private String descrizioneDettagliata;

    @Campo(etichetta = "Tipo di minaccia o causa originaria", sezione = SEZ_FINALE, ordine = 31, multilinea = true,
            previstoIn = RELAZIONE_FINALE, fonte = "art. 25, c. 5, lett. d), n. 2")
    @NotBlank(groups = RelazioneFinale.class)
    private String causaOriginaria;

    @Campo(etichetta = "Misure di attenuazione adottate", sezione = SEZ_FINALE, ordine = 32, multilinea = true,
            previstoIn = RELAZIONE_FINALE, fonte = "art. 25, c. 5, lett. d), n. 3")
    @NotBlank(groups = RelazioneFinale.class)
    private String misureAttenuazioneAdottate;

    @Campo(etichetta = "Misure di attenuazione in corso", sezione = SEZ_FINALE, ordine = 33, multilinea = true,
            previstoIn = RELAZIONE_FINALE, fonte = "art. 25, c. 5, lett. d), n. 3")
    @NotBlank(groups = RelazioneFinale.class)
    private String misureAttenuazioneInCorso;

    @Campo(etichetta = "Impatto transfrontaliero (descrizione)", sezione = SEZ_FINALE, ordine = 34, multilinea = true,
            previstoIn = RELAZIONE_FINALE, fonte = "art. 25, c. 5, lett. d), n. 4")
    private String impattoTransfrontalieroDescrizione;

    @Campo(etichetta = "Estremi notifica al Garante privacy", sezione = SEZ_FINALE, ordine = 35,
            previstoIn = RELAZIONE_FINALE, fonte = "art. 33 Reg. (UE) 2016/679")
    private String riferimentoNotificaGarante;

    @Campo(etichetta = "Lezioni apprese", sezione = SEZ_FINALE, ordine = 36, multilinea = true, previstoIn = RELAZIONE_FINALE)
    private String lezioniApprese;

    @Campo(etichetta = "Note aggiuntive", sezione = SEZ_EVENTO, ordine = 17, multilinea = true,
            previstoIn = {PRE_NOTIFICA, NOTIFICA, RELAZIONE_FINALE})
    @Size(max = 2000, groups = {PreNotifica.class, Notifica.class, RelazioneFinale.class})
    private String noteAggiuntive;

    // ------------------------------------------------------------------ getter/setter
    public String getDenominazioneSoggetto() { return denominazioneSoggetto; }
    public void setDenominazioneSoggetto(String v) { this.denominazioneSoggetto = v; }
    public String getCodiceFiscaleSoggetto() { return codiceFiscaleSoggetto; }
    public void setCodiceFiscaleSoggetto(String v) { this.codiceFiscaleSoggetto = v; }
    public TipologiaSoggetto getTipologiaSoggetto() { return tipologiaSoggetto; }
    public void setTipologiaSoggetto(TipologiaSoggetto v) { this.tipologiaSoggetto = v; }
    public String getSettore() { return settore; }
    public void setSettore(String v) { this.settore = v; }
    public String getReferenteNome() { return referenteNome; }
    public void setReferenteNome(String v) { this.referenteNome = v; }
    public String getReferenteEmail() { return referenteEmail; }
    public void setReferenteEmail(String v) { this.referenteEmail = v; }
    public String getReferenteTelefono() { return referenteTelefono; }
    public void setReferenteTelefono(String v) { this.referenteTelefono = v; }
    public LocalDateTime getDataOraConoscenza() { return dataOraConoscenza; }
    public void setDataOraConoscenza(LocalDateTime v) { this.dataOraConoscenza = v; }
    public LocalDateTime getDataOraRilevamento() { return dataOraRilevamento; }
    public void setDataOraRilevamento(LocalDateTime v) { this.dataOraRilevamento = v; }
    public LocalDateTime getDataOraInizioStimata() { return dataOraInizioStimata; }
    public void setDataOraInizioStimata(LocalDateTime v) { this.dataOraInizioStimata = v; }
    public String getServizioImpattato() { return servizioImpattato; }
    public void setServizioImpattato(String v) { this.servizioImpattato = v; }
    public String getDescrizioneSintetica() { return descrizioneSintetica; }
    public void setDescrizioneSintetica(String v) { this.descrizioneSintetica = v; }
    public Valutazione getSospettoAttoMalevolo() { return sospettoAttoMalevolo; }
    public void setSospettoAttoMalevolo(Valutazione v) { this.sospettoAttoMalevolo = v; }
    public Valutazione getPossibileImpattoTransfrontaliero() { return possibileImpattoTransfrontaliero; }
    public void setPossibileImpattoTransfrontaliero(Valutazione v) { this.possibileImpattoTransfrontaliero = v; }
    public String getValutazioneImpatto() { return valutazioneImpatto; }
    public void setValutazioneImpatto(String v) { this.valutazioneImpatto = v; }
    public Integer getUtentiImpattati() { return utentiImpattati; }
    public void setUtentiImpattati(Integer v) { this.utentiImpattati = v; }
    public Integer getDurataInterruzioneMinuti() { return durataInterruzioneMinuti; }
    public void setDurataInterruzioneMinuti(Integer v) { this.durataInterruzioneMinuti = v; }
    public StatoIncidente getStatoIncidente() { return statoIncidente; }
    public void setStatoIncidente(StatoIncidente v) { this.statoIncidente = v; }
    public LocalDateTime getDataOraRisoluzione() { return dataOraRisoluzione; }
    public void setDataOraRisoluzione(LocalDateTime v) { this.dataOraRisoluzione = v; }
    public String getIndicatoriCompromissione() { return indicatoriCompromissione; }
    public void setIndicatoriCompromissione(String v) { this.indicatoriCompromissione = v; }
    public String getMisureContenimento() { return misureContenimento; }
    public void setMisureContenimento(String v) { this.misureContenimento = v; }
    public Valutazione getDatiPersonaliCoinvolti() { return datiPersonaliCoinvolti; }
    public void setDatiPersonaliCoinvolti(Valutazione v) { this.datiPersonaliCoinvolti = v; }
    public String getDescrizioneDettagliata() { return descrizioneDettagliata; }
    public void setDescrizioneDettagliata(String v) { this.descrizioneDettagliata = v; }
    public String getCausaOriginaria() { return causaOriginaria; }
    public void setCausaOriginaria(String v) { this.causaOriginaria = v; }
    public String getMisureAttenuazioneAdottate() { return misureAttenuazioneAdottate; }
    public void setMisureAttenuazioneAdottate(String v) { this.misureAttenuazioneAdottate = v; }
    public String getMisureAttenuazioneInCorso() { return misureAttenuazioneInCorso; }
    public void setMisureAttenuazioneInCorso(String v) { this.misureAttenuazioneInCorso = v; }
    public String getImpattoTransfrontalieroDescrizione() { return impattoTransfrontalieroDescrizione; }
    public void setImpattoTransfrontalieroDescrizione(String v) { this.impattoTransfrontalieroDescrizione = v; }
    public String getRiferimentoNotificaGarante() { return riferimentoNotificaGarante; }
    public void setRiferimentoNotificaGarante(String v) { this.riferimentoNotificaGarante = v; }
    public String getLezioniApprese() { return lezioniApprese; }
    public void setLezioniApprese(String v) { this.lezioniApprese = v; }
    public String getNoteAggiuntive() { return noteAggiuntive; }
    public void setNoteAggiuntive(String v) { this.noteAggiuntive = v; }
}
