import { mkdir, readFile, writeFile, copyFile } from "node:fs/promises";
const root=new URL("../",import.meta.url);
const source=new URL("public/",root),output=new URL("dist/",root);
await mkdir(new URL("assets/",output),{recursive:true});
const files=["styles.css","world-motion.js","app.js","assets/modpack.json","assets/modpack.js","assets/valley.jpg","assets/wilds.jpg","assets/farm.jpg","assets/resenha-pixel.ttf","assets/server-icon.png","assets/favicon.ico","assets/resenha-icon-preview.png","assets/opengraph.jpg","assets/ResenhaCraft-Instalador-1.0.0.zip"];
for(const name of files)await copyFile(new URL(name,source),new URL(name,output));
for(const name of ["config.js","index.html"])await copyFile(new URL(name,source),new URL(name,output));
console.log("Site compilado em dist/. Instalador ZIP publico incluido; os JARs originais permanecem locais.");
