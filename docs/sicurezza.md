# Modello di sicurezza

L'applicazione tratta informazioni su incidenti in corso e produce documenti con valore probatorio: la sua
sicurezza e' parte del requisito, non un accessorio. Questa pagina riassume le minacce considerate, le
contromisure adottate, il test che le verifica e i rischi che restano.

## Minacce e contromisure

| Minaccia | Contromisura | Verifica |
|---|---|---|
| Trasmissione o riclassificazione da parte di chi compila soltanto | Segregazione dei compiti: ruolo OPERATORE (registra e compila) e REFERENTE (referente CSIRT: classifica, trasmette, ricarica la tassonomia) | `WebLayerIT` |
| Richiesta forgiata da un altro sito con il cookie del referente (CSRF) | Interfaccia: token CSRF su ogni richiesta che modifica lo stato, cookie `SameSite=Strict`. API: senza stato, la sessione del browser non le autentica | `SecurityHardeningIT`, `HttpContractIT` |
| Script iniettato nelle pagine (XSS) | Escape automatico di Thymeleaf, nessuno script e nessuno stile in linea, Content-Security-Policy `default-src 'self'` senza deroghe (`'unsafe-inline'` non e' ammesso); Bootstrap (CSS e script del menu) e' servito dall'applicazione stessa, non da una CDN | `SecurityHardeningIT` |
| Pagina incorporata in un sito ostile (clickjacking) | `X-Frame-Options: DENY` e `frame-ancestors 'none'` | `SecurityHardeningIT` |
| Installazione avviata con credenziali note | Nessuna password predefinita: senza configurazione l'applicazione non parte; password dimostrative solo nei profili `demo`, `seed`, `test` | `SecurityConfigTest` |
| Alterazione di un documento gia' trasmesso (anche con accesso diretto al database) | Stato immutabile nel servizio, trigger PostgreSQL `NIS2-IMMUTABLE`, impronte SHA-256 di JSON e PDF ricalcolabili | `ReclassificationScenarioIT` |
| Cancellazione delle tracce | Registro di audit append-only (trigger su UPDATE e DELETE) | migrazione `V2`, `ReclassificationScenarioIT` |
| Riqualificazione mai comunicata al CSIRT | Dopo la relazione finale l'incidente e' chiuso e non e' piu' riclassificabile | `LifecycleRulesIT` |
| Codici incidente duplicati sotto carico | Lock consultivo PostgreSQL sull'assegnazione del codice | `ConcurrentRegistrationIT` |
| Divulgazione di dettagli tecnici negli errori | Pagina di errore dedicata, messaggi interni non esposti; API in formato Problem Details (RFC 9457) | `SecurityHardeningIT` |
| Componenti non piu' corretti | Spring Boot 4.1 (linea con supporto attivo), PDFBox allineato all'ultima correttiva; jar senza binari non necessari | `pom.xml`, ADR-10 e ADR-14 |

## Configurazione per l'esercizio
- `NIS2_OPERATORE_PASSWORD`, `NIS2_REFERENTE_PASSWORD`: obbligatorie; fornirle come segreti dell'ambiente, mai nel repository.
- `NIS2_COOKIE_SECURE=true` e terminazione HTTPS davanti all'applicazione.
- Disattivare la documentazione interattiva delle API se non serve: `springdoc.swagger-ui.enabled=false`, `springdoc.api-docs.enabled=false`.
- Non usare i profili `demo` e `seed`.

## Rischi residui (dichiarati)
- **Utenti in memoria**: due utenti applicativi, senza blocco dopo tentativi falliti ne' secondo fattore. In esercizio vanno sostituiti dall'identity provider aziendale (OpenID Connect), che porta con se' MFA e politiche di blocco.
- **HTTP Basic sulle API**: adeguato solo su HTTPS e per integrazioni interne; con un identity provider si passa a token OAuth2.
- **Autorizzazione nei controller**: la segregazione dei ruoli e' applicata al livello web (REST e interfaccia), non ai servizi, che sono invocati anche dal caricamento dei dati dimostrativi.
- **Stili in linea di Swagger UI**: la sola documentazione interattiva delle API (`/swagger-ui/**`) riceve una policy con `style-src 'unsafe-inline'`, perche' il componente applica stili in linea; le pagine dell'applicazione no. In esercizio la documentazione interattiva va disattivata (vedi sopra).
- **Script di terze parti**: le pagine autenticate caricano il JavaScript di Bootstrap (menu a scomparsa), incluso nel jar come WebJar a versione fissata; va aggiornato insieme alle altre dipendenze.
- **Dati personali**: i documenti possono contenere dati personali (es. indicatori di compromissione); cifratura a riposo e tempi di conservazione sono demandati all'infrastruttura e alla politica del titolare.
- **Trasmissione simulata**: l'invio al CSIRT Italia e' registrato ma non effettuato; non esiste un canale applicativo pubblico verso il Portale ACN.
