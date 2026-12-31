(() => {
  "use strict";
  const config=window.RESENHA_CONFIG||{};
  const pack=window.RESENHA_PACK||{mods:[],bytes:0,version:"1.0.0"};
  const server=config.serverAddress||"res3nhacraft.mcsh.gg";
  document.querySelectorAll("[data-server]").forEach(el=>el.textContent=server);
  document.querySelectorAll("[data-count]").forEach(el=>el.textContent=pack.mods.length||104);
  document.querySelectorAll("[data-size]").forEach(el=>el.textContent=pack.bytes?Math.round(pack.bytes/(1024*1024))+" MiB":"521 MiB");
  document.querySelectorAll("[data-version]").forEach(el=>el.textContent=config.version||pack.version);
  document.querySelectorAll("[data-download]").forEach(el=>{
    if(config.download){el.href=config.download;if(/^https:\/\//i.test(config.download))el.removeAttribute("download");}
    else{
      el.removeAttribute("download");
      if(el.classList.contains("button-full")){
        el.removeAttribute("href");el.setAttribute("aria-disabled","true");el.classList.add("button-unavailable");
        el.textContent="Download em preparação";
      }else{el.href="#download";el.textContent="Sobre o download";}
    }
  });
  if(!config.download){
    const note=document.querySelector(".file-note");
    if(note)note.textContent="O arquivo completo está em preparação para distribuição pública. O tutorial e o catálogo já estão disponíveis.";
  }
  let timer;
  function notify(message){
    const t=document.querySelector("#toast");t.hidden=false;t.textContent=message;
    clearTimeout(timer);timer=setTimeout(()=>{t.hidden=true;},2800);
  }
  async function copy(value,button){
    try{
      if(navigator.clipboard&&window.isSecureContext)await navigator.clipboard.writeText(value);
      else{
        const input=document.createElement("textarea");input.value=value;input.style.position="fixed";input.style.opacity="0";document.body.append(input);input.select();
        const success=document.execCommand("copy");input.remove();if(!success)throw new Error("clipboard unavailable");
      }
      notify("Copiado!");
      if(button){
        const label=button.querySelector("[data-copy-label]");
        const original=label?.dataset.original || label?.textContent || "";
        if(label){label.dataset.original=original;label.textContent="Copiado!";}
        button.classList.remove("copied"); void button.offsetWidth; button.classList.add("copied");
        if(!window.matchMedia("(prefers-reduced-motion: reduce)").matches){
          for(let i=0;i<8;i++){
            const spark=document.createElement("i");spark.className="copy-particle";spark.setAttribute("aria-hidden","true");
            const angle=i*Math.PI/4; spark.style.setProperty("--dx",(Math.cos(angle)*75)+"px");spark.style.setProperty("--dy",(Math.sin(angle)*48)+"px");
            button.append(spark);setTimeout(()=>spark.remove(),700);
          }
        }
        clearTimeout(button.copyTimer);button.copyTimer=setTimeout(()=>{button.classList.remove("copied");if(label)label.textContent=original;},2200);
      }
    }catch{notify("Não foi possível copiar. Selecione o texto manualmente.");}
  }
  document.querySelectorAll("[data-copy-server]").forEach(el=>el.addEventListener("click",()=>copy(server,el)));
  document.querySelectorAll("[data-copy]").forEach(el=>el.addEventListener("click",()=>copy(el.dataset.copy,el)));

  const menu=document.querySelector(".menu-toggle"),nav=document.querySelector("#nav");
  function closeMenu(){menu.setAttribute("aria-expanded","false");menu.setAttribute("aria-label","Abrir menu");nav.classList.remove("open");}
  menu.addEventListener("click",()=>{
    if(menu.getAttribute("aria-expanded")==="true"){closeMenu();return;}
    menu.setAttribute("aria-expanded","true");menu.setAttribute("aria-label","Fechar menu");nav.classList.add("open");
  });
  nav.querySelectorAll("a").forEach(a=>a.addEventListener("click",closeMenu));
  document.addEventListener("keydown",e=>{if(e.key==="Escape"&&nav.classList.contains("open")){closeMenu();menu.focus();}});

  // The checklist is local to the current browser. No account or tracking.
  const steps=[...document.querySelectorAll("[data-step]")],progress=document.querySelector("#progress-fill"),progressText=document.querySelector("#progress-label"),progressRole=document.querySelector(".progress-track");
  const key="resenhacraft-install-checklist-v5";
  let saved=[];
  try{saved=JSON.parse(localStorage.getItem(key)||"[]");if(!Array.isArray(saved))saved=[];}catch{}
  steps.forEach(input=>input.checked=saved.includes(input.dataset.step));
  function updateProgress(){
    const complete=steps.filter(el=>el.checked).map(el=>el.dataset.step);
    steps.forEach(el=>el.closest(".step").classList.toggle("is-done",el.checked));
    progress.style.width=(complete.length/steps.length*100)+"%";
    progressText.textContent=complete.length===steps.length?"Tudo pronto para jogar!":complete.length+" de "+steps.length+" etapas";
    progressRole.setAttribute("aria-valuemax",steps.length); progressRole.setAttribute("aria-valuenow",complete.length);
    try{localStorage.setItem(key,JSON.stringify(complete));}catch{}
  }
  steps.forEach(input=>input.addEventListener("change",updateProgress));
  document.querySelector("#reset-progress").addEventListener("click",()=>{steps.forEach(input=>input.checked=false);updateProgress();});
  updateProgress();

  // Official metadata is represented by the exact source ZIP filenames.
  const categories={
    performance: /sodium|lithium|ferritecore|modernfix|entityculling|dynamic.fps|immediatelyfast/i,
    world: /terralith|tectonic|biomesoplenty|smallships|waystones|dungeons.and.taverns|idas-|integrated_api|t_and_t|twilightforest|towns.and.towers|naturalist|crittersandcompanions|friendsandfoes|aquaculture|xaero|lootr/i,
    life: /another.furniture|mcw-|storage.drawers|handson|create|aeronautics|carryon|effortlessbuilding|fallingtree|farmersdelight|farm_and_charm|letsdo|fruitsdelight|supplementaries|toms_storage|quark|sophisticatedbackpacks|sable|MouseTweaks|appleskin/i,
    combat: /mowziesmobs|block_factorys_bosses|bettercombat|combat_roll|corpse|simplyswords|irons_spellbooks|neotinkers|neomantle|oreganized|artifacts|curios|twilightforest/i
  };
  const displayNames={
    another_furniture:"Another Furniture",appleskin:"AppleSkin",aquaculture:"Aquaculture 2",architectury:"Architectury API",
    artifacts:"Artifacts",blueprint:"Blueprint",carryon:"Carry On",create:"Create",createdeco:"Create Deco",
    crittersandcompanions:"Critters and Companions",dungeons_and_taverns:"Dungeons and Taverns",
    dynamic_fps:"Dynamic FPS",effortlessbuilding:"Effortless Building",entity_model_features:"Entity Model Features",
    entity_texture_features:"Entity Texture Features",entityculling:"EntityCulling",fallingtree:"FallingTree",
    farmersdelight:"Farmer's Delight",ferritecore:"FerriteCore",friendsandfoes:"Friends & Foes",fruitsdelight:"Fruits Delight",
    fzzy_config:"Fzzy Config",geckolib:"GeckoLib",getoverit:"Get Over It",idas:"Integrated Dungeons and Structures",
    integrated_api:"Integrated API",irons_lib:"Iron's Lib",irons_spellbooks:"Iron's Spells 'n Spellbooks",jade:"Jade",
    jei:"Just Enough Items",justzoom:"Just Zoom",konkrete:"Konkrete",lambdynlights:"LambDynamicLights",
    lithostitched:"Lithostitched",lithium:"Lithium",lootr:"Lootr",modernfix:"ModernFix",moonlight:"Moonlight Lib",
    mowziesmobs:"Mowzie's Mobs",mousetweaks:"Mouse Tweaks",naturalist:"Naturalist",mantle:"Neo Mantle",
    tconstruct:"Neo Tinkers' Construct",oreganized:"Oreganized",playeranimator:"Player Animator",quark:"Quark",
    resourcefullib:"Resourceful Lib",sable:"Sable",simplyswords:"Simply Swords",sodium:"Sodium",
    sophisticatedbackpacks:"Sophisticated Backpacks",sophisticatedcore:"Sophisticated Core",supplementaries:"Supplementaries",
    t_and_t:"Towns and Towers",tectonic:"Tectonic",terralith:"Terralith",toms_storage:"Tom's Simple Storage",
    twilightforest:"The Twilight Forest",xaerominimap:"Xaero's Minimap",xaeroworldmap:"Xaero's World Map",zeta:"Zeta",
    foundation:"Let's Do — Foundation",farm_and_charm:"Let's Do — Farm & Charm",meadow:"Let's Do — Meadow",wildernature:"Let's Do — Wilder Nature",
    aeronautics_bundled:"Create Aeronautics"
  };
  function friendly(mod){
    if(/create-aeronautics/i.test(mod.name))return "Create Aeronautics";
    if(/Terralith_/.test(mod.name))return "Terralith";
    if(/dungeons-and-taverns/i.test(mod.name))return "Dungeons and Taverns";
    const id=mod.ids.find(id=>displayNames[id]);
    if(id)return displayNames[id];
    return mod.name.replace(/\.jar$/i,"").split(/[-_](?=\d)/)[0].replace(/[-_]/g," ").replace(/\b\w/g,c=>c.toUpperCase());
  }
  const grid=document.querySelector("#catalog-grid"),search=document.querySelector("#mod-search"),filters=[...document.querySelectorAll("[data-filter]")],result=document.querySelector("#mod-result"),toggle=document.querySelector("#toggle-catalog"),empty=document.querySelector("#empty-message");
  let active="all",expanded=false;
  const mods=pack.mods.map(mod=>({...mod,title:friendly(mod)})).sort((a,b)=>a.title.localeCompare(b.title,"pt-BR"));
  function renderMods(){
    const q=search.value.trim().toLowerCase();
    const matches=mods.filter(m=>{
      const content=[m.title,m.name,...m.ids].join(" ").toLowerCase();
      return (!q||content.includes(q))&&(active==="all"||categories[active]?.test(content));
    });
    const all=expanded||Boolean(q)||active!=="all",visible=all?matches:matches.slice(0,12);
    const frag=document.createDocumentFragment();
    for(const mod of visible){
      const article=document.createElement("article");article.className="mod-row";
      const icon=document.createElement("span");icon.className="mod-cube";icon.setAttribute("aria-hidden","true");
      const data=document.createElement("div");
      const h=document.createElement("h3");h.className="mod-title";h.textContent=mod.title;
      const f=document.createElement("p");f.className="mod-file";f.textContent=mod.name;
      data.append(h,f);article.append(icon,data);frag.append(article);
    }
    grid.replaceChildren(frag);
    result.textContent=matches.length+(matches.length===1?" arquivo":" arquivos")+(visible.length<matches.length?" · mostrando "+visible.length:"");
    toggle.hidden=matches.length<=12||q!==""||active!=="all";toggle.textContent=expanded?"Mostrar menos":"Mostrar todos";
    empty.hidden=matches.length>0;
  }
  search.addEventListener("input",renderMods);
  filters.forEach(button=>button.addEventListener("click",()=>{
    active=button.dataset.filter;expanded=false;
    filters.forEach(el=>{el.classList.toggle("active",el===button);el.setAttribute("aria-pressed",String(el===button));});
    renderMods();
  }));
  toggle.addEventListener("click",()=>{expanded=!expanded;renderMods();});
  renderMods();

  // Only embed explicitly configured HTTPS providers or local video files.
  if(config.videoUrl?.trim()){
    try{
      const url=new URL(config.videoUrl,location.href);
      let video;
      if(/\.(mp4|webm|ogg)$/i.test(url.pathname)&&(url.origin===location.origin||url.protocol==="https:"||url.protocol==="file:")){
        video=document.createElement("video");video.src=url.href;video.controls=true;video.preload="metadata";
      }else if(url.protocol==="https:"&&["www.youtube.com","www.youtube-nocookie.com","player.vimeo.com"].includes(url.hostname)){
        video=document.createElement("iframe");video.src=url.href;video.allowFullscreen=true;video.loading="lazy";video.referrerPolicy="strict-origin-when-cross-origin";video.title=config.videoTitle||"Tutorial";
      }
      if(video){
        document.querySelector("#video-preview").replaceChildren(video);
        document.querySelector(".video-card .aside-body p").textContent="Acompanhe o vídeo e consulte o passo a passo acima.";
      }
    }catch(error){console.warn("URL de vídeo inválida.",error);}
  }
})();



