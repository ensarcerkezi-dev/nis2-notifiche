# Copia della tassonomia vigente

- **Documento ufficiale**: Agenzia per la Cybersicurezza Nazionale, *La Tassonomia Cyber dell'ACN* (TC-ACN), TLP:CLEAR
- **URL**: https://www.acn.gov.it/portale/documents/20119/552690/ACN_Tassonomia_Cyber_CLEAR.pdf
- **Data di acquisizione**: 28/10/2026
- **Struttura dichiarata dal documento**: 4 macrocategorie, 22 predicati, 144 valori
- **Struttura caricata** (query di conteggio, `docs/generated/conteggio-tassonomia.txt`): 4 / 22 / 144
- `TC-ACN_acquisita_2026-10-28.csv`: trascrizione integrale di codici e denominazioni ufficiali (inglese) con traduzione di lavoro italiana.

**Da fare prima della consegna (15/02/2027)**: scaricare dal portale ACN il PDF ufficiale vigente a quella data,
salvarlo in questa cartella come `ACN_Tassonomia_Cyber_CLEAR_<data>.pdf` e verificare che la struttura
coincida (4/22/144). In caso di nuova versione, aggiungere una cartella in `taxonomy-updates/`
(nessuna modifica al codice) e rigenerare gli artefatti con `mvn verify`.

Fattispecie di incidente significativo di base (schema IS-ACN): Determinazione ACN n. 379907/2025
(allegati 3 e 4), applicabile dal 15/01/2026: IS-1 riservatezza, IS-2 integrita', IS-3 livelli di servizio,
IS-4 accesso non autorizzato (solo soggetti essenziali).

## Stato delle verifiche

| Data | Verifica | Esito |
|---|---|---|
| 28/10/2026 | Acquisizione e trascrizione del documento ufficiale | 4 / 22 / 144 |
| 11/11/2026 | Revisione del progetto: controllo automatico delle denominazioni (`TaxonomyCountIT`) e confronto con il namespace `acn` del repository MISP per le sole sovrapposizioni valore/predicato | Individuata una terza duplicazione (TT:IG:SO / TT:SO) e due omonimie fra macrocategorie (BC:IM:AV, BC:IM:DE): tabella delle discrepanze portata da 12 a 14 voci; corrette quattro righe in cui adattamento e motivazione erano fusi per un separatore errato |
| ____/____/______ | Verifica alla data di consegna sul PDF ufficiale (modulo `verifica.md`) | da compilare |

Aggiornamenti normativi successivi alla Det. 379907/2025, verificati l'11/11/2026 e che non modificano ne' la
TC-ACN ne' le fattispecie IS-1..IS-4:
- Det. ACN n. 127434 del 13/04/2026: per i soggetti inseriti nell'elenco NIS nel corso del 2026 l'obbligo di
  notifica degli incidenti significativi di base decorre dal 1/01/2027;
- Det. ACN n. 127437 del 13/04/2026 (sostituisce la n. 379887/2025 su Portale ACN e servizi NIS): il referente
  CSIRT e' designato dal punto di contatto, che puo' notificare in sua vece solo in via eccezionale.
