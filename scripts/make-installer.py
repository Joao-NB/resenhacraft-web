import zipfile, hashlib, json, pathlib, urllib.parse
root=pathlib.Path(__file__).resolve().parents[1]
source=root/'public/downloads/ResenhaCraft-Modpack-1.0.0.zip'
dest=root/'public/assets/ResenhaCraft-Instalador-1.0.0.zip'
def entry(name,data,folder=None):
    e={'name':name,'bytes':len(data),'sha512':hashlib.sha512(data).hexdigest()}
    if folder: e['folder']=folder
    return e
with zipfile.ZipFile(source) as z, zipfile.ZipFile(dest,'w',compression=zipfile.ZIP_DEFLATED,compresslevel=9) as out:
    meta=json.loads(z.read('manifest.json'))
    ids={m['name']:m['ids'][0] for m in meta['mods'] if m['ids']}
    files=[]; configs=[]
    for p in z.namelist():
        if p.startswith(('mods/','resourcepacks/')) and not p.endswith('/'):
            folder,name=p.split('/',1)
            assert '/' not in name
            e=entry(name,z.read(p),folder)
            q=ids.get(name,name.rsplit('.',1)[0])
            e['modrinth']='https://modrinth.com/discover?query='+urllib.parse.quote(q)
            e['curseforge']='https://www.curseforge.com/minecraft/search?search='+urllib.parse.quote(q)
            files.append(e)
        elif p.startswith('config/') and not p.endswith('/'):
            d=z.read(p); configs.append(entry(p.split('/',1)[1],d)); out.writestr(p,d)
    assert len(files)==78 and len(configs)==19
    out.writestr('manifesto.json',json.dumps({'version':'1.0.0','minecraft':'1.21.1','neoforge':'21.1.269','files':files,'configs':configs},ensure_ascii=False,indent=2))
    for f in ('PREPARAR-MODPACK.cmd','Preparar-Modpack.ps1'):
        out.write(root/'scripts/installer'/f,f)
    out.writestr('LEIA-ME.txt','Res3nhaCraft 1.0.0 | Windows\nExtraia tudo, execute PREPARAR-MODPACK.cmd e aguarde.\nO script baixa arquivos do Modrinth e valida SHA-512.\nSe houver PENDENCIAS.txt, obtenha os arquivos exatos pelos canais oficiais e coloque-os em arquivos-manuais. Execute novamente.\nQuando todos estiverem validados, copie mods, resourcepacks e config de ResenhaCraft-Modpack para o perfil NeoForge 21.1.269 / Minecraft 1.21.1.\nO script nunca altera .minecraft; nao execute como administrador.\n')
print(dest, dest.stat().st_size)
