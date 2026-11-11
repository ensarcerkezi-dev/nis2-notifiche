# Verifica della tassonomia ACN alla data di consegna

Da compilare prima della consegna (fase F9, entro il 15/02/2027). Conservare il PDF ufficiale
scaricato in questa cartella come `ACN_Tassonomia_Cyber_CLEAR_<AAAA-MM-GG>.pdf`.

## 1. Documento ufficiale verificato
| Voce | Valore |
|---|---|
| Data della verifica | ____/____/______ |
| URL consultato | https://www.acn.gov.it/portale/documents/20119/552690/ACN_Tassonomia_Cyber_CLEAR.pdf |
| Versione/data riportata nel documento | __________________ |
| Impronta SHA-256 del PDF scaricato (`sha256sum`) | __________________ |
| Determinazione sulle specifiche di base vigente (IS-1..IS-4) | n. 379907/2025 confermata? [ ] si [ ] no, sostituita da ______ |

## 2. Controlli automatici (eseguiti da `mvn verify`)
| Controllo | Evidenza | Esito |
|---|---|---|
| Conteggio 4 macrocategorie / 22 predicati / 144 valori | `docs/generated/conteggio-tassonomia.txt` | [ ] OK |
| Formato dei codici, coerenza padre-figlio, etichette non vuote | `docs/generated/verifica-tassonomia.txt` | [ ] OK |
| Nota obbligatoria esattamente sui valori "other" | idem | [ ] OK |
| Valori non selezionabili e predicati a valore singolo = tabella discrepanze | idem | [ ] OK |

## 3. Controlli manuali sul PDF ufficiale
| Controllo | Metodo | Esito / note |
|---|---|---|
| Conteggi dichiarati nel documento (macrocategorie, predicati, valori) | lettura del capitolo introduttivo | |
| Codici e denominazioni inglesi dei 22 predicati | confronto con `TC-ACN_acquisita_2026-10-28.csv` | |
| Codici e denominazioni dei 144 valori | confronto riga per riga (BC, TT, TA, AC) | |
| Nuovi valori o valori eliminati | confronto | |
| Le 12 discrepanze sono ancora pertinenti | rilettura di `discrepancies.csv` | |

## 4. Esito
- [ ] Tassonomia invariata: nessuna modifica ai dati; la verifica e' documentata qui.
- [ ] Tassonomia cambiata: nuova cartella in `taxonomy-updates/` (manifest con nuova data di acquisizione e
      nuovi `expectedCounts`), eventuale aggiornamento delle discrepanze, `mvn verify` per rigenerare le evidenze,
      aggiornamento dei numeri nell'elaborato.

Firma: ______________________
