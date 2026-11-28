# Traccia di esecuzione - scenario di riclassificazione tardiva

Generata automaticamente da `ReclassificationScenarioIT` (PostgreSQL reale, orologio simulato). Orari nel fuso Europe/Rome. Hash = primi 16 caratteri dello SHA-256 del JSON congelato.

| Passo | Istante | Azione | Stato incidente | Documenti (id versione: stato, rev. classificazione, hash) |
|---|---|---|---|---|
| 1 | 10/11/2026 08:40 | Registrazione evento VOP (47 min, 38% richieste fallite): regola R08 soddisfatta, flusso attivato | FLUSSO_ATTIVO | `INC-2026-0001/PN/v1`: BOZZA, rev. - |
| 2 | 10/11/2026 09:00 | Classificazione iniziale rev. 1: IS-3 (DDoS, disponibilita') | FLUSSO_ATTIVO | `INC-2026-0001/PN/v1`: BOZZA, rev. 1 |
| 3 | 10/11/2026 14:00 | Trasmissione pre-notifica (T+5h20m, termine 24h) | PRENOTIFICATO | `INC-2026-0001/PN/v1`: TRASMESSO, rev. 1, e2e02ef733277781<br>`INC-2026-0001/NT/v1`: BOZZA, rev. 1 |
| 4 | 12/11/2026 11:00 | Trasmissione notifica (T+50h20m, termine 72h); aperta bozza relazione finale | NOTIFICATO | `INC-2026-0001/PN/v1`: TRASMESSO, rev. 1, e2e02ef733277781<br>`INC-2026-0001/NT/v1`: TRASMESSO, rev. 1, e2859a869c3ea750<br>`INC-2026-0001/RF/v1`: BOZZA, rev. 1 |
| 5 | 19/11/2026 08:40 | Analisi forense: perdita di riservatezza e accesso non autorizzato (R04, R06 soddisfatte) | NOTIFICATO | `INC-2026-0001/PN/v1`: TRASMESSO, rev. 1, e2e02ef733277781<br>`INC-2026-0001/NT/v1`: TRASMESSO, rev. 1, e2859a869c3ea750<br>`INC-2026-0001/RF/v1`: BOZZA, rev. 1 |
| 6 | 19/11/2026 09:10 | RICLASSIFICAZIONE TARDIVA rev. 1 -> rev. 2 (IS-1, IS-3, IS-4): bozza RF v1 sostituita da RF v2 | NOTIFICATO | `INC-2026-0001/PN/v1`: TRASMESSO, rev. 1, e2e02ef733277781<br>`INC-2026-0001/NT/v1`: TRASMESSO, rev. 1, e2859a869c3ea750<br>`INC-2026-0001/RF/v1`: SOSTITUITO, rev. 1<br>`INC-2026-0001/RF/v2`: BOZZA, rev. 2 |
| 7 | 19/11/2026 09:10 | Tentativi di modifica di NT v1 (servizio e SQL diretto) e della rev. 1: RIFIUTATI | NOTIFICATO | `INC-2026-0001/PN/v1`: TRASMESSO, rev. 1, e2e02ef733277781<br>`INC-2026-0001/NT/v1`: TRASMESSO, rev. 1, e2859a869c3ea750<br>`INC-2026-0001/RF/v1`: SOSTITUITO, rev. 1<br>`INC-2026-0001/RF/v2`: BOZZA, rev. 2 |
| 8 | 30/11/2026 08:40 | Trasmissione relazione finale v2 con sezione di riclassificazione; incidente CHIUSO | CHIUSO | `INC-2026-0001/PN/v1`: TRASMESSO, rev. 1, e2e02ef733277781<br>`INC-2026-0001/NT/v1`: TRASMESSO, rev. 1, e2859a869c3ea750<br>`INC-2026-0001/RF/v1`: SOSTITUITO, rev. 1<br>`INC-2026-0001/RF/v2`: TRASMESSO, rev. 2, 9254ed3131c8338d |

## Stato dei documenti PRIMA della riclassificazione

| Identificativo di versione | Adempimento | Stato | Rev. classificazione | Trasmesso | SHA-256 JSON | Sostituito da |
|---|---|---|---|---|---|---|
| `INC-2026-0001/PN/v1` | Pre-notifica | TRASMESSO | 1 | 10/11/2026 14:00 | `e2e02ef7332777814efb65ea4842f27fc421f35933ad3a00e2ed879ffb9daf48` | - |
| `INC-2026-0001/NT/v1` | Notifica di incidente | TRASMESSO | 1 | 12/11/2026 11:00 | `e2859a869c3ea750df5a1ae66ae22e33db305fef5954de796122b22f21e8b1ed` | - |
| `INC-2026-0001/RF/v1` | Relazione finale | BOZZA | 1 | - | - | - |

## Stato dei documenti DOPO la riclassificazione

| Identificativo di versione | Adempimento | Stato | Rev. classificazione | Trasmesso | SHA-256 JSON | Sostituito da |
|---|---|---|---|---|---|---|
| `INC-2026-0001/PN/v1` | Pre-notifica | TRASMESSO | 1 | 10/11/2026 14:00 | `e2e02ef7332777814efb65ea4842f27fc421f35933ad3a00e2ed879ffb9daf48` | - |
| `INC-2026-0001/NT/v1` | Notifica di incidente | TRASMESSO | 1 | 12/11/2026 11:00 | `e2859a869c3ea750df5a1ae66ae22e33db305fef5954de796122b22f21e8b1ed` | - |
| `INC-2026-0001/RF/v1` | Relazione finale | SOSTITUITO | 1 | - | - | `INC-2026-0001/RF/v2` |
| `INC-2026-0001/RF/v2` | Relazione finale | BOZZA | 2 | - | - | - |

## Stato finale

| Identificativo di versione | Adempimento | Stato | Rev. classificazione | Trasmesso | SHA-256 JSON | Sostituito da |
|---|---|---|---|---|---|---|
| `INC-2026-0001/PN/v1` | Pre-notifica | TRASMESSO | 1 | 10/11/2026 14:00 | `e2e02ef7332777814efb65ea4842f27fc421f35933ad3a00e2ed879ffb9daf48` | - |
| `INC-2026-0001/NT/v1` | Notifica di incidente | TRASMESSO | 1 | 12/11/2026 11:00 | `e2859a869c3ea750df5a1ae66ae22e33db305fef5954de796122b22f21e8b1ed` | - |
| `INC-2026-0001/RF/v1` | Relazione finale | SOSTITUITO | 1 | - | - | `INC-2026-0001/RF/v2` |
| `INC-2026-0001/RF/v2` | Relazione finale | TRASMESSO | 2 | 30/11/2026 08:40 | `9254ed3131c8338d3a6427a3735fd613da2011c7ab900de2f0b1a989a1edacc6` | - |

## Sezione di riclassificazione della relazione finale (JSON)

```json
[ {
  "daRevisione" : 1,
  "classificazionePrecedente" : "IS-3 | BC:IM_AV, BC:RO_MA, BC:SE_ME, BC:VG_IT, TT:AV_DD, AC:IN_SW-AP_WO, AC:OU_IM",
  "aRevisione" : 2,
  "classificazioneNuova" : "IS-1,IS-3,IS-4 | BC:IM_AP, BC:IM_AV, BC:IM_DX, BC:RO_MA, BC:SE_HI, BC:VG_IT, TT:AV_DD, TT:DE_FI, TT:DE_PD, TT:VU_N-, TA:AM_PR, TA:AD_CR, AC:IN_SW-AP_WO, AC:OU_ST, AC:VE_EV",
  "momento" : "2026-11-19T09:10+01:00",
  "motivazione" : "Analisi forense (giorno 9): il DDoS ha mascherato lo sfruttamento di una vulnerabilita' n-day del componente di matching VOP con esfiltrazione di coppie IBAN-nominativo; riqualificazione in IS-1 e IS-4",
  "autore" : "referente",
  "successivaAllaNotifica72h" : true,
  "documentiGiaTrasmessiImmutati" : [ "INC-2026-0001/PN/v1", "INC-2026-0001/NT/v1" ]
} ]
```

## Registro di audit

| Istante | Attore | Evento | Dettagli |
|---|---|---|---|
| 10/11/2026 08:40 | operatore | REGISTRAZIONE | Evento registrato sul servizio VOP |
| 10/11/2026 08:40 | operatore | FLUSSO_ATTIVATO | Regole soddisfatte: R08_VOP_DEGRADO; fattispecie suggerite: IS-3 |
| 10/11/2026 08:40 | sistema | BOZZA_CREATA | INC-2026-0001/PN/v1 precompilata dai dati dell'evento |
| 10/11/2026 09:00 | referente | CLASSIFICAZIONE | rev. 1 [IS-3 / BC:IM_AV, BC:RO_MA, BC:SE_ME, BC:VG_IT, TT:AV_DD, AC:IN_SW-AP_WO, AC:OU_IM]; motivazione: Triage SOC: attacco DDoS volumetrico sul front-end del servizio VOP |
| 10/11/2026 14:00 | operatore | BOZZA_SALVATA | INC-2026-0001/PN/v1 |
| 10/11/2026 14:00 | referente | TRASMISSIONE | INC-2026-0001/PN/v1 trasmesso nei termini; sha256(json)=e2e02ef7332777814efb65ea4842f27fc421f35933ad3a00e2ed879ffb9daf48 |
| 10/11/2026 14:00 | sistema | BOZZA_CREATA | INC-2026-0001/NT/v1 precompilata da Pre-notifica |
| 12/11/2026 11:00 | operatore | BOZZA_SALVATA | INC-2026-0001/NT/v1 |
| 12/11/2026 11:00 | referente | TRASMISSIONE | INC-2026-0001/NT/v1 trasmesso nei termini; sha256(json)=e2859a869c3ea750df5a1ae66ae22e33db305fef5954de796122b22f21e8b1ed |
| 12/11/2026 11:00 | sistema | BOZZA_CREATA | INC-2026-0001/RF/v1 precompilata da Notifica di incidente |
| 19/11/2026 08:40 | operatore | AGGIORNAMENTO_GRANDEZZE | Grandezze di impatto aggiornate |
| 19/11/2026 08:40 | operatore | VALUTAZIONE | Confermata la significativita': R04_RISERVATEZZA, R06_ACCESSO_NON_AUTORIZZATO, R08_VOP_DEGRADO |
| 19/11/2026 09:10 | referente | BOZZA_SOSTITUITA | INC-2026-0001/RF/v1 -> INC-2026-0001/RF/v2 (classificazione rev. 2) |
| 19/11/2026 09:10 | referente | RICLASSIFICAZIONE_TARDIVA | rev. 1 [IS-3 / BC:IM_AV, BC:RO_MA, BC:SE_ME, BC:VG_IT, TT:AV_DD, AC:IN_SW-AP_WO, AC:OU_IM] -> rev. 2 [IS-1,IS-3,IS-4 / BC:IM_AP, BC:IM_AV, BC:IM_DX, BC:RO_MA, BC:SE_HI, BC:VG_IT, TT:AV_DD, TT:DE_FI, TT:DE_PD, TT:VU_N-, TA:AM_PR, TA:AD_CR, AC:IN_SW-AP_WO, AC:OU_ST, AC:VE_EV]; motivazione: Analisi forense (giorno 9): il DDoS ha mascherato lo sfruttamento di una vulnerabilita' n-day del componente di matching VOP con esfiltrazione di coppie IBAN-nominativo; riqualificazione in IS-1 e IS-4 |
| 30/11/2026 08:40 | operatore | BOZZA_SALVATA | INC-2026-0001/RF/v2 |
| 30/11/2026 08:40 | referente | TRASMISSIONE | INC-2026-0001/RF/v2 trasmesso nei termini; sha256(json)=9254ed3131c8338d3a6427a3735fd613da2011c7ab900de2f0b1a989a1edacc6 |
