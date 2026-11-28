# Verifica della tassonomia ACN alla data di consegna

Verifica eseguita in anticipo rispetto alla fase F10 (28/11/2026) e da riconfermare il 15/02/2027.
Il PDF ufficiale scaricato e' conservato in questa cartella come ACN_Tassonomia_Cyber_CLEAR_2026-11-28.pdf.

## 1. Documento ufficiale verificato
| Voce | Valore |
|---|---|
| Data della verifica | 28/11/2026 |
| URL consultato | https://www.acn.gov.it/portale/documents/20119/552690/ACN_Tassonomia_Cyber_CLEAR.pdf |
| Versione/data riportata nel documento | v2.0, novembre 2025 (v1.0: novembre 2024) |
| Impronta SHA-256 del PDF scaricato | 13BA8BC27AAA56737F823392A3246461D5393F1B4F325E8109506267451E682B |
| Determinazione sulle specifiche di base vigente (IS-1..IS-4) | n. 379907/2025 confermata? [x] si [ ] no |
| Determinazioni successive rilevanti (termini, Portale ACN, referente CSIRT) | n. 127434/2026 e n. 127437/2026 confermate? [x] si [ ] no |

## 2. Controlli automatici (eseguiti da `mvn verify`)
| Controllo | Evidenza | Esito |
|---|---|---|
| Conteggio 4 macrocategorie / 21 predicati / 219 valori | docs/generated/conteggio-tassonomia.txt | [x] OK |
| Formato dei codici, coerenza padre-figlio, etichette non vuote | docs/generated/verifica-tassonomia.txt | [x] OK |
| Nota obbligatoria esattamente sui valori "other" (OT e OTH) | idem | [x] OK |
| Valori non selezionabili e predicati a valore singolo = tabella discrepanze | idem | [x] OK |
| Voci DUPLICAZIONE e OMONIMIA = sovrapposizioni di denominazione rilevate sui dati | docs/generated/verifica-discrepanze.txt | [x] OK |

## 3. Controlli manuali sul PDF ufficiale
| Controllo | Metodo | Esito / note |
|---|---|---|
| Conteggi dichiarati nel documento (macrocategorie, predicati, valori) | lettura della cronologia delle versioni e delle sezioni 3.1-3.4 | v2.0: 4 / 21 / 219 (la v1.0, novembre 2024, dichiarava 4 / 22 / 144) |
| Codici e denominazioni inglesi dei 21 predicati | confronto con tc-acn-acq-20261128/nodes.csv | 21/21 coincidenti (estrazione dal testo del PDF) |
| Codici e denominazioni dei 219 valori | confronto con tc-acn-acq-20261128/nodes.csv | 219/219 coincidenti (estrazione dal testo del PDF) |
| Nuovi valori o valori eliminati | confronto v1.0 -> v2.0 | Involved Asset ampliato da 17 a 98 valori e riorganizzato in sotto-predicati; "Operating system" assorbito come sotto-predicato SW-OS; nessun altro valore eliminato |
| Le 17 discrepanze sono ancora pertinenti | rilettura di discrepancies.csv | aggiornate alla v2.0 (17 voci, incluse RISTRUTTURAZIONE e VERSIONE) |

## 4. Esito
- [ ] Tassonomia invariata.
- [x] Tassonomia cambiata: nuova cartella src/main/resources/taxonomy/tc-acn-acq-20261128 (manifest con data di acquisizione
      28/11/2026 e expectedCounts 4/21/219), tabella delle discrepanze aggiornata a 17 voci, mvn verify per rigenerare le
      evidenze, numeri aggiornati nell'elaborato. La v1.0 resta caricata per le classificazioni gia' registrate.

Riconferma alla consegna (15/02/2027): ________________________________________________________________
