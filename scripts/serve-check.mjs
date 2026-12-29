import assert from "node:assert/strict";
import {spawn} from "node:child_process";
import {once} from "node:events";
import {setTimeout as wait} from "node:timers/promises";
const port=5193;
const child=spawn(process.execPath,["server.mjs","--port",String(port)],{cwd:new URL("..",import.meta.url),stdio:["ignore","pipe","pipe"]});
const base="http://127.0.0.1:"+port;
try{
  let ready=false;
  for(let i=0;i<30;i++){
    try{const health=await fetch(base+"/");if(health.ok){await health.text();ready=true;break;}}catch{}
    await wait(100);
  }
  assert.ok(ready,"Servidor não respondeu no teste");
  const page=await fetch(base+"/");assert.equal(page.status,200);assert.match(await page.text(),/A aventura/);
  const config=await fetch(base+"/config.js");assert.match(await config.text(),/res3nhacraft\.mcsh\.gg/);
  const meta=await fetch(base+"/assets/modpack.json").then(r=>r.json());
  const head=await fetch(base+"/downloads/ResenhaCraft-Modpack-1.0.0.zip",{method:"HEAD"});
  assert.equal(head.status,200);assert.equal(Number(head.headers.get("content-length")),meta.bytes);
  const partial=await fetch(base+"/downloads/ResenhaCraft-Modpack-1.0.0.zip",{headers:{Range:"bytes=0-3"}});
  assert.equal(partial.status,206);assert.equal(new Uint8Array(await partial.arrayBuffer()).join(","),"80,75,3,4");
  assert.equal((await fetch(base+"/arquivo-inexistente")).status,404);
  console.log("OK: localhost, arquivo HTML, IP atualizado, ZIP completo e download parcial (Range).");
}finally{
  child.kill();
  await Promise.race([once(child,"exit"),wait(1000)]);
}
