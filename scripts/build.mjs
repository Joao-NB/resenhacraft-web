import { mkdir, readFile, writeFile, copyFile } from "node:fs/promises";
const root=new URL("../",import.meta.url);
const source=new URL("public/",root),output=new URL("dist/",root);
await mkdir(new URL("assets/",output),{recursive:true});
const files=["styles.css","world-motion.js","app.js","assets/modpack.json","assets/modpack.js","assets/valley.jpg","assets/wilds.jpg","assets/farm.jpg","assets/resenha-pixel.ttf"];
for(const name of files)await copyFile(new URL(name,source),new URL(name,output));
let url=(process.env.PUBLIC_DOWNLOAD_URL||"").trim();
if(url){
  const u=new URL(url);
  if(u.protocol!=="https:"||u.username||u.password)throw new Error("PUBLIC_DOWNLOAD_URL precisa ser uma URL HTTPS publica.");
  url=u.href;
}
const config=await readFile(new URL("config.js",source),"utf8");
await writeFile(new URL("config.js",output),config+"\nwindow.RESENHA_CONFIG.download = "+JSON.stringify(url)+";\n","utf8");
let html=await readFile(new URL("index.html",source),"utf8");
// The distributed ZIP is deliberately not committed or included in deploys.
// Avoid a broken link even before the JavaScript initializes.
if(!url){
  html=html.replace(/data-download href="downloads\/ResenhaCraft-Modpack-1\.0\.0\.zip" download/g,'data-download href="#download"');
}
await writeFile(new URL("index.html",output),html,"utf8");
console.log("Site compilado em dist/. ZIP local excluido do deploy.");
console.log(url?"Download externo configurado.":"Download publico aguardando configuracao.");

