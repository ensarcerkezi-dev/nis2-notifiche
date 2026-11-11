# Aggiornamento della tassonomia senza modifiche al codice

Per adottare una nuova versione della Tassonomia Cyber ACN:

1. creare una sottocartella (es. `tc-acn-acq-2027-02-10/`) con tre file:
   - `manifest.json` (schema, etichetta di versione, URL e data di acquisizione, `active: true`,
     conteggi attesi `expectedCounts` dichiarati dal documento ufficiale);
   - `nodes.csv` (separatore `;`: `level;code;parent;label_en;label_it;selectable;multi_value;requires_note;sort_order`);
   - `discrepancies.csv` (separatore `|`: `official_code|official_label|kind|adaptation|motivation`);
2. riavviare l'applicazione oppure invocare `POST /api/v1/admin/taxonomy/reload` (ruolo REFERENTE).

L'import fallisce, senza alterare i dati, se i conteggi per livello non coincidono con `expectedCounts`.
Le versioni precedenti restano in base dati: le classificazioni gia' registrate continuano a puntare
alla versione con cui sono state effettuate.
