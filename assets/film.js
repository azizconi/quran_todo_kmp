/* Quran Hifz site: the Film page behaviour (scroll scenes, image sequence, strip), the store buttons and the analytics events.
   The kit (assets/kit/kit.js) writes --p on the scroll tracks and runs the language menu; the language pages are built by
   _tools/build_pages.py with the texts already in the markup, so nothing here translates. <html data-base="../"> on language pages. */
(() => {
  const ga = (n, p) => { if (window.qhTrack) window.qhTrack(n, p); };
  const doc = document, html = doc.documentElement, lang = html.lang || 'en';
  const APPSTORE = 'https://apps.apple.com/app/id6797550498';
  const PLAY = 'https://play.google.com/store/apps/details?id=tj.app.quran_todo&referrer=utm_source%3Dlanding%26utm_medium%3Dweb';
  const ua = navigator.userAgent || '';
  const android = /Android/.test(ua);
  const ios = /iPhone|iPad|iPod/.test(ua) || (/Macintosh/.test(ua) && navigator.maxTouchPoints > 1);

  /* "Get the app": straight to the store on a phone, to the final call (QR and both badges) on a computer; own store first */
  if (ios || android) doc.querySelectorAll('[data-get]').forEach((a) => { a.href = ios ? APPSTORE : PLAY; });
  const row = doc.querySelector('.final .stores');
  if (row && android) row.insertBefore(row.querySelector('[data-store="google_play"]'), row.firstChild);

  /* the visitor's choice of language is kept; the root page sends them to it next time */
  doc.querySelectorAll('.lang-menu a, .footer-langs a').forEach((a) => a.addEventListener('click', () => {
    const to = a.getAttribute('lang');
    try { localStorage.setItem('qh_lang', to); } catch (e) {}
    if (to !== lang) ga('lang_change', { from: lang, to });
  }));

  /* analytics (assets/analytics.js; nothing is sent without its ID) */
  const place = (el) => { const s = el.closest('section, header, nav, footer'); return s ? (s.id || s.className.split(' ')[0] || s.tagName.toLowerCase()) : 'page'; };
  doc.addEventListener('click', (e) => {
    const a = e.target.closest && e.target.closest('a.store, [data-get]');
    if (!a) return;
    if (a.classList.contains('store')) ga('store_click', { store: a.dataset.store, place: place(a) });
    else ga('get_click', { place: place(a), to: a.getAttribute('href').indexOf('#') === 0 ? 'store_block' : (a.href.indexOf('apple.com') >= 0 ? 'app_store' : 'google_play') });
  });
  doc.querySelectorAll('details').forEach((d) => d.addEventListener('toggle', () => {
    if (d.open) { const q = d.querySelector('summary'); ga('faq_open', { q: (q && q.dataset.i) || 'faq' }); }
  }));
  /* a section counts as seen when it crosses the middle of the screen (the pinned scenes are many screens tall) */
  const seen = new IntersectionObserver((es) => es.forEach((e) => { if (e.isIntersecting) { ga('section_view', { section: e.target.id }); seen.unobserve(e.target); } }), { rootMargin: '-50% 0px -50% 0px' });
  doc.querySelectorAll('main section[id]').forEach((el) => seen.observe(el));
  doc.querySelectorAll('video').forEach((v) => v.addEventListener('playing', () => ga('video_play', { clip: (v.getAttribute('src') || '').split('/').pop().replace(/\.\w+$/, '') }), { once: true }));
})();

(() => {
  const $ = (s) => document.querySelector(s);
  const clamp = (v, a = 0, b = 1) => Math.min(b, Math.max(a, v));
  const story = $('#story'), rig = $('#rig'), cv = $('#seq'), day = $('#day'), strip = $('#strip'), every = $('#every');
  const rm = matchMedia('(prefers-reduced-motion: reduce)').matches;
  const D = 445, N = 48, B = document.documentElement.dataset.base || '';

  /* ---- image sequence: v 75..287 maps to frames 1..48, then the last frame holds (15% of the scene) ---- */
  const imgs = new Array(N), ok = new Array(N).fill(false), ctx = cv.getContext('2d');
  let cur = 0, shown = -1;
  const url = (i) => B + 'assets/seq/memory_' + String(i + 1).padStart(3, '0') + '.webp';
  const near = (i) => { for (let d = 0; d < N; d++) { if (ok[i - d]) return i - d; if (ok[i + d]) return i + d; } return -1; };
  function draw(force) {
    const i = near(cur); if (i < 0 || (i === shown && !force)) return;
    const im = imgs[i], W = cv.width, H = cv.height; if (!W || !im.naturalWidth) return;
    const s = Math.max(W / im.naturalWidth, H / im.naturalHeight), w = im.naturalWidth * s, h = im.naturalHeight * s;
    ctx.drawImage(im, (W - w) / 2, (H - h) / 2, w, h); shown = i;
  }
  const load = (i) => new Promise((res) => {
    if (imgs[i]) return res();
    const im = new Image(); im.decoding = 'async'; imgs[i] = im;
    im.onload = () => { ok[i] = true; if (near(cur) === i) draw(true); res(); };
    im.onerror = res; im.src = url(i);
  });
  function size() {
    const dpr = Math.min(devicePixelRatio || 1, 2), w = Math.round(cv.clientWidth * dpr), h = Math.round(cv.clientHeight * dpr);
    if (w && (cv.width !== w || cv.height !== h)) { cv.width = w; cv.height = h; draw(true); }
  }
  new ResizeObserver(size).observe(cv); size();
  load(0).then(() => {
    const go = () => {
      const order = []; for (let i = 0; i < N; i += 6) order.push(i);
      for (let i = 0; i < N; i += 2) if (i % 6) order.push(i);
      for (let i = 1; i < N; i += 2) if (i % 6) order.push(i);
      let q = 0, active = 0;
      const pump = () => { while (active < 4 && q < order.length) { active++; load(order[q++]).then(() => { active--; pump(); }); } };
      pump();
    };
    document.readyState === 'complete' ? setTimeout(go, 150) : addEventListener('load', () => setTimeout(go, 250), { once: true });
  });

  /* ---- per-frame work ---- */
  let queued = false;
  function frame() {
    queued = false;
    const vh = innerHeight;
    // story progress, same formula as the kit
    const r = story.getBoundingClientRect();
    const p = rm ? 1 : clamp(-r.top / (r.height - vh));
    const v = p * D;
    cur = Math.round(clamp((v - 75) / 212) * (N - 1));
    draw(false);
    // night to day: the section flips its theme at the midpoint of the colour change
    const rd = day.getBoundingClientRect();
    const pd = rm ? 1 : clamp(-rd.top / (rd.height - vh));
    const a = clamp((pd - .02) / .44), be = a * a * (3 - 2 * a);
    const t = be > .5 ? 'light' : 'dark';
    if (day.dataset.theme !== t) { day.dataset.theme = t; window.Kit && Kit.request(); }
  }
  function req() { if (!queued) { queued = true; requestAnimationFrame(frame); } }
  rig.addEventListener('animationend', () => rig.classList.add('is-sharp'));
  if (rm) rig.classList.add('is-sharp');
  addEventListener('scroll', req, { passive: true });

  /* ---- scene 6 strip width ---- */
  function measure() {
    const m = Math.max(0, strip.scrollWidth - every.clientWidth);
    every.style.setProperty('--max', m);
    req();
  }
  addEventListener('resize', measure);
  addEventListener('load', measure);
  if (document.fonts && document.fonts.ready) document.fonts.ready.then(measure);
  measure(); req();
})();
