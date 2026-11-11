# Rapporto dell'ultima build

- Data: 28/10/2026 21:15
- Versione del codice (commit): `6afbcd1`
- Java: Picked up JAVA_TOOL_OPTIONS: -Djavax.net.ssl.trustStore=/etc/ssl/certs/java/cacerts -Djavax.net.ssl.trustStoreType=JKS -Dhttps.proxyHost=127.0.0.1 -Dhttps.proxyPort=44811 -Dhttp.nonProxyHosts=localhost|127.0.0.1|::1|127.*|0.*|::|169.254.*|api.anthropic.com|api-staging.anthropic.com|api-pr-preview.anthropic.com|mcp-proxy.anthropic.com|mcp-proxy-staging.anthropic.com|registry.npmjs.org|jsr.io|npm.jsr.io|pypi.org|files.pythonhosted.org|index.crates.io|proxy.golang.org|host.docker.internal|10.*|172.16.*|172.17.*|172.18.*|172.19.*|172.20.*|172.21.*|172.22.*|172.23.*|172.24.*|172.25.*|172.26.*|172.27.*|172.28.*|172.29.*|172.30.*|172.31.*|192.168.*|100.64.0.0/10|*.svc.cluster.local|*.svc.cluster.local -Djdk.http.auth.tunneling.disabledSchemes= -Djdk.http.auth.proxying.disabledSchemes=
- Maven: Apache Maven 3.9.11 (3e54c93a704957b63ee3494413a2b544fd3d825b)
- Sistema: Linux 6.18.44-fc-v180
- Comando: `mvn clean verify`

| Classe di test | Test | Falliti | Errori | Saltati | Tempo (s) |
|---|---:|---:|---:|---:|---:|
| DeadlineServiceTest | 6 | 0 | 0 | 0 | 0.04 |
| FieldMatrixTest | 2 | 0 | 0 | 0 | 0.05 |
| IncompleteDocumentRejectionIT | 4 | 0 | 0 | 0 | 1.79 |
| ReclassificationScenarioIT | 1 | 0 | 0 | 0 | 13.80 |
| RuleBoundaryIT | 1 | 0 | 0 | 0 | 0.04 |
| SchemaDocumentationIT | 1 | 0 | 0 | 0 | 0.10 |
| SignificanceEngineTest | 16 | 0 | 0 | 0 | 0.31 |
| SignificanceThresholdIT | 3 | 0 | 0 | 0 | 0.21 |
| TaxonomyCountIT | 2 | 0 | 0 | 0 | 0.06 |
| WebLayerIT | 2 | 0 | 0 | 0 | 2.28 |
| **Totale** | **38** | **0** | **0** | **0** | 18.68 |

Esito: **BUILD SUPERATA**
