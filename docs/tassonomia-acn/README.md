# Copia della tassonomia vigente

- **Documento ufficiale**: Agenzia per la Cybersicurezza Nazionale, *La Tassonomia Cyber dell'ACN* (TC-ACN), TLP:CLEAR
- **URL**: https://www.acn.gov.it/portale/documents/20119/552690/ACN_Tassonomia_Cyber_CLEAR.pdf
- **Versione vigente**: 2.0 (novembre 2025): 4 macrocategorie, 21 predicati, 219 valori (con i sotto-predicati di
  Involved Asset codificati nei codici dei valori, es. AC:IN_SW-OS_FW)
- **Data di acquisizione**: 28/11/2026 (PDF ufficiale archiviato come ACN_Tassonomia_Cyber_CLEAR_2026-11-28.pdf)
- **Struttura caricata** (query di conteggio, docs/generated/conteggio-tassonomia.txt): 4 / 21 / 219
- Cartella dei dati: src/main/resources/taxonomy/tc-acn-acq-20261128 (manifest, nodes.csv con 244 nodi,
  discrepancies.csv con 17 voci). La versione precedente (v1.0, novembre 2024, 4/22/144, acquisita il 28/10/2026)
  resta caricata: le classificazioni gia' registrate continuano a puntare alla versione con cui sono state effettuate.

## Stato delle verifiche

| Data | Verifica | Esito |
|---|---|---|
| 28/10/2026 | Acquisizione e trascrizione della v1.0 del documento (4/22/144) | prima versione caricata |
| 11/11/2026 | Revisione del progetto: controllo automatico delle denominazioni (TaxonomyCountIT) e confronto con il namespace acn del repository MISP | tabella delle discrepanze portata da 12 a 14 voci |
| 28/11/2026 | Verifica sul PDF ufficiale vigente (fase F10 anticipata): rilevata la v2.0 (novembre 2025, 4/21/219); caricata la nuova versione senza modifiche al codice; discrepanze aggiornate a 17 voci; modulo verifica.md compilato | v2.0 attiva |
| 15/02/2027 | Riconferma alla consegna sul PDF ufficiale (modulo verifica.md) | da compilare |

Fattispecie di incidente significativo di base (schema IS-ACN): Determinazione ACN n. 379907/2025
(allegati 3 e 4), applicabile dal 15/01/2026: IS-1 riservatezza, IS-2 integrita', IS-3 livelli di servizio,
IS-4 accesso non autorizzato (solo soggetti essenziali).

Aggiornamenti normativi successivi alla Det. 379907/2025, verificati l'11/11/2026 e che non modificano ne' la
TC-ACN ne' le fattispecie IS-1..IS-4:
- Det. ACN n. 127434 del 13/04/2026: per i soggetti inseriti nell'elenco NIS nel corso del 2026 l'obbligo di
  notifica degli incidenti significativi di base decorre dal 1/01/2027;
- Det. ACN n. 127437 del 13/04/2026 (sostituisce la n. 379887/2025 su Portale ACN e servizi NIS): il referente
  CSIRT e' designato dal punto di contatto, che puo' notificare in sua vece solo in via eccezionale.
