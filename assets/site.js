(function () {
  var LANGS = window.QH_LANGS, T = window.QH_T, H1 = window.QH_H1, LS = window.QH_LS;
  var CODES = LANGS.map(function (l) { return l.code; });
  function track(n, p) { if (window.qhTrack) window.qhTrack(n, p); }
  var reduce = matchMedia("(prefers-reduced-motion: reduce)").matches;
  var APPSTORE = "https://apps.apple.com/app/id6797550498";
  var PLAY = "https://play.google.com/store/apps/details?id=tj.app.quran_todo&referrer=utm_source%3Dlanding%26utm_medium%3Dweb";
    /* screens we only have in some languages, and what to show instead */
  var ONLY = { "06_mushaf": ["ru"] }, INSTEAD = { "06_mushaf": "04_follow" };
  /* the languages we have app screenshots in; the others show the English ones */
  var SHOTS = ["en", "ru", "tr", "tg", "uz"];
  var NOVOICE = ["today", "plan", "listen", "report", "wallpaper", "meanings"];
  var VIDEOS = { ru: NOVOICE.concat(["memory", "follow"]), en: NOVOICE, tr: NOVOICE, tg: NOVOICE, uz: NOVOICE };

  /* English is the markup itself */
  T.en = { dl_on: "Download on the", get_on: "Get it on" };
  if (!window.QH_FIXED) document.querySelectorAll("[data-i]").forEach(function (el) { T.en[el.dataset.i] = el.textContent; });

  /* language: each language has its own page (/ar/, /tr/...; English is the root). The root's <head> sends a visitor to the page
     of their language (?lang= > saved choice > device language); a language page sets QH_FIXED and QH_BASE ("../"). */
  var FIXED = window.QH_FIXED || null, BASE = FIXED ? "../" : "";
  var lang = FIXED || "en";

  function shot(n) { var l = SHOTS.indexOf(lang) >= 0 ? lang : "en"; if (ONLY[n] && ONLY[n].indexOf(l) < 0) n = INSTEAD[n]; return BASE + "assets/" + l + "/" + n + ".webp"; }
  function tr(k) { var v = T[lang] && T[lang][k]; return v != null ? v : T.en[k]; }

  /* the phones: one screen each */
  var EDGES = ""; for (var z = 10; z >= 1; z--) EDGES += '<i class="edge' + (z === 10 ? " last" : "") + '" style="--z:' + z + '"></i>';
  var SHELL = EDGES + '<i class="btn l act"></i><i class="btn l vu"></i><i class="btn l vd"></i><i class="btn r pw"></i><i class="btn r cc"></i>' +
    '<div class="body"></div><i class="ant t1"></i><i class="ant t2"></i><i class="ant l1"></i><i class="ant r1"></i>' +
    '<div class="glass"></div><div class="screen"><img data-shot="{S}" alt="" loading="lazy"></div><div class="glare"></div>';
  document.querySelectorAll("[data-phone]").forEach(function (el) { el.innerHTML = SHELL.replace("{S}", el.dataset.phone); });

  /* the cards: the phone of the app's onboarding (black bezel, cut by the card's bottom), the real screen in it; on the Russian page
     the real screen recordings of the app play while the card is in view */
  document.querySelectorAll("[data-sp]").forEach(function (el) {
    el.innerHTML = '<div class="scr"><img data-shot="' + el.dataset.sp + '" alt="" loading="lazy"></div>';
  });
  var cardIO = null;
  function cardVideos() {
    if (cardIO) { cardIO.disconnect(); cardIO = null; }
    document.querySelectorAll("[data-sp] video").forEach(function (v) { v.remove(); });
    /* the real app recordings: Russian has all of them; en, tr, tg, uz have the ones that need no voice; a language without its own
       app screens takes the English ones (as for the screenshots) */
    var vl = SHOTS.indexOf(lang) >= 0 ? lang : "en", have = VIDEOS[vl] || [];
    var io = cardIO = new IntersectionObserver(function (es) {
      es.forEach(function (e) {
        var el = e.target, v = el.querySelector("video");
        if (e.isIntersecting) {
          if (!v) {
            v = document.createElement("video");
            v.muted = true; v.loop = true; v.playsInline = true; v.setAttribute("playsinline", ""); v.preload = "auto";
            v.src = BASE + "assets/video/" + vl + "/" + el.dataset.video + ".mp4";
            v.addEventListener("playing", function () { v.classList.add("on"); });
            v.addEventListener("playing", function () { track("video_play", { clip: el.dataset.video }); }, { once: true });
            el.querySelector(".scr").appendChild(v);
          }
          var pr = v.play(); if (pr && pr.catch) pr.catch(function () {});
        } else if (v) v.pause();
      });
    }, { threshold: 0.35 });
    document.querySelectorAll("[data-video]").forEach(function (el) { if (have.indexOf(el.dataset.video) >= 0) io.observe(el); });
  }

  /* store buttons: the visitor's own store first */
  var APPLE = '<svg viewBox="0 0 24 24" fill="currentColor"><path d="M16.37 12.6c-.02-2.2 1.8-3.26 1.88-3.31-1.03-1.5-2.62-1.7-3.18-1.72-1.35-.14-2.64.8-3.33.8-.69 0-1.74-.78-2.87-.76-1.47.02-2.83.86-3.59 2.18-1.53 2.66-.39 6.6 1.1 8.75.73 1.05 1.6 2.24 2.73 2.2 1.1-.05 1.51-.71 2.84-.71 1.32 0 1.7.71 2.86.69 1.18-.02 1.93-1.07 2.650-2.13.84-1.22 1.18-2.4 1.2-2.46-.03-.01-2.3-.88-2.3-3.5zM14.2 6.13c.6-.73 1.01-1.75.9-2.76-.87.04-1.92.58-2.54 1.3-.56.64-1.05 1.67-.92 2.66.97.08 1.96-.49 2.56-1.2z"/></svg>';
  var GP = '<svg viewBox="0 0 24 24"><path fill="#34A853" d="M3.6 2.2 13.4 12l-9.8 9.8c-.36-.2-.6-.6-.6-1.07V3.27c0-.47.24-.87.6-1.07z"/><path fill="#4285F4" d="m16.8 8.6-3.4 3.4-9.8-9.8c.3-.17.69-.19 1.03 0z"/><path fill="#FBBC04" d="m20.4 10.7-3.6-2.1-3.4 3.4 3.4 3.4 3.6-2.1c.75-.43.75-1.17 0-1.6z"/><path fill="#EA4335" d="m16.8 15.4-3.4-3.4-9.8 9.8c.34.19.73.17 1.03 0z"/></svg>';
  var android = /Android/.test(navigator.userAgent || "");
  function stores() {
    var a = '<a class="store' + (android ? ' alt' : '') + '" href="' + APPSTORE + '">' + APPLE + '<span><small>' + tr("dl_on") + '</small><b>App Store</b></span></a>';
    var g = '<a class="store' + (android ? '' : ' alt') + '" href="' + PLAY + '">' + GP + '<span><small>' + tr("get_on") + '</small><b>Google Play</b></span></a>';
    var html = android ? g + a : a + g;
    document.querySelectorAll("[data-stores]").forEach(function (el) { el.innerHTML = html; });
  }

  /* language menu */
  var lroot = document.getElementById("lang"), lbtn = document.getElementById("lbtn"), lmenu = document.getElementById("lmenu"), lcur = document.getElementById("lcur");
  lmenu.innerHTML = LANGS.map(function (l) { return '<button role="option" data-l="' + l.code + '"><span dir="auto">' + l.name + '</span><small>' + l.code.toUpperCase() + '</small></button>'; }).join("");
  lbtn.onclick = function (e) { e.stopPropagation(); var o = lroot.classList.toggle("open"); lbtn.setAttribute("aria-expanded", o); };
  document.addEventListener("click", function () { lroot.classList.remove("open"); lbtn.setAttribute("aria-expanded", "false"); });
  lmenu.querySelectorAll("button").forEach(function (b) {
    b.onclick = function () {
      try { localStorage.setItem("qh_lang", b.dataset.l); } catch (e) {}
      track("lang_change", { from: lang, to: b.dataset.l });
      if (b.dataset.l !== lang) location.href = BASE + (b.dataset.l === "en" ? "" : b.dataset.l + "/") + location.hash;
    };
  });

  function apply(l) {
    lang = l;
    document.documentElement.lang = l;
    var rtl = LANGS.some(function (x) { return x.code === l && x.rtl; });
    document.documentElement.dir = rtl ? "rtl" : "ltr";
    lcur.textContent = l.toUpperCase();
    lmenu.querySelectorAll("button").forEach(function (b) { b.classList.toggle("on", b.dataset.l === l); });
    if (!FIXED) document.querySelectorAll("[data-i]").forEach(function (el) { el.textContent = tr(el.dataset.i); });
    document.querySelectorAll("img[data-shot]").forEach(function (im) { im.src = shot(im.dataset.shot); });
    cardVideos();
    var h = H1[l], last = h.length - 1;
    var gap = (l === "zh" || l === "ja") ? "<wbr>" : " ";
    document.getElementById("h1").innerHTML = h.slice(0, last).join(gap) + gap + h[last].replace(" class='s'", "");
    var ruDocs = (l === "ru" || l === "tg" || l === "uz");
    document.getElementById("privacyLink").href = BASE + (ruDocs ? "privacy/ru.html" : "privacy/");
    document.getElementById("supportLink").href = BASE + (ruDocs ? "support/ru.html" : "support/");
    if (!FIXED) document.title = "Quran Hifz — " + h.map(function (w) { return w.replace(/<[^>]+>/g, ""); }).join(" ");
    stores();
    if (typeof track !== "undefined" && track) { track.scrollLeft = 0; arrows(); }
  }

  /* reveal, only on a few blocks */
  var io = new IntersectionObserver(function (es) { es.forEach(function (e) { if (e.isIntersecting) { e.target.classList.add("in"); io.unobserve(e.target); } }); }, { threshold: .15 });
  document.querySelectorAll(".rv").forEach(function (el) { io.observe(el); });

  /* nav turns white after the photo */
  var nav = document.getElementById("nav"), hero = document.getElementById("top"), ticking = false;
  function frame() { ticking = false; nav.classList.toggle("solid", scrollY > hero.offsetHeight - 70); }
  addEventListener("scroll", function () { if (!ticking) { ticking = true; requestAnimationFrame(frame); } }, { passive: true });

  /* card carousel arrows */
  var track = document.getElementById("track"), prev = document.getElementById("prev"), next = document.getElementById("next");
  function step() { var c = track.querySelector(".card"); return c ? c.offsetWidth + 16 : 300; }
  /* in Arabic and Persian the track runs right to left: scrollLeft goes from 0 down */
  function sign() { return document.documentElement.dir === "rtl" ? -1 : 1; }
  function arrows() { var x = Math.abs(track.scrollLeft); prev.disabled = x < 8; next.disabled = x + track.clientWidth > track.scrollWidth - 8; }
  prev.onclick = function () { track.scrollBy({ left: -step() * sign(), behavior: "smooth" }); };
  next.onclick = function () { track.scrollBy({ left: step() * sign(), behavior: "smooth" }); };
  track.addEventListener("scroll", arrows, { passive: true }); addEventListener("resize", arrows);

  /* "download" buttons: straight to the store on a phone, to the store block on a computer */
  var ios = /iPhone|iPad|iPod/.test(navigator.userAgent || "") || (/Macintosh/.test(navigator.userAgent || "") && navigator.maxTouchPoints > 1);
  if (ios || android) document.querySelectorAll("[data-get]").forEach(function (a) { a.href = ios ? APPSTORE : PLAY; });

  /* gentle reveal for the feature blocks */
  document.querySelectorAll(".copy, .media, .mgrid > div").forEach(function (el) { el.classList.add("rv"); io.observe(el); });

  /* analytics (assets/analytics.js; nothing is sent without its ID) */
  function place(el) { var s = el.closest("section, header, nav, footer"); return s ? (s.id || s.className.split(" ")[0] || s.tagName.toLowerCase()) : "page"; }
  document.addEventListener("click", function (e) {
    var a = e.target.closest && e.target.closest("a.store, [data-get]");
    if (!a) return;
    if (a.classList.contains("store")) track("store_click", { store: a.href.indexOf("apple.com") >= 0 ? "app_store" : "google_play", place: place(a) });
    else track("get_click", { place: place(a), to: a.getAttribute("href").indexOf("#") === 0 ? "store_block" : (a.href.indexOf("apple.com") >= 0 ? "app_store" : "google_play") });
  });
  document.querySelectorAll(".qs details, details").forEach(function (d) {
    d.addEventListener("toggle", function () { if (d.open) { var q = d.querySelector("summary [data-i], summary"); track("faq_open", { q: (q && q.dataset && q.dataset.i) || "faq" }); } });
  });
  var seen = new IntersectionObserver(function (es) {
    es.forEach(function (e) { if (e.isIntersecting) { track("section_view", { section: e.target.id }); seen.unobserve(e.target); } });
  }, { threshold: 0.4 });
  document.querySelectorAll("section[id]").forEach(function (el) { seen.observe(el); });
  prev.addEventListener("click", function () { track("cards_arrow", { dir: "back" }); });
  next.addEventListener("click", function () { track("cards_arrow", { dir: "next" }); });

  apply(lang); frame(); arrows();
})();
