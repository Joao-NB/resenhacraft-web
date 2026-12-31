import pathlib, re, os, sys, json, shutil, datetime
RETIRED_PREFIXES=('particular-','visuality-forge-','ambientsounds_','ambientsounds-')
TWEAKS={
 'options.txt': (('particles', ':', '1'),),
 'config/lambdynlights.toml': (('mode',' = ','"fast"'),),
 'config/xaero/minimap/profiles/default.cfg': (('display_radar',' = ','false'),),
 'config/xaero/world-map/profiles/default.cfg': (('display_minimap_radar',' = ','false'),),
}
RETIRED_CONFIG=('config/particular-common.toml','config/ambientsounds-client.json','config/visuality')
def tweak(text, entries, append=False):
    for key, sep, value in entries:
        pat=r'(?m)^([ \t]*'+re.escape(key)+r'\s*'+re.escape(sep.strip())+r'\s*)[^\r\n]*'
        text,n=re.subn(pat,lambda m:m[1]+value,text,count=1)
        if n==0 and append:text=text.rstrip()+'\n'+key+sep+value+'\n'
    return text
def update(target):
    target=target.resolve()
    if not (target/'mods').is_dir() or not (target/'options.txt').is_file():raise RuntimeError('Perfil ResenhaCraft invalido.')
    ver=target/'ResenhaCraft.json'
    if not ver.is_file() or not all(s in ver.read_text(encoding='utf-8') for s in ('1.21.1','21.1.269')):raise RuntimeError('Versao do perfil diferente da esperada.')
    # Disallow symlinks/junctions in all paths that will be changed.
    def safe(rel):
        p=target/rel
        if not p.resolve().is_relative_to(target):raise RuntimeError('Caminho fora do perfil: '+str(p))
        return p
    changes=[]
    for p in (target/'mods').glob('*.jar'):
        if p.name.lower().startswith(RETIRED_PREFIXES):changes.append((p.relative_to(target),None))
    for rel in RETIRED_CONFIG:
        if safe(rel).exists():changes.append((pathlib.Path(rel),None))
    for rel,entries in TWEAKS.items():
        p=safe(rel)
        if not p.is_file():continue
        raw=p.read_text(encoding='utf-8')
        revised=tweak(raw,entries,append=rel=='options.txt')
        if raw!=revised:changes.append((pathlib.Path(rel),revised))
    timestamp=datetime.datetime.now().strftime('%Y%m%d-%H%M%S-%f')
    backup=target/('.resenha-performance-backup-'+timestamp)
    backup.mkdir()
    moved=[];installed=[]
    try:
        for rel,replacement in changes:
            p=safe(rel);save=backup/rel;save.parent.mkdir(parents=True,exist_ok=True)
            p.replace(save);moved.append(rel)
            if replacement is not None:
                p.write_text(replacement,encoding='utf-8');installed.append(rel)
            print('OK:',rel)
    except Exception:
        for rel in reversed(installed):
            p=safe(rel)
            p.replace(backup/('failed-'+p.name))
        for rel in reversed(moved):(backup/rel).replace(safe(rel))
        raise
    print('Pronto. Backup:',backup)
    print('Nao alteramos mundos, distancia de visao, recursos ou demais mods.')
    return backup
if __name__=='__main__':
    if len(sys.argv)>1 and sys.argv[1]=='--test':
        update(pathlib.Path(sys.argv[2]))
    else:
        print('RESENHACRAFT 2.0.2 - PERFORMANCE')
        print('Feche o Minecraft e o TLauncher antes de continuar.')
        if input('Digite SIM para aplicar a atualizacao: ').strip().upper()!='SIM':sys.exit(1)
        update(pathlib.Path(os.environ['APPDATA'])/'.minecraft/versions/ResenhaCraft')
