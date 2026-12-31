import { mkdir, copyFile } from "node:fs/promises";
const root=new URL("../",import.meta.url), source=new URL("public/",root),output=new URL("dist/",root);
await mkdir(new URL("assets/",output),{recursive:true});
const files=["styles.css","world-motion.js","app.js","config.js","index.html","assets/modpack.json","assets/modpack.js","assets/valley.jpg","assets/wilds.jpg","assets/farm.jpg","assets/resenha-pixel.ttf","assets/server-icon.png","assets/favicon.ico","assets/resenha-icon-preview.png","assets/opengraph.jpg","assets/ResenhaCraft-Installer-Windows.exe","assets/ResenhaCraft-Installer.jar","assets/installer-profile.png","assets/installer-installing.png","assets/installer-done.png","assets/installer-sha256.txt"];
for(const name of files)await copyFile(new URL(name,source),new URL(name,output));
console.log("Site RPG 2.0 compilado; instaladores gráficos incluídos. Pacote offline permanece local.");
