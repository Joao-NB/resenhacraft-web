import hashlib,json,pathlib,zipfile,tomllib,shutil,os
from performance import RETIRED_PREFIXES, TWEAKS, tweak
root=pathlib.Path(__file__).resolve().parents[2]
desktop=root/'scripts/desktop'; res=desktop/'resources'; res.mkdir(exist_ok=True)
assets=root/'public/assets'
profile=pathlib.Path(os.environ['APPDATA'])/'.minecraft/versions/ResenhaCraft'
assert (profile/'ResenhaCraft.json').is_file()
version=(profile/'ResenhaCraft.json').read_text(encoding='utf-8')
assert '21.1.269' in version and '1.21.1' in version
def digest(p):
    with p.open('rb') as f: return hashlib.file_digest(f,'sha512').hexdigest()
old=json.loads((assets/'modpack.json').read_text(encoding='utf-8'))
old_ids={x['name']:x['ids'] for x in old['mods']}
files=[]; mods=[]
for folder, suffix in [('mods','.jar'),('resourcepacks','.zip')]:
    for p in sorted((profile/folder).glob('*'),key=lambda x:x.name.lower()):
        if not p.is_file() or p.suffix.lower()!=suffix: continue
        if p.name.lower().startswith(RETIRED_PREFIXES): continue
        if p.name.startswith('Steam_Rails-') and p.name!='Steam_Rails-1.8.2+neoforge-mc1.21.1.jar': continue
        h=digest(p)
        url='https://edge.forgecdn.net/files/10407/770/dressmycat-neoforge-1.21.1-1.1.5.jar' if p.name=='dressmycat-neoforge-1.21.1-1.1.5.jar' else ('https://cdn.modrinth.com/data/ZzjhlDgM/versions/l00Hjetd/Steam_Rails-1.8.2%2Bneoforge-mc1.21.1.jar' if p.name=='Steam_Rails-1.8.2+neoforge-mc1.21.1.jar' else '')
        files.append(dict(folder=folder,name=p.name,bytes=p.stat().st_size,sha512=h,url=url))
        if folder=='mods':
            ids=old_ids.get(p.name,[])
            try:
                with zipfile.ZipFile(p) as z:
                    for n in ('META-INF/neoforge.mods.toml','META-INF/mods.toml'):
                        if n in z.namelist():
                            ids=[m['modId'] for m in tomllib.loads(z.read(n).decode('utf-8'))['mods']];break
            except Exception: pass
            mods.append(dict(name=p.name,ids=ids))
assert len(mods)==104, len(mods)
assert any(x["name"]=="Steam_Rails-1.8.2+neoforge-mc1.21.1.jar" for x in mods)
assert not any("visuality" in x["name"].lower() or x["name"].lower().startswith(RETIRED_PREFIXES) for x in mods)
assert len(files)==109,len(files)
# Explicitly selected gameplay/visual configurations, no maps, player states, credentials or server data.
config_names=['quark-common.toml','zeta-common.toml','farm_and_charm-common.toml','farm_and_charm-startup.toml','foundation-common.toml','wildernature-common.toml','farmersdelight-common.toml','create-common.toml','carryon-common.toml','supplementaries-common.toml','moonlight-common.toml','oreganized-common.toml','tconstruct-common.toml','sable-common.toml','idas-neoforge-1_21.toml','create-client.toml','carryon-client.toml','irons_spellbooks-client.toml','ferritecore-mixin.toml','modernfix-mixins.properties','modernfix-common.toml','lithium.properties','sodium-options.json','sodium-mixins.properties','immediatelyfast.json','entityculling.json','dynamic_fps.json','lambdynlights.toml','notenoughanimations.json','entity_model_features.json','entity_texture_features.json','parcool-client.toml','parcool-animation.toml','bettercombat/client.json5','combat_roll/client.json5','curios-client.toml','smallships-client.toml','numismatics-client.toml','railways-client.toml','sliceanddice-client.toml','waystones-common.toml','toms_storage-common.toml','xaero/minimap/profiles/default.cfg','xaero/world-map/profiles/default.cfg']
configs=[]
for rel in config_names:
    p=profile/'config'/rel
    if not p.is_file():continue
    target=res/'config'/rel;target.parent.mkdir(parents=True,exist_ok=True);shutil.copyfile(p,target);configs.append('config/'+rel)
    if 'config/'+rel in TWEAKS:
        target.write_text(tweak(target.read_text(encoding='utf-8'),TWEAKS['config/'+rel]),encoding='utf-8')
retired=res/'config/particular-common.toml'
if retired.is_file(): retired.unlink()
options=(profile/'options.txt').read_text(encoding='utf-8').splitlines()
keys=[x for x in options if x.startswith('key_') and not any(k in x.lower() for k in ('visuality','particular','ambientsounds')) or x.startswith(('resourcePacks:','incompatibleResourcePacks:'))]
# Only new profiles receive baseline performance options; existing settings remain.
defaults=['renderDistance:8','simulationDistance:5','maxFps:60','graphicsMode:0','cloudStatus:"off"','particles:1']
(res/'performance.txt').write_text('particles:1\n',encoding='utf-8')
(res/'keys.txt').write_text('\n'.join(keys)+'\n',encoding='utf-8')
(res/'defaults.txt').write_text('\n'.join(defaults)+'\n',encoding='utf-8')
(res/'configs.txt').write_text('\n'.join(configs)+'\n',encoding='utf-8')
(res/'manifest.tsv').write_text('\n'.join('\t'.join(str(f[k]) for k in ('folder','name','bytes','sha512','url')) for f in files)+'\n',encoding='utf-8')
shutil.copyfile(assets/'server-icon.png',res/'icon.png')
pack={'version':'2.1.0','minecraft':'1.21.1','neoforge':'21.1.269','bytes':sum(f['bytes'] for f in files),'mods':mods,'resourcepacks':len(files)-len(mods)}
(assets/'modpack.json').write_text(json.dumps(pack,ensure_ascii=False,separators=(',',':')),encoding='utf-8')
(assets/'modpack.js').write_text('window.RESENHA_PACK='+json.dumps(pack,ensure_ascii=False,separators=(',',':'))+';\n',encoding='utf-8')
# Local backup package. Do not redistribute third-party JARs through the public repository.
offline=root/'local-packs/ResenhaCraft-2.1.0-Offline.zip'
with zipfile.ZipFile(offline,'w',compression=zipfile.ZIP_STORED) as z:
    for f in files: z.write(profile/f['folder']/f['name'],f['folder']+'/'+f['name'])
    z.writestr('LEIA-ME.txt','Use o instalador ResenhaCraft 2.1.0 e selecione este ZIP como origem local. Pacote privado, não publique arquivos de terceiros sem permissões.')
with zipfile.ZipFile(offline) as z:
    assert z.testzip() is None
    for f in files:
        with z.open(f['folder']+'/'+f['name']) as r: assert hashlib.file_digest(r,'sha512').hexdigest()==f['sha512']
print(f'{len(mods)} mods; {len(files)-len(mods)} packs; {len(configs)} configs; {len(keys)} entradas de teclas/recursos; {pack["bytes"]} bytes; ZIP local verificado.')
