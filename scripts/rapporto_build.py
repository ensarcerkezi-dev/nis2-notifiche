"""Genera docs/rapporto-build.md dai report Surefire dell'ultima esecuzione di `mvn verify`.
Uso: python3 scripts/rapporto_build.py  (dalla radice del repository, dopo mvn verify)"""
import glob, subprocess, datetime, xml.etree.ElementTree as ET, platform

rows, tot = [], [0, 0, 0, 0, 0.0]
for f in sorted(glob.glob('target/surefire-reports/TEST-*.xml')):
    r = ET.parse(f).getroot()
    t, fa, er, sk = (int(r.get(k, 0)) for k in ('tests', 'failures', 'errors', 'skipped'))
    tm = float(r.get('time', 0))
    rows.append((r.get('name').split('.')[-1], t, fa, er, sk, tm))
    for i, v in enumerate((t, fa, er, sk, tm)):
        tot[i] += v

def sh(cmd):
    try:
        return subprocess.check_output(cmd, shell=True, text=True, stderr=subprocess.STDOUT).strip()
    except Exception:
        return 'n.d.'

commit = sh('git rev-parse --short HEAD')
dirty = sh('git status --porcelain -- src pom.xml')
out = ['# Rapporto dell\'ultima build', '',
       f'- Data: {datetime.datetime.now().strftime("%d/%m/%Y %H:%M")}',
       f'- Versione del codice (commit): `{commit}`' + (' (con modifiche non committate a src/pom)' if dirty else ''),
       f'- Java: {sh("java -version 2>&1 | head -1")}',
       f'- Maven: {sh("mvn -v 2>/dev/null | head -1")}',
       f'- Sistema: {platform.system()} {platform.release()}',
       f'- Comando: `mvn clean verify`', '',
       '| Classe di test | Test | Falliti | Errori | Saltati | Tempo (s) |', '|---|---:|---:|---:|---:|---:|']
out += [f'| {n} | {t} | {fa} | {er} | {sk} | {tm:.2f} |' for n, t, fa, er, sk, tm in rows]
out += [f'| **Totale** | **{tot[0]}** | **{tot[1]}** | **{tot[2]}** | **{tot[3]}** | {tot[4]:.2f} |', '',
        'Esito: ' + ('**BUILD SUPERATA**' if tot[1] == tot[2] == 0 and tot[0] > 0 else '**BUILD NON SUPERATA**'), '']
open('docs/rapporto-build.md', 'w', encoding='utf8').write('\n'.join(out))
print('\n'.join(out))
