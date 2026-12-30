(() => {
  const motion = window.matchMedia("(prefers-reduced-motion: reduce)");
  const pointer = window.matchMedia("(pointer:fine)");
  const scenery = document.querySelector(".scenery");
  const scenes = Array.from(document.querySelectorAll("[data-layer]"));
  const chapters = Array.from(document.querySelectorAll("[data-world]"));
  const navLinks = Array.from(document.querySelectorAll("#nav a"));
  const rail = document.querySelector(".world-rail");
  let mouseX = 0, mouseY = 0, currentX = 0, currentY = 0, frame = 0, scrollY = 0, currentScene = "valley";
  const render = () => {
    frame = 0;
    const mobile = innerWidth <= 760;
    const p = innerHeight * .45;
    let active = chapters[0];
    for (const el of chapters) {
      if (el.getBoundingClientRect().top <= p) active = el;
    }
    const next = active?.dataset.world || "valley";
    if (next !== currentScene) {
      currentScene = next;
      scenes.forEach(scene => scene.classList.toggle("active", scene.dataset.layer === next));
    }
    const linkedChapters = chapters.filter(chapter => navLinks.some(link => link.hash === "#" + chapter.id));
    let activeNav = linkedChapters[0];
    for (const chapter of linkedChapters) {
      if (chapter.getBoundingClientRect().top <= p) activeNav = chapter;
    }
    navLinks.forEach(link => {
      const selected = link.hash === "#" + activeNav?.id;
      link.classList.toggle("current", selected);
      if (selected) link.setAttribute("aria-current", "location");
      else link.removeAttribute("aria-current");
    });
    const maxScroll = Math.max(1, document.documentElement.scrollHeight - innerHeight);
    rail?.style.setProperty("--progress", Math.max(0, Math.min(1, window.scrollY / maxScroll)).toFixed(5));
    if (motion.matches || mobile) {
      scenery.style.setProperty("--px", "0px");
      scenery.style.setProperty("--py", "0px");
      scenery.style.setProperty("--sy", "0px");
      return;
    }
    currentX += (mouseX - currentX) * .095;
    currentY += (mouseY - currentY) * .095;
    const phase = active?.getBoundingClientRect()?.top || 0;
    scrollY = Math.max(-38, Math.min(38, phase * .045));
    scenery.style.setProperty("--px", currentX.toFixed(2) + "px");
    scenery.style.setProperty("--py", currentY.toFixed(2) + "px");
    scenery.style.setProperty("--sy", scrollY.toFixed(2) + "px");
    if (Math.abs(mouseX - currentX) > .1 || Math.abs(mouseY - currentY) > .1) schedule();
  };
  function schedule(){ if (!frame) frame = requestAnimationFrame(render); }
  window.addEventListener("pointermove", event => {
    if (motion.matches || innerWidth <= 760 || (event.pointerType ? event.pointerType !== "mouse" : !pointer.matches)) return;
    mouseX = (event.clientX/innerWidth - .5) * -95;
    mouseY = (event.clientY/innerHeight - .5) * -65;
    schedule();
  }, {passive:true});
  document.addEventListener("pointerleave", () => {mouseX=0;mouseY=0;schedule();}, {passive:true});
  window.addEventListener("scroll", schedule, {passive:true});
  window.addEventListener("resize", schedule, {passive:true});
  if (motion.addEventListener) motion.addEventListener("change", schedule);
  else if (motion.addListener) motion.addListener(schedule);
  schedule();
  if ("IntersectionObserver" in window && !motion.matches) {
    const reveals=document.querySelectorAll(".reveal");
    document.documentElement.classList.add("motion-ready");
    const observer=new IntersectionObserver(entries=>entries.forEach(entry=>{
      if(entry.isIntersecting){ entry.target.classList.add("visible"); observer.unobserve(entry.target); }
    }),{threshold:.05,rootMargin:"0px 0px 10px"});
    reveals.forEach(el=>observer.observe(el));
  }
})();
