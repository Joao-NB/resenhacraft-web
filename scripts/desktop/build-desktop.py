from pathlib import Path
import hashlib,zipfile
root=Path('scripts/desktop')
with zipfile.ZipFile('public/assets/ResenhaCraft-Installer.jar','w',compression=zipfile.ZIP_DEFLATED) as z:
 z.writestr('META-INF/MANIFEST.MF','Manifest-Version: 1.0\r\nMain-Class: ResenhaInstaller\r\n\r\n')
 for p in (root/'classes').glob('*.class'):
  if p.name.startswith(('ResenhaInstaller','ProfileDiscovery')):z.write(p,p.name)
 for p in (root/'resources').rglob('*'):
  if p.is_file():z.write(p,p.relative_to(root/'resources').as_posix())
