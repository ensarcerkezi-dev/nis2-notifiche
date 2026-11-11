# Sorgente di lavoro per generare nodes.csv della Tassonomia Cyber ACN (TC-ACN).
# Struttura trascritta dal documento ufficiale "La Tassonomia Cyber dell'ACN" (TLP:CLEAR),
# acquisito il 28/10/2026. Le etichette italiane sono traduzioni di lavoro (non ufficiali).
TAX = [
 ("BC","Baseline Characterization","Caratterizzazione di base",[
   ("IM","Impact","Impatto",[("AC","account compromise","compromissione di account"),("AP","application compromise","compromissione di applicazione"),("AV","availability","disponibilità"),("DX","data exfiltration","esfiltrazione di dati"),("DE","data exposure","esposizione di dati"),("DM","data manipulation","manipolazione di dati"),("NO","no impact","nessun impatto"),("SY","system compromise","compromissione di sistema"),("OT","other","altro")]),
   ("RO","Root cause","Causa originaria",[("HU","human errors","errore umano"),("MA","malicious actions","azione malevola"),("NA","natural phenomena","fenomeni naturali"),("SY","system failure","guasto di sistema"),("TH","third party failure","guasto di terze parti")]),
   ("SE","Severity","Gravità",[("HI","high","alta"),("ME","medium","media"),("LO","low","bassa"),("NO","none","nessuna")]),
   ("VG","Victim geography","Area geografica della vittima",[("IT","Italy","Italia"),("AF","Africa","Africa"),("AM","America","America"),("AN","Antarctica","Antartide"),("AS","Asia","Asia"),("EU","Europe","Europa"),("GL","global","globale"),("OC","Oceania","Oceania")]),
 ]),
 ("TT","Threat Type","Tipo di minaccia",[
   ("AC","Active scanning","Scansione attiva",[("CR","credential scanning","scansione di credenziali"),("NE","network scanning","scansione di rete"),("VU","vulnerability scanning","scansione di vulnerabilità"),("OT","other","altro")]),
   ("AV","Availability","Disponibilità",[("DA","data encryption","cifratura di dati"),("DO","DoS","DoS"),("DD","DDoS","DDoS"),("MI","misconfiguration","errata configurazione"),("OU","outage","interruzione"),("OT","other","altro")]),
   ("FR","Fraud","Frode",[("BR","brand abuse","abuso del marchio"),("EX","extortion","estorsione"),("MA","masquerade","mascheramento"),("RE","resource misuse","uso improprio di risorse"),("SP","spam","spam"),("OT","other","altro")]),
   ("BA","Brand abuse","Abuso del marchio",[("AI","account impersonation","impersonificazione di account"),("CS","cybersquatting","cybersquatting"),("NI","name-logo impersonation","impersonificazione di nome/logo"),("TS","typosquatting","typosquatting"),("OT","other","altro")]),
   ("DE","Data exposure","Esposizione di dati",[("AU","authentication data","dati di autenticazione"),("BU","business data","dati aziendali"),("FI","financial data","dati finanziari"),("PD","personal data","dati personali"),("OT","other","altro")]),
   ("IG","Information gathering","Raccolta di informazioni",[("AC","active scanning","scansione attiva"),("SN","sniffing","sniffing"),("SO","social engineering","ingegneria sociale"),("OT","other","altro")]),
   ("MA","Malicious code","Codice malevolo",[("BA","backdoor","backdoor"),("BK","banker","banker"),("BO","bot","bot"),("CO","coin miner","coin miner"),("EX","exploit kit","exploit kit"),("HA","hacking tool","strumento di hacking"),("IN","information stealer","information stealer"),("LO","loader","loader"),("PO","potentially unwanted program","programma potenzialmente indesiderato"),("RA","ransomware","ransomware"),("RE","remote access tool","strumento di accesso remoto"),("RO","rootkit","rootkit"),("TR","trojan","trojan"),("UN","unknown","sconosciuto"),("VI","virus","virus"),("WE","webshell","webshell"),("WI","wiper","wiper"),("WO","worm","worm")]),
   ("SO","Social engineering","Ingegneria sociale",[("BA","baiting","baiting"),("PH","phishing","phishing"),("SM","smishing","smishing"),("SP","spear-phishing","spear-phishing"),("VI","vishing","vishing"),("WA","watering-hole","watering hole"),("OT","other","altro")]),
   ("VU","Vulnerability","Vulnerabilità",[("0-","zero-day","zero-day"),("N-","n-day","n-day"),("PC","proof of concept","proof of concept"),("SE","security misconfiguration","errata configurazione di sicurezza"),("UN","unwanted exposed services","servizi esposti indesiderati"),("WE","weak cryptography","crittografia debole"),("OT","other","altro")]),
 ]),
 ("TA","Threat Actor","Attore della minaccia",[
   ("AM","Adversary motivation","Motivazione dell'avversario",[("DE","destruction","distruzione"),("ES","espionage","spionaggio"),("ID","ideology","ideologia"),("IN","influence and disinformation","influenza e disinformazione"),("PR","profit","profitto"),("OT","other","altro")]),
   ("AD","Adversary type","Tipo di avversario",[("CR","criminal","criminale"),("HA","hacktivist","hacktivista"),("IN","insider","insider"),("NA","nation state","stato nazionale")]),
 ]),
 ("AC","Additional Context","Contesto aggiuntivo",[
   ("AB","Abusive content","Contenuti abusivi",[("DI","disturbing content","contenuti inquietanti"),("HA","harmful speech","discorsi dannosi"),("OT","other","altro")]),
   ("AS","Asset source geography","Area geografica dell'asset sorgente",[("IT","Italy","Italia"),("OT","other country","altro paese")]),
   ("IN","Involved asset","Asset coinvolto",[("BU","business e-mail","e-mail aziendale"),("HY","hypervisor","hypervisor"),("IN","industrial control systems","sistemi di controllo industriale"),("IO","IoT device","dispositivo IoT"),("MO","mobile device","dispositivo mobile"),("NE","network device","dispositivo di rete"),("PE","personal e-mail","e-mail personale"),("PR","privileged account","account privilegiato"),("UN","unprivileged account","account non privilegiato"),("SR","server","server"),("SE","service or application","servizio o applicazione"),("SO","social media","social media"),("SA","security appliance","apparato di sicurezza"),("VP","VPN account","account VPN"),("WA","web application","applicazione web"),("WO","workstation","postazione di lavoro"),("OT","other","altro")]),
   ("OS","Operating system","Sistema operativo",[("AN","Android","Android"),("GN","GNU/Linux","GNU/Linux"),("IO","iOS","iOS"),("MA","macOS","macOS"),("MI","Microsoft Windows","Microsoft Windows"),("OT","other","altro")]),
   ("OU","Outlook","Prospettiva",[("IM","improving","in miglioramento"),("ST","stable","stabile"),("WO","worsening","in peggioramento")]),
   ("PH","Physical security","Sicurezza fisica",[("SA","sabotage","sabotaggio"),("TH","theft and burglary","furto e scasso"),("UN","unauthorized access","accesso non autorizzato"),("OT","other","altro")]),
   ("VE","Vector","Vettore",[("AB","abuse of functionality","abuso di funzionalità"),("CO","compromised domain","dominio compromesso"),("DR","drive-by compromise","drive-by compromise"),("E-","e-mail","e-mail"),("EV","exploiting vulnerabilities","sfruttamento di vulnerabilità"),("EX","external remote services","servizi remoti esterni"),("HA","hardware additions","aggiunte hardware"),("SO","social media","social media"),("SU","supply chain","catena di fornitura"),("VA","valid accounts","account validi"),("OT","other","altro")]),
 ]),
]
SINGLE_VALUE = {"BC:SE", "AC:OU"}          # adattamento: cardinalità singola
NOT_SELECTABLE = {"BC:IM:NO", "BC:SE:NO"}  # adattamento: incompatibili con un incidente significativo

def rows():
    order = 0
    for mc, men, mit, preds in TAX:
        order += 1
        yield ("MACRO", mc, "", men, mit, "true", "true", "false", order)
        for pc, pen, pit, vals in preds:
            order += 1
            pcode = f"{mc}:{pc}"
            yield ("PREDICATE", pcode, mc, pen, pit, "true", "false" if pcode in SINGLE_VALUE else "true", "false", order)
            for vc, ven, vit in vals:
                order += 1
                vcode = f"{pcode}:{vc}"
                note = "true" if vc == "OT" else "false"
                sel = "false" if vcode in NOT_SELECTABLE else "true"
                yield ("VALUE", vcode, pcode, ven, vit, sel, "true", note, order)

if __name__ == "__main__":
    import sys
    out = sys.argv[1]
    with open(out, "w", encoding="utf-8", newline="\n") as f:
        f.write("level;code;parent;label_en;label_it;selectable;multi_value;requires_note;sort_order\n")
        for r in rows():
            f.write(";".join(str(x) for x in r) + "\n")
    from collections import Counter
    c = Counter(r[0] for r in rows())
    print(dict(c))
