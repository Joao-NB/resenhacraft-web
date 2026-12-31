(() => {
  const root = document.documentElement;
  const media = window.matchMedia("(prefers-reduced-motion: reduce)");
  const scenery = document.querySelector(".scenery");
  const scenes = Array.from(document.querySelectorAll("[data-layer]"));
  const chapters = Array.from(document.querySelectorAll("[data-world]"));
  const navLinks = Array.from(document.querySelectorAll("#nav a"));
  const linked = chapters.filter(chapter => navLinks.some(link => link.hash === "#" + chapter.id));
  const rail = document.querySelector(".world-rail");
  const toggle = document.querySelector("[data-motion-toggle]");
  const label = document.querySelector("[data-motion-label]");
  const sign = document.querySelector(".sign-plant");
  const entries = Array.from(document.querySelectorAll(
    ".hero-content,.chapter-heading,.section-heading,.world-card,.farm-tags,.farm-inner>.button,.download-card,.guide-overview,.guide-step,.performance-card,.catalog-panel,.faq-list"
  ));
  let override = null, enabled = false, frame = 0, scrollDirty = true;
  let targetX = 0, targetY = 0, targetScroll = 0, x = 0, y = 0, sy = 0;
  let activeScene = "", activeNav = "";
  const bound = (v, min, max) => Math.max(min, Math.min(max, v));
  try { override = localStorage.getItem("resenha-motion"); } catch (_) {}
  entries.forEach(el => {
    el.classList.add("motion-enter");
    if (el.classList.contains("world-card")) el.style.setProperty("--enter-delay", (Array.from(el.parentElement.children).indexOf(el) * 125) + "ms");
  });
  function inView(el) {
    if (!el) return false;
    const rect = el.getBoundingClientRect();
    return rect.bottom > 0 && rect.top < window.innerHeight * .94;
  }
  function scanEntries() {
    if (!enabled) return;
    entries.forEach(el => { if (!el.classList.contains("is-in-view") && inView(el)) el.classList.add("is-in-view"); });
    const ground = sign && sign.parentElement;
    if (ground && !sign.classList.contains("is-placed") && inView(ground)) sign.classList.add("is-placed");
  }
  function updateSections() {
    const line = window.innerHeight * .46;
    let active = chapters[0], nav = linked[0];
    for (const el of chapters) if (el.getBoundingClientRect().top <= line) active = el;
    for (const el of linked) if (el.getBoundingClientRect().top <= line) nav = el;
    const next = active ? active.dataset.world : "valley";
    if (next !== activeScene) {
      activeScene = next;
      scenes.forEach(scene => scene.classList.toggle("active", scene.dataset.layer === next));
    }
    if (nav && activeNav !== nav.id) {
      activeNav = nav.id;
      navLinks.forEach(link => {
        const selected = link.hash === "#" + activeNav;
        link.classList.toggle("current", selected);
        if (selected) link.setAttribute("aria-current", "location");
        else link.removeAttribute("aria-current");
      });
    }
    const max = Math.max(1, root.scrollHeight - window.innerHeight);
    if (rail) rail.style.setProperty("--progress", bound(window.scrollY / max, 0, 1).toFixed(5));
    const mobile = window.innerWidth <= 760;
    const amplitude = Math.min(mobile ? 25 : 54, window.innerHeight * .075);
    targetScroll = active ? bound(active.getBoundingClientRect().top * .07, -amplitude, amplitude) : 0;
    scanEntries();
  }
  function render() {
    frame = 0;
    if (scrollDirty) { scrollDirty = false; updateSections(); }
    if (!enabled) { x = y = sy = 0; }
    else {
      x += (targetX - x) * .17; y += (targetY - y) * .17; sy += (targetScroll - sy) * .13;
    }
    scenery.style.setProperty("--px", x.toFixed(2) + "px");
    scenery.style.setProperty("--py", y.toFixed(2) + "px");
    scenery.style.setProperty("--sy", sy.toFixed(2) + "px");
    if (enabled && Math.abs(targetX-x) + Math.abs(targetY-y) + Math.abs(targetScroll-sy) > .3) schedule();
  }
  function schedule() { if (!frame) frame = requestAnimationFrame(render); }
  function refresh() { scrollDirty = true; schedule(); }
  function applyMotion() {
    enabled = override === "on" || (override !== "off" && !media.matches);
    root.dataset.motion = enabled ? "on" : "off";
    toggle.hidden = false;
    toggle.setAttribute("aria-pressed", String(enabled));
    label.textContent = enabled ? "Animações: ligadas" : "Ativar animações";
    targetX = targetY = 0;
    refresh();
  }
  toggle.addEventListener("click", () => {
    override = enabled ? "off" : "on";
    try { localStorage.setItem("resenha-motion", override); } catch (_) {}
    applyMotion();
  });
  function move(event) {
    if (!enabled || (event.pointerType && event.pointerType !== "mouse" && event.pointerType !== "pen")) return;
    const w = Math.max(1, window.innerWidth), h = Math.max(1, window.innerHeight);
    targetX = bound((.5 - event.clientX / w) * 2, -1, 1) * Math.min(150, w * .115);
    targetY = bound((.5 - event.clientY / h) * 2, -1, 1) * Math.min(85, h * .10);
    schedule();
  }
  window.addEventListener("mousemove", move, {passive:true});
  if ("PointerEvent" in window) window.addEventListener("pointermove", move, {passive:true});
  document.addEventListener("mouseleave", () => { targetX = targetY = 0; schedule(); }, {passive:true});
  window.addEventListener("blur", () => { targetX = targetY = 0; schedule(); });
  window.addEventListener("scroll", refresh, {passive:true});
  window.addEventListener("resize", refresh, {passive:true});
  window.addEventListener("load", refresh);
  if (media.addEventListener) media.addEventListener("change", applyMotion);
  else if (media.addListener) media.addListener(applyMotion);
  if ("IntersectionObserver" in window) {
    const observer = new IntersectionObserver(() => { if (enabled) scanEntries(); }, {threshold:.05});
    entries.forEach(el => observer.observe(el));
    if (sign) observer.observe(sign.parentElement);
  }
  applyMotion();
})();
