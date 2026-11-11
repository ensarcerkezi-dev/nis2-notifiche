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
