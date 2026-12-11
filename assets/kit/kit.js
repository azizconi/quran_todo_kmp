/* ==========================================================================
   Quran Hifz site kit, round 2: behaviour. Plain JS, one global: window.Kit.
   <script src="kit/kit.js" defer></script>   Everything starts by itself on DOMContentLoaded.

   USAGE (markup lives in kit.css; this is what each attribute does)
   data-scroll[="pin|cross"] [data-steps="3"] [data-range="600"]
       writes --p (0..1) on the element; with data-steps also --step and data-step (0-based).
       pin (default): 0 when the track's top meets the viewport top, 1 when its bottom meets the viewport bottom.
       cross: 0 when it enters at the bottom, 1 when it has left at the top.  data-range: px scrolled past its top.
   data-carousel            scroll-snap track + control pill (built here). Videos inside play one at a time.
   data-wordlight           words fade from grey to bright as the paragraph crosses the screen.
   canvas[data-sequence="x_###.webp"][data-frames="48"]   draws frame floor(p*(n-1)) of the nearest [data-scroll].
   video                    outside carousels: muted, looping, plays at 50% visible, pauses otherwise. data-manual opts out.
   nav.nav                  gets .is-solid after 40px; data-auto follows the data-theme of the section under it.
   [data-lang]              language menu (button.lang-btn + ul.lang-menu; empty ul is filled with the 18 languages).
   Kit.rm                   true when the visitor prefers reduced motion (end states, no autoplay).
   Kit.phone(el)            add side buttons and the side edge to an .iphone created later.
   Kit.tick(fn)             fn(now) is called each frame while it returns true.  Kit.request() asks for a frame.
   ========================================================================== */
{
  'use strict';
  const doc = document, root = doc.documentElement;
  const rmQuery = matchMedia('(prefers-reduced-motion: reduce)');
  const clamp = (v, a = 0, b = 1) => Math.min(b, Math.max(a, v));
  const $$ = (sel, ctx = doc) => Array.from(ctx.querySelectorAll(sel));
  const Kit = window.Kit = { rm: rmQuery.matches };
  if (Kit.rm) root.classList.add('rm');
  rmQuery.addEventListener('change', () => { location.reload(); });

  const LANGS = [['English', 'en'], ['العربية', 'ar'], ['Türkçe', 'tr'], ['فارسی', 'fa'], ['Русский', 'ru'], ['Français', 'fr'],
    ['Bahasa Melayu', 'ms'], ['Oʻzbekcha', 'uz'], ['Kiswahili', 'sw'], ['Deutsch', 'de'], ['中文', 'zh'], ['Тоҷикӣ', 'tg'],
    ['Bosanski', 'bs'], ['Português', 'pt'], ['தமிழ்', 'ta'], ['Українська', 'uk'], ['Tiếng Việt', 'vi'], ['日本語', 'ja']];
  Kit.langs = LANGS;

  /* ---------- one rAF loop ---------- */
  let dirty = true, queued = false;
  const tickers = new Set();
  const scrollItems = [];
  const visible = new Set();
  const subs = new WeakMap();
  let vh = innerHeight, navEl = null, navAuto = false, lastSolid = null;

  function request() { dirty = true; if (!queued) { queued = true; requestAnimationFrame(frame); } }
  Kit.request = request;
  Kit.tick = (fn) => { tickers.add(fn); request(); };

  function frame(now) {
    queued = false;
    if (dirty) { dirty = false; update(); }
    let alive = false;
    tickers.forEach((fn) => { if (fn(now)) alive = true; else tickers.delete(fn); });
    if (alive || dirty) request();
  }

  function update() {
    visible.forEach(updateScroll);
    updateWords();
    if (navEl) {
      const solid = scrollY > 40;
      if (solid !== lastSolid) { lastSolid = solid; navEl.classList.toggle('is-solid', solid); }
      if (navAuto) {
        const r = navEl.getBoundingClientRect();
        const list = doc.elementsFromPoint(innerWidth / 2, r.bottom + 2);
        for (const e of list) {
          if (navEl.contains(e)) continue;
          const t = e.closest('[data-theme]');
          if (t && t !== navEl) { if (navEl.dataset.theme !== t.dataset.theme) navEl.dataset.theme = t.dataset.theme; break; }
        }
      }
    }
  }

  /* ---------- scroll engine ---------- */
  function updateScroll(el) {
    const steps = +el.dataset.steps || 0;
    let p;
    if (Kit.rm) p = 1;
    else {
      const r = el.getBoundingClientRect();
      const mode = el.dataset.scroll, range = +el.dataset.range;
      if (range) p = clamp(-r.top / range);
      else if (mode === 'cross') p = clamp((vh - r.top) / (vh + r.height));
      else p = r.height - vh > 1 ? clamp(-r.top / (r.height - vh)) : clamp((vh - r.top) / (vh + r.height));
    }
    if (el._p === p) return;
    el._p = p;
    el.style.setProperty('--p', p.toFixed(4));
    if (steps) {
      const s = Math.min(steps - 1, Math.floor(p * steps));
      if (el._s !== s) { el._s = s; el.style.setProperty('--step', s); el.dataset.step = s; }
    }
    const list = subs.get(el);
    if (list) list.forEach((fn) => fn(p));
  }
  function onScroll(el, fn) { let l = subs.get(el); if (!l) subs.set(el, l = []); l.push(fn); if (el._p != null) fn(el._p); }

  function initScroll() {
    $$('[data-scroll]').forEach((el) => scrollItems.push(el));
    scrollItems.forEach(updateScroll);
    if (Kit.rm) return;
    const io = new IntersectionObserver((es) => {
      es.forEach((e) => { if (e.isIntersecting) visible.add(e.target); else { visible.delete(e.target); updateScroll(e.target); } });
      request();
    }, { rootMargin: '60% 0px' });
    scrollItems.forEach((el) => io.observe(el));
  }

  /* ---------- iPhone: side buttons and the side edge ---------- */
  function phone(el) {
    if (el._hw) return; el._hw = 1;
    const mk = (cls, style) => { const i = doc.createElement('i'); i.className = cls; if (style) i.style.cssText = style; i.setAttribute('aria-hidden', 'true'); return i; };
    const f = doc.createDocumentFragment();
    for (let k = 11; k >= 1; k--) f.append(mk('sl', '--k:' + k));
    ['hw-l hw-action', 'hw-l hw-up', 'hw-l hw-down', 'hw-r hw-power', 'hw-r hw-ctrl'].forEach((c) => f.append(mk('hw ' + c)));
    el.insertBefore(f, el.firstChild);
  }
  Kit.phone = phone;

  /* ---------- word light ---------- */
  function initWordlight() {
    $$('[data-wordlight]').forEach((el) => {
      el.classList.add('wordlight');
      const words = [];
      const walk = (node) => {
        Array.from(node.childNodes).forEach((n) => {
          if (n.nodeType === 3) {
            const frag = doc.createDocumentFragment();
            n.textContent.split(/(\s+)/).forEach((t) => {
              if (!t) return;
              if (/^\s+$/.test(t)) { frag.append(t); return; }
              const s = doc.createElement('span'); s.className = 'w'; s.textContent = t; words.push(s); frag.append(s);
            });
            n.replaceWith(frag);
          } else if (n.nodeType === 1) walk(n);
        });
      };
      walk(el);
      let lit = 0;
      const set = (p) => {
        const n = Math.round(p * words.length);
        if (n === lit) return;
        for (let i = Math.min(n, lit); i < Math.max(n, lit); i++) words[i].classList.toggle('is-lit', i < n);
        lit = n;
      };
      if (Kit.rm) { words.forEach((w) => w.classList.add('is-lit')); return; }
      new IntersectionObserver((es) => { es.forEach((e) => { if (e.isIntersecting) wlVisible.add(el); else wlVisible.delete(el); }); request(); }, { rootMargin: '10% 0px' }).observe(el);
      el._setWords = set;
    });
  }
  const wlVisible = new Set();
  function updateWords() {
    wlVisible.forEach((el) => {
      const r = el.getBoundingClientRect();
      el._setWords(clamp((vh * .86 - r.top) / (vh * .42 + r.height)));
    });
  }

  /* ---------- image sequence ---------- */
  function initSequences() {
    $$('canvas[data-sequence]').forEach((cv) => {
      const pat = cv.dataset.sequence, n = Math.max(1, +cv.dataset.frames || 1);
      const imgs = new Array(n), ok = new Array(n).fill(false);
      const ctx = cv.getContext('2d');
      let cur = 0, shown = -1;
      const url = (i) => pat.replace('###', String(i + 1).padStart(3, '0'));
      const load = (i) => new Promise((res) => {
        if (imgs[i]) return res();
        const im = new Image(); im.decoding = 'async'; imgs[i] = im;
        im.onload = () => { ok[i] = true; if (nearest(cur) === i || shown < 0) draw(true); res(); };
        im.onerror = res; im.src = url(i);
      });
      const nearest = (i) => { for (let d = 0; d < n; d++) { if (ok[i - d]) return i - d; if (ok[i + d]) return i + d; } return -1; };
      const size = () => {
        const dpr = Math.min(devicePixelRatio || 1, 2), w = Math.round(cv.clientWidth * dpr), h = Math.round(cv.clientHeight * dpr);
        if (w && (cv.width !== w || cv.height !== h)) { cv.width = w; cv.height = h; draw(true); }
      };
      const draw = (force) => {
        const i = nearest(cur); if (i < 0 || (i === shown && !force)) return;
        const im = imgs[i], W = cv.width, H = cv.height; if (!W || !im.naturalWidth) return;
        const s = Math.max(W / im.naturalWidth, H / im.naturalHeight);
        const w = im.naturalWidth * s, h = im.naturalHeight * s;
        ctx.drawImage(im, (W - w) / 2, (H - h) / 2, w, h); shown = i;
      };
      const setP = (p) => { cur = Math.round(clamp(p) * (n - 1)); draw(false); };
      load(0).then(() => {
        const rest = () => {
          const order = []; for (let i = 0; i < n; i += 6) order.push(i);
          for (let i = 0; i < n; i += 2) if (i % 6) order.push(i);
          for (let i = 1; i < n; i += 2) if (i % 6) order.push(i);
          let q = 0, active = 0;
          const pump = () => { while (active < 4 && q < order.length) { active++; load(order[q++]).then(() => { active--; pump(); }); } };
          pump();
        };
        if (doc.readyState === 'complete') setTimeout(rest, 200); else addEventListener('load', () => setTimeout(rest, 300), { once: true });
      });
      new ResizeObserver(size).observe(cv); size();
      const host = cv.closest('[data-scroll]');
      if (host) onScroll(host, setP);
      else if (Kit.rm) setP(1);
      else Kit.tick(() => { const r = cv.getBoundingClientRect(); if (r.bottom > 0 && r.top < vh) setP((vh - r.top) / (vh + r.height)); return false; });
      if (Kit.rm) setP(1);
    });
  }

  /* ---------- video manager ---------- */
  function video(v) {
    if (v._vm || v.closest('[data-carousel]') || v.hasAttribute('data-manual')) return; v._vm = 1;
    v.muted = true; v.setAttribute('playsinline', ''); v.playsInline = true;
    if (!v.hasAttribute('preload')) v.preload = 'none';
    if (!v.hasAttribute('data-once')) v.loop = true;
    if (Kit.rm) return;
    new IntersectionObserver((es) => es.forEach((e) => {
      const on = e.isIntersecting && e.intersectionRatio >= .5 && !doc.hidden;
      if (on) { if (v.preload === 'none') v.preload = 'auto'; const p = v.play(); if (p) p.catch(() => {}); } else v.pause();
    }), { threshold: [0, .5, 1] }).observe(v);
  }
  Kit.video = video;

  /* ---------- carousel ---------- */
  const SVG = {
    play: '<svg class="i-play" viewBox="0 0 18 18" fill="currentColor"><path d="M4.5 2.6v12.8a.8.8 0 0 0 1.2.7l10.2-6.4a.8.8 0 0 0 0-1.4L5.7 1.9a.8.8 0 0 0-1.2.7z"/></svg>',
    pause: '<svg class="i-pause" viewBox="0 0 18 18" fill="currentColor"><rect x="3.5" y="2" width="4" height="14" rx="1.2"/><rect x="10.5" y="2" width="4" height="14" rx="1.2"/></svg>',
    prev: '<svg viewBox="0 0 18 18" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round" stroke-linejoin="round"><path d="M11 3.5 5.5 9l5.5 5.5"/></svg>',
    next: '<svg viewBox="0 0 18 18" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round" stroke-linejoin="round"><path d="M7 3.5 12.5 9 7 14.5"/></svg>'
  };
  function carousel(rootEl) {
    const track = rootEl.querySelector('.carousel-track');
    const cards = Array.from(track.querySelectorAll(':scope > .carousel-card'));
    const rtl = getComputedStyle(rootEl).direction === 'rtl';
    let idx = 0, userPaused = Kit.rm, inView = false, lockUntil = 0, t0 = 0, lastProg = -1;
    const vids = cards.map((c) => { const v = c.querySelector('video'); if (v) { v.muted = true; v.playsInline = true; v.setAttribute('playsinline', ''); v.loop = false; if (!v.hasAttribute('preload')) v.preload = 'none'; } return v; });

    const ctl = doc.createElement('div');
    ctl.className = 'carousel-ctl'; ctl.dataset.state = userPaused ? 'paused' : 'playing';
    const btn = (cls, label, html) => { const b = doc.createElement('button'); b.type = 'button'; b.className = 'car-btn ' + cls; b.setAttribute('aria-label', label); b.innerHTML = html; return b; };
    const prev = btn('car-arrow car-prev', 'Previous', rtl ? SVG.next : SVG.prev);
    const next = btn('car-arrow car-next', 'Next', rtl ? SVG.prev : SVG.next);
    const pill = doc.createElement('div'); pill.className = 'car-pill';
    const dots = cards.map((c, i) => {
      const d = doc.createElement('button'); d.type = 'button'; d.className = 'car-dot';
      d.setAttribute('aria-label', 'Show card ' + (i + 1) + ' of ' + cards.length); d.innerHTML = '<span><i></i></span>';
      d.addEventListener('click', () => go(i)); pill.append(d); return d;
    });
    const play = btn('car-play', userPaused ? 'Play' : 'Pause', SVG.play + SVG.pause);
    ctl.append(prev, pill, next, play); rootEl.append(ctl);

    track.tabIndex = 0; track.setAttribute('role', 'region');
    if (!track.hasAttribute('aria-label')) track.setAttribute('aria-label', 'Highlights');
    track.setAttribute('aria-roledescription', 'carousel');

    const padStart = () => parseFloat(getComputedStyle(track).scrollPaddingInlineStart || getComputedStyle(track).scrollPaddingLeft) || 0;
    function nearest() {
      const tr = track.getBoundingClientRect(), pad = padStart();
      if (Math.abs(track.scrollLeft) + track.clientWidth >= track.scrollWidth - 2) return cards.length - 1;
      let best = 0, bd = 1e9;
      cards.forEach((c, i) => { const r = c.getBoundingClientRect(); const d = Math.abs(rtl ? (tr.right - pad - r.right) : (r.left - tr.left - pad)); if (d < bd) { bd = d; best = i; } });
      return best;
    }
    function setActive(i, force) {
      if (i === idx && !force) return;
      const old = vids[idx]; if (old && i !== idx) old.pause();
      idx = i; t0 = performance.now(); lastProg = -1;
      dots.forEach((d, k) => { if (k === i) d.setAttribute('aria-current', 'true'); else d.removeAttribute('aria-current'); d.style.removeProperty('--prog'); });
      prev.disabled = i === 0; next.disabled = i === cards.length - 1;
      const v = vids[i]; if (v) { try { v.currentTime = 0; } catch (e) {} }
      sync();
    }
    function sync() {
      const run = !userPaused && inView && !Kit.rm;
      vids.forEach((v, k) => {
        if (!v) return;
        if (k === idx && run) { if (v.preload === 'none') v.preload = 'auto'; const p = v.play(); if (p) p.catch(() => {}); } else v.pause();
      });
      if (run) Kit.tick(step);
    }
    function go(i, fromAuto) {
      i = clamp(i, 0, cards.length - 1);
      const c = cards[i], tr = track.getBoundingClientRect(), r = c.getBoundingClientRect(), pad = padStart();
      const delta = rtl ? r.right - (tr.right - pad) : r.left - tr.left - pad;
      lockUntil = performance.now() + 800;
      track.scrollBy({ left: delta, behavior: Kit.rm ? 'auto' : 'smooth' });
      setActive(i, !!fromAuto);
    }
    function step(now) {
      const run = !userPaused && inView && !Kit.rm;
      if (!run) return false;
      const v = vids[idx]; let p, ended;
      if (v && v.duration > 0 && !isNaN(v.duration)) { p = v.currentTime / v.duration; ended = v.ended; }
      else if (v) { p = 0; ended = false; }
      else { const dur = +cards[idx].dataset.duration || 5000; p = (now - t0) / dur; ended = p >= 1; }
      p = clamp(p);
      if (Math.abs(p - lastProg) > .002) { lastProg = p; dots[idx].style.setProperty('--prog', p.toFixed(3)); }
      if (ended) { go(idx + 1 >= cards.length ? 0 : idx + 1, true); return true; }
      return true;
    }
    vids.forEach((v, k) => v && v.addEventListener('ended', () => { if (k === idx) request(); }));

    prev.addEventListener('click', () => go(idx - 1));
    next.addEventListener('click', () => go(idx + 1));
    play.addEventListener('click', () => {
      userPaused = !userPaused; ctl.dataset.state = userPaused ? 'paused' : 'playing';
      play.setAttribute('aria-label', userPaused ? 'Play' : 'Pause'); sync();
    });
    track.addEventListener('keydown', (e) => {
      const k = e.key;
      if (k === 'ArrowRight' || k === 'ArrowLeft') { e.preventDefault(); go(idx + ((k === 'ArrowRight') === !rtl ? 1 : -1)); }
      else if (k === 'Home') { e.preventDefault(); go(0); } else if (k === 'End') { e.preventDefault(); go(cards.length - 1); }
    });
    let sraf = 0;
    track.addEventListener('scroll', () => {
      if (sraf || performance.now() < lockUntil) return;
      sraf = requestAnimationFrame(() => { sraf = 0; setActive(nearest()); });
    }, { passive: true });
    if ('onscrollend' in track) track.addEventListener('scrollend', () => { lockUntil = 0; setActive(nearest()); });
    new IntersectionObserver((es) => { inView = es[0].intersectionRatio > .25; sync(); }, { threshold: [0, .25, .5] }).observe(rootEl);
    doc.addEventListener('visibilitychange', () => { if (doc.hidden) vids.forEach((v) => v && v.pause()); else sync(); });
    setActive(0, true);
  }

  /* ---------- language menu ---------- */
  function initLang(box) {
    const btn = box.querySelector('.lang-btn'), menu = box.querySelector('.lang-menu');
    if (!btn || !menu) return;
    if (!menu.children.length) {
      menu.innerHTML = LANGS.map((l, i) => '<li role="none"><a role="menuitem" href="#" lang="' + l[1] + '"' + (/[؀-ۿ]/.test(l[0]) ? ' dir="rtl"' : '') + (i === 0 ? ' aria-current="true"' : '') + '>' + l[0] + '</a></li>').join('');
    }
    menu.setAttribute('role', 'menu'); btn.setAttribute('aria-haspopup', 'true');
    const items = () => Array.from(menu.querySelectorAll('a'));
    let open = false;
    function setOpen(v, focusBtn) {
      open = v; btn.setAttribute('aria-expanded', v);
      if (v) { menu.hidden = false; requestAnimationFrame(() => menu.classList.add('is-open')); }
      else { menu.classList.remove('is-open'); setTimeout(() => { if (!open) menu.hidden = true; }, 250); if (focusBtn) btn.focus(); }
    }
    btn.addEventListener('click', () => { setOpen(!open); if (open) setTimeout(() => { const cur = menu.querySelector('[aria-current="true"]') || items()[0]; cur && cur.focus(); }, 30); });
    btn.addEventListener('keydown', (e) => { if (e.key === 'ArrowDown') { e.preventDefault(); setOpen(true); setTimeout(() => items()[0].focus(), 30); } });
    menu.addEventListener('keydown', (e) => {
      const a = items(), i = a.indexOf(doc.activeElement);
      if (e.key === 'ArrowDown') { e.preventDefault(); a[(i + 1) % a.length].focus(); }
      else if (e.key === 'ArrowUp') { e.preventDefault(); a[(i - 1 + a.length) % a.length].focus(); }
      else if (e.key === 'Home') { e.preventDefault(); a[0].focus(); }
      else if (e.key === 'End') { e.preventDefault(); a[a.length - 1].focus(); }
      else if (e.key === 'Tab') setOpen(false);
    });
    menu.addEventListener('click', (e) => {
      const a = e.target.closest('a'); if (!a) return;
      if (a.getAttribute('href') === '#') e.preventDefault();
      items().forEach((x) => x.removeAttribute('aria-current')); a.setAttribute('aria-current', 'true');
      const s = btn.querySelector('span'); if (s) s.textContent = a.textContent;
      setOpen(false, true);
    });
    doc.addEventListener('keydown', (e) => { if (e.key === 'Escape' && open) { e.stopPropagation(); setOpen(false, true); } });
    doc.addEventListener('pointerdown', (e) => { if (open && !box.contains(e.target)) setOpen(false); });
  }

  /* ---------- start ---------- */
  function init() {
    vh = innerHeight;
    $$('.iphone').forEach(phone);
    navEl = doc.querySelector('.nav:not(.is-static)'); navAuto = !!(navEl && navEl.hasAttribute('data-auto'));
    $$('.nav.is-static').forEach((n) => n.classList.add('is-solid'));
    initScroll(); initWordlight(); initSequences();
    $$('video').forEach(video);
    $$('[data-carousel]').forEach(carousel);
    $$('[data-lang]').forEach(initLang);
    addEventListener('scroll', request, { passive: true });
    addEventListener('resize', () => { vh = innerHeight; scrollItems.forEach((el) => { el._p = -1; }); request(); }, { passive: true });
    request();
  }
  if (doc.readyState === 'loading') doc.addEventListener('DOMContentLoaded', init); else init();
}
