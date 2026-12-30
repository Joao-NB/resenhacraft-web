import {readFile,stat} from "node:fs/promises";
import {createReadStream} from "node:fs";
import {createHash} from "node:crypto";
import assert from "node:assert/strict";
const root=new URL("../public/",import.meta.url);
const config=await readFile(new URL("config.js",root),"utf8");
const pack=JSON.parse(await readFile(new URL("assets/modpack.json",root),"utf8"));
const zip=new URL("downloads/ResenhaCraft-Modpack-1.0.0.zip",root);
assert.equal(pack.mods.length,74,"Manifesto não está com 74 mods");
assert.match(config,/res3nhacraft\.mcsh\.gg/);
// The large archival ZIP is intentionally excluded from the deployed repository.
try {
  assert.equal((await stat(zip)).size,pack.bytes,"Tamanho ZIP diferente do manifesto");
  const hash=createHash("sha256");
  for await(const chunk of createReadStream(zip))hash.update(chunk);
  assert.equal(hash.digest("hex"),pack.sha256,"SHA256 diverge do manifesto");
} catch (error) {
  if (error.code !== "ENOENT") throw error;
  console.log("ZIP de arquivo local não disponível; verificando o instalador público.");
}
const installer=new URL("assets/ResenhaCraft-Instalador-1.0.0.zip",root);
assert.ok((await stat(installer)).size>0,"Instalador público ausente ou vazio");
const html=await readFile(new URL("index.html",root),"utf8");
for(const match of html.matchAll(/(?:src|href)="([^"]+)"/g)){
  const link=match[1];
  if(link.startsWith("#")){assert.ok(html.includes('id="'+link.slice(1)+'"'),"Ancora ausente: "+link);continue;}
  if(/^https?:/.test(link))continue;
  await stat(new URL(link,root));
}
assert.equal((html.match(/data-step="/g)||[]).length,4,"Tutorial deve conter quatro etapas");
assert.match(html,/class="terrain-divider"/);
console.log("OK: HTML, âncoras, recursos locais, endereço, instalador público e tutorial.");
