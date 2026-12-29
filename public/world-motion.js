(() => {
  const motion = window.matchMedia("(prefers-reduced-motion: reduce)");
  const pointer = window.matchMedia("(pointer:fine)");
  const scenery = document.querySelector(".scenery");
  const scenes = Array.from(document.querySelectorAll("[data-layer]"));
  const chapters = Array.from(document.querySelectorAll("[data-world]"));
  const navLinks = Array.from(document.querySelectorAll("#nav a"));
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
    navLinks.forEach(link => link.classList.toggle("current", link.getAttribute("href") === "#" + active?.id));
    if (motion.matches || mobile) {
      scenery.style.setProperty("--px", "0px");
      scenery.style.setProperty("--py", "0px");
      scenery.style.setProperty("--sy", "0px");
      return;
    }
    currentX += (mouseX - currentX) * .12;
    currentY += (mouseY - currentY) * .12;
    const phase = active?.getBoundingClientRect()?.top || 0;
    scrollY = Math.max(-24, Math.min(24, phase * .035));
    scenery.style.setProperty("--px", currentX.toFixed(2) + "px");
    scenery.style.setProperty("--py", currentY.toFixed(2) + "px");
    scenery.style.setProperty("--sy", scrollY.toFixed(2) + "px");
    if (Math.abs(mouseX - currentX) > .1 || Math.abs(mouseY - currentY) > .1) schedule();
  };
  function schedule(){ if (!frame) frame = requestAnimationFrame(render); }
  window.addEventListener("pointermove", event => {
    if (motion.matches || !pointer.matches || innerWidth <= 760) return;
    mouseX = (event.clientX/innerWidth - .5) * -19;
    mouseY = (event.clientY/innerHeight - .5) * -13;
    schedule();
  }, {passive:true});
  document.addEventListener("pointerleave", () => {mouseX=0;mouseY=0;schedule();}, {passive:true});
  window.addEventListener("scroll", schedule, {passive:true});
  window.addEventListener("resize", schedule, {passive:true});
  motion.addEventListener("change", schedule);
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
