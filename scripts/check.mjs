import {readFile,stat} from "node:fs/promises";
import {createReadStream} from "node:fs";
import {createHash} from "node:crypto";
import assert from "node:assert/strict";
const root=new URL("../public/",import.meta.url);
const config=await readFile(new URL("config.js",root),"utf8");
const pack=JSON.parse(await readFile(new URL("assets/modpack.json",root),"utf8"));
const zip=new URL("downloads/ResenhaCraft-Modpack-1.0.0.zip",root);
assert.equal((await stat(zip)).size,pack.bytes,"Tamanho ZIP diferente do manifesto");
assert.equal(pack.mods.length,74,"Manifesto não está com 74 mods");
assert.match(config,/res3nhacraft\.mcsh\.gg/);
const hash=createHash("sha256");
for await(const chunk of createReadStream(zip))hash.update(chunk);
assert.equal(hash.digest("hex"),pack.sha256,"SHA256 diverge do manifesto");
const html=await readFile(new URL("index.html",root),"utf8");
for(const match of html.matchAll(/(?:src|href)="([^"]+)"/g)){
  const link=match[1];
  if(link.startsWith("#")){assert.ok(html.includes('id="'+link.slice(1)+'"'),"Ancora ausente: "+link);continue;}
  if(/^https?:/.test(link))continue;
  await stat(new URL(link,root));
}
console.log("OK: HTML, âncoras, recursos locais, endereço do servidor, 74 mods e SHA-256 do ZIP.");
