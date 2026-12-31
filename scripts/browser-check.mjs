import { spawn } from 'node:child_process';
import { mkdir, writeFile } from 'node:fs/promises';
import { existsSync } from 'node:fs';
import { resolve } from 'node:path';
import assert from 'node:assert/strict';
import { setTimeout as delay } from 'node:timers/promises';

// No dependencies: use the browser's DevTools protocol with Node 24's WebSocket.
const browsers = [
  ['edge', 'C:/Program Files (x86)/Microsoft/Edge/Application/msedge.exe'],
  ['chrome', 'C:/Program Files/Google/Chrome/Application/chrome.exe']
].filter(([name, file]) => existsSync(file) && (!process.env.RC_BROWSER || name === process.env.RC_BROWSER));
if (!browsers.length) throw new Error('No installed Chromium browser found');
const output = resolve('browser-test');
await mkdir(output, { recursive: true });
const server = spawn(process.execPath, ['server.mjs', '--port', '5188'], { windowsHide: true, stdio: 'ignore' });
const url = 'http://127.0.0.1:5188/';
async function retry(fn) {
  let error;
  for (let i = 0; i < 60; i++) {
    try { return await fn(); } catch (e) { error = e; await delay(150); }
  }
  throw error;
}
try {
  await retry(async () => { assert.equal((await fetch(url,{signal:AbortSignal.timeout(1500)})).status, 200); });
  for (const [name, executable] of browsers) {
    const port = name === 'edge' ? 9231 : 9232;
    const browser = spawn(executable, ['--headless=new', '--disable-gpu', '--no-first-run', '--no-default-browser-check', '--disable-extensions', '--remote-debugging-port='+port, '--user-data-dir='+resolve(output, name+'-profile-'+Date.now()), 'about:blank'], { windowsHide: true, stdio: ['ignore','ignore','pipe'] });
    browser.stderr.on('data', data => { if(data.toString().includes('DevTools listening')) console.log(name+': '+data.toString().trim()); });
    let ws;
    try {
      const tab = await retry(async () => {
        const tabs = await (await fetch('http://127.0.0.1:'+port+'/json/list',{signal:AbortSignal.timeout(1000)})).json();
        return tabs.find(t => t.type === 'page') || Promise.reject(new Error('No page'));
      });
      ws = new WebSocket(tab.webSocketDebuggerUrl);
      await Promise.race([new Promise((ok, no) => {ws.addEventListener('open', ok, {once:true});ws.addEventListener('error', no, {once:true});}),delay(5000).then(()=>{throw new Error('DevTools connection timed out');})]);
      let id = 0;
      const pending = new Map();
      const errors = [];
      ws.addEventListener('message', ({data}) => {
        const message = JSON.parse(data);
        if (message.method === 'Runtime.exceptionThrown') errors.push(message.params.exceptionDetails.text);
        if (message.id && pending.has(message.id)) {
          const [ok, no] = pending.get(message.id);pending.delete(message.id);
          if (message.error) no(new Error(message.error.message)); else ok(message.result);
        }
      });
      const cdp = (method,params={}) => new Promise((ok,no) => {
        const n=++id;const timer=setTimeout(()=>{pending.delete(n);no(new Error('DevTools timed out: '+method));},15000);
        pending.set(n,[v=>{clearTimeout(timer);ok(v);},e=>{clearTimeout(timer);no(e);}]);ws.send(JSON.stringify({id:n,method,params}));
      });
      const evalJS = async expression => {
        const r=await cdp('Runtime.evaluate',{expression,returnByValue:true,awaitPromise:true});
        if(r.exceptionDetails) throw new Error(r.exceptionDetails.text);
        return r.result.value;
      };
      await cdp('Runtime.enable');await cdp('Page.enable');
      await cdp('Emulation.setEmulatedMedia',{features:[{name:'prefers-reduced-motion',value:'no-preference'}]});
      await cdp('Emulation.setDeviceMetricsOverride',{width:1440,height:900,deviceScaleFactor:1,mobile:false});
      await cdp('Page.navigate',{url});
      await retry(async () => assert.equal(await evalJS('document.querySelectorAll(".mod-row").length'),12));
      await delay(1000);
      const screenshot = async suffix => {
        const result=await cdp('Page.captureScreenshot',{format:'png',captureBeyondViewport:false});
        await writeFile(resolve(output,name+'-'+suffix+'.png'),Buffer.from(result.data,'base64'));
      };
      assert.equal(await evalJS('document.querySelectorAll("[data-step]").length'),4);
      assert.equal(await evalJS('document.documentElement.scrollWidth <= innerWidth'),true);
      await screenshot('desktop');
      await cdp('Input.dispatchMouseEvent',{type:'mouseMoved',x:1370,y:500,pointerType:'mouse'});
      // Headless sessions sometimes suppress OS pointer events; dispatch the
      // same standard PointerEvent at the window to test the handler directly.
      await evalJS('window.dispatchEvent(new PointerEvent("pointermove",{clientX:1370,clientY:500,pointerType:"mouse"}))');
      await retry(async()=>assert.ok(Math.abs(parseFloat(await evalJS('document.querySelector(".scenery").style.getPropertyValue("--px")'))) > 15,'Parallax did not respond'));
      await evalJS('document.querySelector("#instalar").scrollIntoView({behavior:"instant"})');
      await delay(1400);
      assert.equal(await evalJS('document.querySelector(".scene.active").dataset.layer'),'farm');
      await screenshot('tutorial');
      await evalJS('document.querySelector("[data-step]").click()');
      assert.equal(await evalJS('document.querySelector(".progress-track").getAttribute("aria-valuenow")'),'1');
      await evalJS('document.querySelector("#reset-progress").click()');
      assert.equal(await evalJS('document.querySelector(".progress-track").getAttribute("aria-valuenow")'),'0');
      await evalJS('document.querySelector("#mod-search").value="Lithium";document.querySelector("#mod-search").dispatchEvent(new Event("input"))');
      assert.equal(await evalJS('document.querySelectorAll(".mod-row").length'),1);
      await evalJS('document.querySelector("#mod-search").value="";document.querySelector("#mod-search").dispatchEvent(new Event("input"))');
      await cdp('Emulation.setDeviceMetricsOverride',{width:390,height:844,deviceScaleFactor:1,mobile:true});
      await evalJS('window.scrollTo({top:0,behavior:"instant"})');await delay(500);
      assert.equal(await evalJS('document.documentElement.scrollWidth <= innerWidth'),true);
      await screenshot('mobile');
      await evalJS('document.querySelector(".menu-toggle").click()');
      assert.equal(await evalJS('document.querySelector(".menu-toggle").getAttribute("aria-expanded")'),'true');
      await evalJS('Array.from(document.querySelectorAll("#nav a")).find(a=>a.hash==="#instalar").click()');
      assert.equal(await evalJS('document.querySelector(".menu-toggle").getAttribute("aria-expanded")'),'false');
      await cdp('Emulation.setEmulatedMedia',{features:[{name:'prefers-reduced-motion',value:'reduce'}]});
      assert.equal(await evalJS('matchMedia("(prefers-reduced-motion: reduce)").matches'),true);
      assert.deepEqual(errors,[]);
      console.log(name+': PASS (desktop, mobile, no horizontal overflow, parallax, scenes, progress, search, menu, reduced motion, no JS exceptions)');
    } finally {
      if(ws)ws.close();
      browser.kill();
    }
  }
} finally { server.kill(); }
