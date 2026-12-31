from pathlib import Path
from urllib.request import Request,urlopen
from urllib.parse import urlparse
import json
rows=[x.split('\t') for x in Path('scripts/desktop/resources/manifest.tsv').read_text(encoding='utf8').splitlines()]
allowed={'cdn.modrinth.com','edge.forgecdn.net','mediafilez.forgecdn.net','media.forgecdn.net'}
known={r[3]:r[4] for r in rows if r[4] and urlparse(r[4]).hostname in allowed}
pending=[r[3] for r in rows if r[3] not in known]
for i in range(0,len(pending),30):
 payload=json.dumps({'algorithm':'sha512','hashes':pending[i:i+30]}).encode()
 req=Request('https://api.modrinth.com/v2/version_files',data=payload,headers={'Content-Type':'application/json','User-Agent':'ResenhaCraft/2.1 source validation (Joao-NB/resenhacraft-web)'})
 with urlopen(req,timeout=40) as response: versions=json.load(response)
 for h,version in versions.items():
  for f in version.get('files',[]):
   if f.get('hashes',{}).get('sha512')==h and urlparse(f['url']).hostname in allowed:known[h]=f['url']
missing=[r[1] for r in rows if r[3] not in known]
print(f'Fontes identificadas pelo manifesto: {len(known)}/{len(rows)}')
for name in missing: print('Fonte pendente:',name)
if missing: raise SystemExit('Há arquivos sem fonte online identificada. Use o pacote offline autorizado para concluir.')
