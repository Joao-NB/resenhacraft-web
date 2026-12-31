import {readFile,stat} from "node:fs/promises";
import {createHash} from "node:crypto";
import assert from "node:assert/strict";
const root=new URL("../public/",import.meta.url);
const config=await readFile(new URL("config.js",root),"utf8");
const pack=JSON.parse(await readFile(new URL("assets/modpack.json",root),"utf8"));
assert.equal(pack.mods.length,104);assert.equal(pack.resourcepacks,5);assert.equal(pack.version,"2.1.0");assert.match(config,/res3nhacraft\.mcsh\.gg/);
const sums=await readFile(new URL("assets/installer-sha256.txt",root),"utf8");
for(const name of ["ResenhaCraft-Installer-Windows.exe","ResenhaCraft-Installer.jar"]){
 const bytes=await readFile(new URL("assets/"+name,root));assert.ok(bytes.length>10000);
 assert.ok(sums.includes(createHash("sha256").update(bytes).digest("hex")+"  "+name));
 assert.equal(bytes.subarray(0,2).toString(),name.endsWith(".exe")?"MZ":"PK");
}
const html=await readFile(new URL("index.html",root),"utf8");
for(const match of html.matchAll(/(?:src|href)="([^"]+)"/g)){
 const link=match[1];if(link.startsWith("#")){assert.ok(html.includes('id="'+link.slice(1)+'"'),"Âncora: "+link);continue;}
 if(/^https?:/.test(link))continue;await stat(new URL(link,root));
}
assert.equal((html.match(/data-step="/g)||[]).length,3);assert.match(html,/class="terrain-divider"/);
assert.match(html,/installer-profile.png/);
console.log("OK: manifesto, checksums, EXE/JAR, HTML, âncoras, recursos e tutorial.");
