# Rapporto dell'ultima build

- Data: 29/11/2026 00:26
- Versione del codice (commit): `d72488a` (con modifiche non ancora registrate a src o pom.xml)
- Java: Eclipse Adoptium 21.0.13.1
- Sistema: Windows 11 amd64
- Comando: `./mvnw clean verify`

| Classe di test | Test | Falliti | Errori | Saltati | Tempo (s) |
|---|---:|---:|---:|---:|---:|
| ConcurrentRegistrationIT | 1 | 0 | 0 | 0 | 0.91 |
| DeadlineServiceTest | 6 | 0 | 0 | 0 | 0.07 |
| FieldMatrixTest | 2 | 0 | 0 | 0 | 0.10 |
| FinalReportDeadlineIT | 2 | 0 | 0 | 0 | 5.45 |
| HttpContractIT | 2 | 0 | 0 | 0 | 26.67 |
| ImmutabilityDeleteIT | 1 | 0 | 0 | 0 | 1.77 |
| IncompleteDocumentRejectionIT | 4 | 0 | 0 | 0 | 8.50 |
| JsonSchemaValidationIT | 1 | 0 | 0 | 0 | 3.79 |
| LifecycleRulesIT | 6 | 0 | 0 | 0 | 8.23 |
| ReclassificationScenarioIT | 1 | 0 | 0 | 0 | 71.80 |
| RuleBoundaryIT | 1 | 0 | 0 | 0 | 0.18 |
| SchemaDocumentationIT | 1 | 0 | 0 | 0 | 1.79 |
| SecurityConfigTest | 3 | 0 | 0 | 0 | 1.25 |
| SecurityHardeningIT | 8 | 0 | 0 | 0 | 11.26 |
| SignificanceEngineTest | 16 | 0 | 0 | 0 | 0.31 |
| SignificanceThresholdIT | 3 | 0 | 0 | 0 | 1.25 |
| TaxonomyCountIT | 3 | 0 | 0 | 0 | 0.95 |
| WebLayerIT | 2 | 0 | 0 | 0 | 4.31 |
| **Totale** | **63** | **0** | **0** | **0** | 148.59 |

Copertura del codice applicativo (JaCoCo, 101 classi): righe 84.4% (1617/1915), diramazioni 76.3% (522/684), metodi 81.7% (541/662).

Esito: **BUILD SUPERATA**
