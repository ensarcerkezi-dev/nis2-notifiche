# Rapporto dell'ultima build

- Data: 14/11/2026 11:30
- Versione del codice (commit): `e5b9c58` (con modifiche non ancora registrate a src o pom.xml)
- Java: Debian 21.0.13
- Sistema: Linux amd64
- Comando: `./mvnw clean verify`

| Classe di test | Test | Falliti | Errori | Saltati | Tempo (s) |
|---|---:|---:|---:|---:|---:|
| ConcurrentRegistrationIT | 1 | 0 | 0 | 0 | 0.75 |
| DeadlineServiceTest | 6 | 0 | 0 | 0 | 0.25 |
| FieldMatrixTest | 2 | 0 | 0 | 0 | 0.22 |
| HttpContractIT | 2 | 0 | 0 | 0 | 7.24 |
| IncompleteDocumentRejectionIT | 4 | 0 | 0 | 0 | 4.11 |
| JsonSchemaValidationIT | 1 | 0 | 0 | 0 | 1.33 |
| LifecycleRulesIT | 5 | 0 | 0 | 0 | 1.85 |
| ReclassificationScenarioIT | 1 | 0 | 0 | 0 | 35.22 |
| RuleBoundaryIT | 1 | 0 | 0 | 0 | 0.08 |
| SchemaDocumentationIT | 1 | 0 | 0 | 0 | 0.50 |
| SecurityConfigTest | 3 | 0 | 0 | 0 | 0.75 |
| SecurityHardeningIT | 8 | 0 | 0 | 0 | 4.61 |
| SignificanceEngineTest | 16 | 0 | 0 | 0 | 0.09 |
| SignificanceThresholdIT | 3 | 0 | 0 | 0 | 0.42 |
| TaxonomyCountIT | 3 | 0 | 0 | 0 | 0.33 |
| WebLayerIT | 2 | 0 | 0 | 0 | 1.85 |
| **Totale** | **59** | **0** | **0** | **0** | 59.60 |

Copertura del codice applicativo (JaCoCo, 101 classi): righe 83.8% (1602/1911), diramazioni 75.4% (514/682), metodi 80.8% (535/662).

Esito: **BUILD SUPERATA**
