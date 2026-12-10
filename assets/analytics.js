/* Google Analytics 4 for the landing (all pages and /app/). GA_ID is the web stream's measurement ID in the separate site property "Quran Hifz site (quranhifz.net)" (569031140), not the Firebase app property; empty = nothing is sent.
   Automatic: page_view (the path shows the language: /, /ar/, /tr/...), source / medium / referrer, country, device, and the
   enhanced measurement of the stream (scroll depth, outbound clicks). Ours, from site.js: store_click, get_click, lang_change,
   faq_open, section_view, video_play, cards_arrow; from /app/: store_redirect. */
(function () {
  var GA_ID = "G-6QM6MXDXDS";
  window.dataLayer = window.dataLayer || [];
  function gtag() { window.dataLayer.push(arguments); }
  window.qhGA = GA_ID;
  window.qhTrack = function (name, params, done) {
    if (!GA_ID) { if (done) done(); return; }
    var p = params || {};
    if (done) { p.event_callback = done; p.event_timeout = 800; }
    gtag("event", name, p);
  };
  if (!GA_ID) return;
  var s = document.createElement("script");
  s.async = true;
  s.src = "https://www.googletagmanager.com/gtag/js?id=" + GA_ID;
  document.head.appendChild(s);
  gtag("js", new Date());
  gtag("config", GA_ID, { site_language: document.documentElement.lang || "en" });
})();
