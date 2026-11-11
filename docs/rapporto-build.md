# Rapporto dell'ultima build

- Data: 11/11/2026 15:56
- Versione del codice (commit): `c6313e1` (con modifiche non ancora registrate a src o pom.xml)
- Java: Ubuntu 21.0.12.1
- Sistema: Linux amd64
- Comando: `./mvnw clean verify`

| Classe di test | Test | Falliti | Errori | Saltati | Tempo (s) |
|---|---:|---:|---:|---:|---:|
| ConcurrentRegistrationIT | 1 | 0 | 0 | 0 | 0.31 |
| DeadlineServiceTest | 6 | 0 | 0 | 0 | 0.03 |
| FieldMatrixTest | 2 | 0 | 0 | 0 | 0.06 |
| HttpContractIT | 2 | 0 | 0 | 0 | 4.14 |
| IncompleteDocumentRejectionIT | 4 | 0 | 0 | 0 | 2.10 |
| JsonSchemaValidationIT | 1 | 0 | 0 | 0 | 0.73 |
| LifecycleRulesIT | 5 | 0 | 0 | 0 | 1.23 |
| ReclassificationScenarioIT | 1 | 0 | 0 | 0 | 20.31 |
| RuleBoundaryIT | 1 | 0 | 0 | 0 | 0.05 |
| SchemaDocumentationIT | 1 | 0 | 0 | 0 | 0.12 |
| SecurityConfigTest | 3 | 0 | 0 | 0 | 0.57 |
| SecurityHardeningIT | 7 | 0 | 0 | 0 | 2.00 |
| SignificanceEngineTest | 16 | 0 | 0 | 0 | 0.09 |
| SignificanceThresholdIT | 3 | 0 | 0 | 0 | 0.16 |
| TaxonomyCountIT | 3 | 0 | 0 | 0 | 0.09 |
| WebLayerIT | 2 | 0 | 0 | 0 | 1.41 |
| **Totale** | **58** | **0** | **0** | **0** | 33.39 |

Copertura del codice applicativo (JaCoCo, 101 classi): righe 83.7% (1583/1892), diramazioni 75.3% (512/680), metodi 80.6% (528/655).

Esito: **BUILD SUPERATA**
