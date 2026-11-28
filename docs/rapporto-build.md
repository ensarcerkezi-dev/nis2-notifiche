# Rapporto dell'ultima build

- Data: 29/11/2026 00:05
- Versione del codice (commit): `a08122d` (con modifiche non ancora registrate a src o pom.xml)
- Java: Eclipse Adoptium 21.0.13.1
- Sistema: Windows 11 amd64
- Comando: `./mvnw clean verify`

| Classe di test | Test | Falliti | Errori | Saltati | Tempo (s) |
|---|---:|---:|---:|---:|---:|
| ConcurrentRegistrationIT | 1 | 0 | 0 | 0 | 1.03 |
| DeadlineServiceTest | 6 | 0 | 0 | 0 | 0.05 |
| FieldMatrixTest | 2 | 0 | 0 | 0 | 0.10 |
| FinalReportDeadlineIT | 2 | 0 | 0 | 0 | 6.00 |
| HttpContractIT | 2 | 0 | 0 | 0 | 26.28 |
| ImmutabilityDeleteIT | 1 | 0 | 0 | 0 | 1.71 |
| IncompleteDocumentRejectionIT | 4 | 0 | 0 | 0 | 8.62 |
| JsonSchemaValidationIT | 1 | 0 | 0 | 0 | 3.72 |
| LifecycleRulesIT | 6 | 0 | 0 | 0 | 7.66 |
| ReclassificationScenarioIT | 1 | 0 | 0 | 0 | 69.71 |
| RuleBoundaryIT | 1 | 0 | 0 | 0 | 0.17 |
| SchemaDocumentationIT | 1 | 0 | 0 | 0 | 1.94 |
| SecurityConfigTest | 3 | 0 | 0 | 0 | 1.27 |
| SecurityHardeningIT | 8 | 0 | 0 | 0 | 10.86 |
| SignificanceEngineTest | 16 | 0 | 0 | 0 | 0.18 |
| SignificanceThresholdIT | 3 | 0 | 0 | 0 | 0.91 |
| TaxonomyCountIT | 3 | 0 | 0 | 0 | 0.84 |
| WebLayerIT | 2 | 0 | 0 | 0 | 4.38 |
| **Totale** | **63** | **0** | **0** | **0** | 145.44 |

Copertura del codice applicativo (JaCoCo, 101 classi): righe 84.4% (1617/1915), diramazioni 76.3% (522/684), metodi 81.6% (540/662).

Esito: **BUILD SUPERATA**
