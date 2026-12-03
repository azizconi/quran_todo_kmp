(function () {
  var LANGS = window.QH_LANGS, T = window.QH_T, H1 = window.QH_H1, GAL = window.QH_GAL, LS = window.QH_LS;
  var CODES = LANGS.map(function (l) { return l.code; });
  var reduce = matchMedia("(prefers-reduced-motion: reduce)").matches;
  var APPSTORE = "https://apps.apple.com/app/id6797550498";
  var PLAY = "https://play.google.com/store/apps/details?id=tj.app.quran_todo&referrer=utm_source%3Dlanding%26utm_medium%3Dweb";

  /* English is the markup itself */
  T.en = { dl_on: "Download on the", get_on: "Get it on" };
  document.querySelectorAll("[data-i]").forEach(function (el) { T.en[el.dataset.i] = el.textContent; });

  /* language: ?lang= > manual choice > device language > English */
  function fromDevice() {
    var list = (navigator.languages && navigator.languages.length) ? navigator.languages : [navigator.language || "en"];
    for (var i = 0; i < list.length; i++) {
      var p = String(list[i]).toLowerCase().split("-")[0];
      if (p === "tr" || p === "az") return "tr";
      if (p === "tg") return "tg";
      if (p === "uz") return "uz";
      if (/^(ru|be|uk|kk|ky)$/.test(p)) return "ru";
      if (p === "en") return "en";
    }
    return "en";
  }
  var lang;
  try {
    var q = new URLSearchParams(location.search).get("lang");
    lang = CODES.indexOf(q) >= 0 ? q : (CODES.indexOf(localStorage.getItem("qh_lang")) >= 0 ? localStorage.getItem("qh_lang") : fromDevice());
  } catch (e) { lang = fromDevice(); }

  function shot(n) { return "assets/" + lang + "/" + n + ".webp"; }
  function tr(k) { var v = T[lang] && T[lang][k]; return v != null ? v : T.en[k]; }

  /* store buttons */
  var APPLE = '<svg viewBox="0 0 24 24" fill="currentColor"><path d="M16.37 12.6c-.02-2.2 1.8-3.26 1.88-3.31-1.03-1.5-2.62-1.7-3.18-1.72-1.35-.14-2.64.8-3.33.8-.69 0-1.74-.78-2.87-.76-1.47.02-2.83.86-3.59 2.18-1.53 2.66-.39 6.6 1.1 8.75.73 1.05 1.6 2.24 2.73 2.2 1.1-.05 1.51-.71 2.84-.71 1.32 0 1.7.71 2.86.69 1.18-.02 1.93-1.07 2.65-2.13.84-1.22 1.18-2.4 1.2-2.46-.03-.01-2.3-.88-2.3-3.5zM14.2 6.13c.6-.73 1.01-1.75.9-2.76-.87.04-1.92.58-2.54 1.3-.56.64-1.05 1.67-.92 2.66.97.08 1.96-.49 2.56-1.2z"/></svg>';
  var GP = '<svg viewBox="0 0 24 24"><path fill="#3DDC97" d="M3.6 2.2 13.4 12l-9.8 9.8c-.36-.2-.6-.6-.6-1.07V3.27c0-.47.24-.87.6-1.07z"/><path fill="#7FB2FF" d="m16.8 8.6-3.4 3.4-9.8-9.8c.3-.17.69-.19 1.03 0z"/><path fill="#E9BE62" d="m20.4 10.7-3.6-2.1-3.4 3.4 3.4 3.4 3.6-2.1c.75-.43.75-1.17 0-1.6z"/><path fill="#FF7A6B" d="m16.8 15.4-3.4-3.4-9.8 9.8c.34.19.73.17 1.03 0z"/></svg>';
  function stores() {
    var ua = navigator.userAgent || "", ios = /iPhone|iPad|iPod/.test(ua) || (/Macintosh/.test(ua) && navigator.maxTouchPoints > 1), android = /Android/.test(ua);
    var a = '<a class="store' + (android ? ' ghost' : '') + '" href="' + APPSTORE + '">' + APPLE + '<span><small>' + tr("dl_on") + '</small><b>App Store</b></span></a>';
    var g = '<a class="store' + (android ? '' : ' ghost') + '" href="' + PLAY + '">' + GP + '<span><small>' + tr("get_on") + '</small><b>Google Play</b></span></a>';
    var html = android ? g + a : a + g; /* the visitor's own store first */
    document.querySelectorAll("[data-stores]").forEach(function (el) { el.innerHTML = html; });
  }

  /* language menu */
  var lroot = document.getElementById("lang"), lbtn = document.getElementById("lbtn"), lmenu = document.getElementById("lmenu"), lcur = document.getElementById("lcur");
  lmenu.innerHTML = LANGS.map(function (l) { return '<button role="option" data-l="' + l.code + '">' + l.name + '<small>' + l.code.toUpperCase() + '</small></button>'; }).join("");
  lbtn.onclick = function (e) { e.stopPropagation(); var o = lroot.classList.toggle("open"); lbtn.setAttribute("aria-expanded", o); };
  document.addEventListener("click", function () { lroot.classList.remove("open"); lbtn.setAttribute("aria-expanded", "false"); });
  lmenu.querySelectorAll("button").forEach(function (b) {
    b.onclick = function () { try { localStorage.setItem("qh_lang", b.dataset.l); } catch (e) {} apply(b.dataset.l); };
  });

  function buildH1() {
    document.getElementById("h1").innerHTML = H1[lang].map(function (w, i) {
      return "<span class='w' style='transition-delay:" + (.08 + i * .09).toFixed(2) + "s'>" + w + "</span>";
    }).join(" ");
  }
  function buildGal() {
    document.getElementById("track").innerHTML = GAL[lang].map(function (g) {
      return "<div class='card'><div class='ph'><div class='scr'><img src='" + shot(g[0]) + "' alt='' loading='lazy'></div></div><b>" + g[1] + "</b><span>" + g[2] + "</span></div>";
    }).join("");
  }
  function apply(l) {
    lang = l;
    var meta = LANGS.filter(function (x) { return x.code === l; })[0];
    document.documentElement.lang = l;
    document.documentElement.classList.toggle("cyr", !!meta.cyr);
    lcur.textContent = l.toUpperCase();
    lmenu.querySelectorAll("button").forEach(function (b) { b.classList.toggle("on", b.dataset.l === l); });
    document.querySelectorAll("[data-i]").forEach(function (el) { el.textContent = tr(el.dataset.i); });
    document.querySelectorAll("img[data-shot]").forEach(function (im) { im.src = shot(im.dataset.shot); });
    var ruDocs = (l === "ru" || l === "tg" || l === "uz");
    document.getElementById("privacyLink").href = ruDocs ? "privacy/ru.html" : "privacy/";
    document.querySelector('footer a[href^="support"]').href = ruDocs ? "support/ru.html" : "support/";
    document.title = "Quran Hifz — " + H1[l].map(function (w) { return w.replace(/<[^>]+>/g, ""); }).join(" ");
    buildH1(); buildGal(); stores();
    var cur = document.querySelector(".step.on"); if (cur) setStory(cur, true);
    mem.reset();
    onScroll();
  }

  /* 12-lobed medallion: rounded lobes, no points */
  (function () {
    var s = document.getElementById("medal"), g = "";
    for (var k = 0; k < 3; k++) {
      var R = [92, 70, 46][k], r = [13, 10, 7][k], d = "";
      for (var i = 0; i < 12; i++) {
        var a = i / 12 * Math.PI * 2, x = R * Math.cos(a), y = R * Math.sin(a);
        d += "M" + (x + r).toFixed(2) + " " + y.toFixed(2) + "a" + r + " " + r + " 0 1 0 " + (-2 * r) + " 0a" + r + " " + r + " 0 1 0 " + (2 * r) + " 0";
      }
      g += "<path d='" + d + "' fill='none' stroke='#E9BE62' stroke-width='.35'/><circle r='" + R + "' fill='none' stroke='#3DDC97' stroke-width='.25'/>";
    }
    s.innerHTML = g;
  })();

  /* marquee of surah names */
  (function () {
    var AR = ["الفاتحة","البقرة","الكهف","مريم","يس","الرحمن","الواقعة","الملك","النبإ","الأعلى","الضحى","الشرح","القدر","العصر","الكوثر","الإخلاص","الفلق","الناس"];
    var LT = ["Al-Fatihah","Al-Baqarah","Al-Kahf","Maryam","Ya-Sin","Ar-Rahman","Al-Waqi'ah","Al-Mulk","An-Naba","Al-A'la","Ad-Duhaa","Ash-Sharh","Al-Qadr","Al-'Asr","Al-Kawthar","Al-Ikhlas","Al-Falaq","An-Nas"];
    var a = "", b = "";
    AR.forEach(function (x, i) { a += "<span class='ar'>" + x + "</span><i class='sep'></i>"; b += "<span class='lt'>" + LT[(i + 7) % LT.length] + "</span><i class='sep'></i>"; });
    document.getElementById("mq1").innerHTML = a + a; document.getElementById("mq2").innerHTML = b + b;
  })();

  /* reveal */
  var io = new IntersectionObserver(function (es) { es.forEach(function (e) { if (e.isIntersecting) { e.target.classList.add("in"); io.unobserve(e.target); } }); }, { threshold: .15, rootMargin: "0px 0px -5% 0px" });
  document.querySelectorAll(".rv").forEach(function (el) { io.observe(el); });

  /* glow cards follow the pointer */
  document.addEventListener("pointermove", function (e) {
    var c = e.target.closest && e.target.closest(".gc"); if (!c) return;
    var r = c.getBoundingClientRect(); c.style.setProperty("--x", (e.clientX - r.left) + "px"); c.style.setProperty("--y", (e.clientY - r.top) + "px");
  });

  /* hero intro + tilt */
  var hero = document.getElementById("top"), hp = document.getElementById("heroPhone"), spot = document.getElementById("spot");
  requestAnimationFrame(function () { setTimeout(function () { document.body.classList.add("ready"); document.getElementById("heroRing").style.strokeDashoffset = "34"; }, 60); });
  if (!reduce && matchMedia("(pointer:fine)").matches) {
    hero.addEventListener("pointermove", function (e) {
      var r = hero.getBoundingClientRect(), x = (e.clientX - r.left) / r.width, y = (e.clientY - r.top) / r.height;
      spot.style.setProperty("--mx", x * 100 + "%"); spot.style.setProperty("--my", y * 100 + "%");
      hp.style.setProperty("--ry", ((x - .5) * 14) + "deg"); hp.style.setProperty("--rx", ((.5 - y) * 8) + "deg");
    });
    hero.addEventListener("pointerleave", function () { hp.style.setProperty("--ry", "0deg"); hp.style.setProperty("--rx", "0deg"); });
  }

  /* counters */
  var cio = new IntersectionObserver(function (es) {
    es.forEach(function (e) {
      if (!e.isIntersecting) return; cio.unobserve(e.target);
      var el = e.target, to = +el.dataset.count, t0 = null;
      if (reduce) { el.textContent = to; return; }
      function f(t) { if (!t0) t0 = t; var p = Math.min(1, (t - t0) / 1800); el.textContent = Math.round(to * (1 - Math.pow(1 - p, 4))); if (p < 1) requestAnimationFrame(f); }
      requestAnimationFrame(f);
    });
  }, { threshold: .6 });
  document.querySelectorAll("[data-count]").forEach(function (el) { cio.observe(el); });

  /* bento 1: words of 2:255 opening one by one */
  (function () {
    var W = "ٱللَّهُ لَآ إِلَٰهَ إِلَّا هُوَ ٱلْحَىُّ ٱلْقَيُّومُ".split(" "), v = document.getElementById("v1");
    v.innerHTML = W.map(function (w) { return "<span>" + w + "</span>"; }).join(" ");
    var sp = v.querySelectorAll("span"), i = 0;
    if (reduce) { sp.forEach(function (s) { s.classList.add("on"); }); return; }
    setInterval(function () {
      if (i >= sp.length + 3) { sp.forEach(function (s) { s.classList.remove("on"); }); i = 0; return; }
      if (sp[i]) sp[i].classList.add("on"); i++;
    }, 520);
  })();
  /* bento 3: 30 juz ring */
  (function () {
    var s = document.getElementById("v3"), g = "", n = 30;
    for (var i = 0; i < n; i++) {
      var a0 = (i / n) * Math.PI * 2 - Math.PI / 2 + .025, a1 = ((i + 1) / n) * Math.PI * 2 - Math.PI / 2 - .025, R = 88;
      var c = i < 9 ? "#7FB2FF" : (i < 13 ? "#3DDC97" : "rgba(243,241,234,.12)");
      g += "<path d='M" + (100 + R * Math.cos(a0)).toFixed(2) + " " + (100 + R * Math.sin(a0)).toFixed(2) + " A" + R + " " + R + " 0 0 1 " + (100 + R * Math.cos(a1)).toFixed(2) + " " + (100 + R * Math.sin(a1)).toFixed(2) + "' stroke='" + c + "' stroke-width='9' fill='none' stroke-linecap='round'/>";
    }
    s.innerHTML = g;
  })();
  /* ramadan nights, reciter wave, progress map */
  (function () {
    var h = "", i;
    for (i = 0; i < 30; i++) h += "<i class='" + (i < 17 ? "f" : "") + "'></i>"; document.getElementById("nights").innerHTML = h; h = "";
    for (i = 0; i < 32; i++) h += "<i style='animation-delay:" + (-Math.random() * 1.4).toFixed(2) + "s'></i>"; document.getElementById("wave").innerHTML = h; h = "";
    for (i = 0; i < 60; i++) h += "<i class='" + (i >= 48 ? "b" : (i >= 40 && i % 3 ? "a" : "")) + "'></i>"; document.getElementById("map").innerHTML = h;
  })();

  /* story: sticky phone */
  var sp = document.getElementById("storyPhone"), imgs = sp.querySelectorAll("img"), front = 0, story = document.getElementById("story");
  var steps = [].slice.call(document.querySelectorAll(".step")), rail = document.getElementById("rail"), big = document.getElementById("bignum");
  rail.innerHTML = steps.map(function () { return "<i></i>"; }).join(""); var rails = rail.querySelectorAll("i");
  var COL = { em: "var(--em)", gold: "var(--gold)", cyan: "var(--cyan)", violet: "var(--violet)", sky: "var(--sky)", amber: "var(--amber)" };
  steps.forEach(function (s) { s.style.setProperty("--accent", COL[s.dataset.c]); });
  function setStory(step, force) {
    steps.forEach(function (s, i) { s.classList.toggle("on", s === step); rails[i].classList.toggle("on", s === step); });
    story.style.setProperty("--accent", COL[step.dataset.c]); big.textContent = step.dataset.n;
    var src = shot(step.dataset.shot); if (!force && imgs[front].getAttribute("src") === src) return;
    var back = 1 - front; imgs[back].src = src; imgs[back].classList.remove("out"); imgs[front].classList.add("out"); front = back;
  }
  var sio = new IntersectionObserver(function (es) { es.forEach(function (e) { if (e.isIntersecting) setStory(e.target); }); }, { rootMargin: "-45% 0px -45% 0px" });
  steps.forEach(function (s) { sio.observe(s); });

  /* "From memory" demo: Al-Ikhlas, Uthmani text as in the app */
  var AY = [["قُلْ","هُوَ","ٱللَّهُ","أَحَدٌ"],["ٱللَّهُ","ٱلصَّمَدُ"],["لَمْ","يَلِدْ","وَلَمْ","يُولَدْ"],["وَلَمْ","يَكُن","لَّهُۥ","كُفُوًا","أَحَدٌۢ"]], AN = ["١","٢","٣","٤"];
  var box = document.getElementById("ayat"), lsT = document.getElementById("lsTitle"), lsM = document.getElementById("lsMsg"), words = [];
  AY.forEach(function (a, i) {
    a.forEach(function (w) { var s = document.createElement("span"); s.className = "wd h"; s.textContent = w; s.dataset.a = i; box.appendChild(s); box.appendChild(document.createTextNode(" ")); words.push(s); });
    var m = document.createElement("span"); m.className = "am"; m.textContent = AN[i]; box.appendChild(m); box.appendChild(document.createTextNode(" "));
  });
  var BAD = 9;
  var mem = {
    timer: null, i: 0, running: false, tried: false,
    label: function (a) { lsT.textContent = LS[lang].t + (a + 1); },
    reset: function () { clearTimeout(this.timer); this.i = 0; this.tried = false; words.forEach(function (w) { w.className = reduce ? "wd" : "wd h"; }); lsM.textContent = ""; this.label(0); if (this.running) this.tick(); },
    tick: function () {
      var self = this;
      if (this.i >= words.length) { this.timer = setTimeout(function () { self.reset(); }, 3200); return; }
      var w = words[this.i]; this.label(+w.dataset.a);
      if (this.i === BAD && !this.tried) {
        this.tried = true; w.className = "wd bad"; lsM.textContent = LS[lang].bad + w.textContent + "»";
        this.timer = setTimeout(function () { w.className = "wd lit"; lsM.textContent = ""; self.i++; self.timer = setTimeout(function () { self.tick(); }, 650); }, 1700);
        return;
      }
      w.className = "wd lit"; this.i++; this.timer = setTimeout(function () { self.tick(); }, 560);
    }
  };
  if (!reduce) new IntersectionObserver(function (es) {
    es.forEach(function (e) {
      if (e.isIntersecting && !mem.running) { mem.running = true; mem.reset(); }
      else if (!e.isIntersecting && mem.running) { mem.running = false; clearTimeout(mem.timer); }
    });
  }, { threshold: .4 }).observe(document.getElementById("mushaf"));

  /* scroll: progress, nav, story tilt, pinned gallery */
  var nav = document.getElementById("nav"), prog = document.getElementById("prog");
  var gal = document.getElementById("gallery"), track = document.getElementById("track"), galbar = document.getElementById("galbar");
  var wide = matchMedia("(min-width:901px)"), ticking = false;
  function onScroll() {
    var y = scrollY, h = document.documentElement.scrollHeight - innerHeight;
    nav.classList.toggle("solid", y > 30); prog.style.width = (h > 0 ? y / h * 100 : 0) + "%";
    if (!wide.matches || reduce) return;
    var sr = story.getBoundingClientRect(), p = Math.max(0, Math.min(1, -sr.top / (sr.height - innerHeight)));
    sp.style.setProperty("--sy", (Math.sin(p * Math.PI * 3.5) * 12).toFixed(2) + "deg"); sp.style.setProperty("--sx", (Math.cos(p * Math.PI * 3.5) * 4).toFixed(2) + "deg");
    var gr = gal.getBoundingClientRect(), gp = Math.max(0, Math.min(1, -gr.top / (gr.height - innerHeight)));
    var pad = Math.max(16, (innerWidth - 1240) / 2), max = track.scrollWidth - innerWidth + pad;
    track.style.transform = "translate3d(" + (-gp * Math.max(0, max)).toFixed(1) + "px,0,0)"; galbar.style.width = (gp * 100) + "%";
  }
  addEventListener("scroll", function () { if (!ticking) { ticking = true; requestAnimationFrame(function () { ticking = false; onScroll(); }); } }, { passive: true });
  addEventListener("resize", onScroll);

  apply(lang);
})();
