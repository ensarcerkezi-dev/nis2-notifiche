| Sezione | Campo | Etichetta | PN (24h) | NT (72h) | RF (1 mese) | Note |
|---|---|---|:-:|:-:|:-:|---|
| A. Soggetto notificante | `denominazioneSoggetto` | Denominazione del soggetto | O | O | O | bloccato dopo il primo invio |
| A. Soggetto notificante | `codiceFiscaleSoggetto` | Codice fiscale del soggetto | O | O | O | bloccato dopo il primo invio |
| A. Soggetto notificante | `tipologiaSoggetto` | Tipologia di soggetto | O | O | O | bloccato dopo il primo invio |
| A. Soggetto notificante | `settore` | Settore / sottosettore | O | O | O | bloccato dopo il primo invio |
| A. Soggetto notificante | `referenteNome` | Referente CSIRT - nome | O | O | O |  |
| A. Soggetto notificante | `referenteEmail` | Referente CSIRT - e-mail | O | O | O |  |
| A. Soggetto notificante | `referenteTelefono` | Referente CSIRT - telefono | O | O | O |  |
| B. Evento | `dataOraConoscenza` | Data/ora di conoscenza dell'incidente significativo | O | O | O | bloccato dopo il primo invio |
| B. Evento | `dataOraRilevamento` | Data/ora di rilevamento | F | O | O |  |
| B. Evento | `dataOraInizioStimata` | Data/ora stimata di inizio | - | F | O |  |
| B. Evento | `servizioImpattato` | Servizio impattato | O | O | O | bloccato dopo il primo invio |
| B. Evento | `descrizioneSintetica` | Descrizione sintetica | O | O | O |  |
| B. Evento | `sospettoAttoMalevolo` | Sospetto di atti illegittimi o malevoli | O | O | O |  |
| B. Evento | `possibileImpattoTransfrontaliero` | Possibile impatto transfrontaliero | O | O | O |  |
| B. Evento | `noteAggiuntive` | Note aggiuntive | F | F | F |  |
| C. Valutazione e impatto | `valutazioneImpatto` | Valutazione iniziale di gravita' e impatto | - | O | O |  |
| C. Valutazione e impatto | `utentiImpattati` | Utenti impattati | - | O | O |  |
| C. Valutazione e impatto | `durataInterruzioneMinuti` | Durata dell'interruzione (minuti) | - | O | O |  |
| C. Valutazione e impatto | `statoIncidente` | Stato dell'incidente | - | O | O |  |
| C. Valutazione e impatto | `dataOraRisoluzione` | Data/ora di risoluzione | - | C | C | C: se statoIncidente = RISOLTO |
| C. Valutazione e impatto | `indicatoriCompromissione` | Indicatori di compromissione (IoC) | - | F | F |  |
| C. Valutazione e impatto | `misureContenimento` | Misure di contenimento adottate | - | O | F |  |
| C. Valutazione e impatto | `datiPersonaliCoinvolti` | Coinvolgimento di dati personali | - | O | O |  |
| D. Relazione finale | `descrizioneDettagliata` | Descrizione dettagliata (gravita' e impatto) | - | - | O |  |
| D. Relazione finale | `causaOriginaria` | Tipo di minaccia o causa originaria | - | - | O |  |
| D. Relazione finale | `misureAttenuazioneAdottate` | Misure di attenuazione adottate | - | - | O |  |
| D. Relazione finale | `misureAttenuazioneInCorso` | Misure di attenuazione in corso | - | - | O |  |
| D. Relazione finale | `impattoTransfrontalieroDescrizione` | Impatto transfrontaliero (descrizione) | - | - | C | C: se possibileImpattoTransfrontaliero = SI |
| D. Relazione finale | `riferimentoNotificaGarante` | Estremi notifica al Garante privacy | - | - | C | C: se datiPersonaliCoinvolti = SI |
| D. Relazione finale | `lezioniApprese` | Lezioni apprese | - | - | F |  |
| E. Classificazione | `classificazione.fattispecie` | Fattispecie di incidente significativo di base (IS-ACN) | O | O | O |  |
| E. Classificazione | `classificazione.BC:IM` | TC-ACN BC:IM - Impatto (almeno un valore) | F | O | O |  |
| E. Classificazione | `classificazione.BC:SE` | TC-ACN BC:SE - Gravita' (valore singolo) | F | O | O |  |
| E. Classificazione | `classificazione.BC:RO` | TC-ACN BC:RO - Causa originaria | F | F | O |  |
| E. Classificazione | `classificazione.TT` | TC-ACN TT - Tipo di minaccia (almeno un valore) | F | F | O |  |
| E. Classificazione | `classificazione.nota-OT` | Nota esplicativa per valori 'other' (OT) | C | C | C | C: se selezionato un valore *:OT |

Legenda: O = obbligatorio; C = condizionale; F = facoltativo; - = non previsto.
