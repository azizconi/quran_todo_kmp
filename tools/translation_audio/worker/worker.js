// Cloudflare Worker: serve per-ayah translation audio from R2; optionally generate it
// on first request with ElevenLabs and cache it forever. See ../README.md.
//
// GET /tr/<lang>/<voice>/<SSS><AAA>.mp3
// R2 layout:  audio/<lang>/<voice>/<SSS><AAA>.mp3   texts/<lang>.json
// texts/<lang>.json comes from `generate.py export_texts` and is the allow-list for
// lang/voice and the source of the text; the client never sends text.

const AYAH_COUNTS = [
  7, 286, 200, 176, 120, 165, 206, 75, 129, 109, 123, 111, 43, 52, 99, 128, 111, 110, 98, 135,
  112, 78, 118, 64, 77, 227, 93, 88, 69, 60, 34, 30, 73, 54, 45, 83, 182, 88, 75, 85,
  54, 53, 89, 59, 37, 35, 38, 29, 18, 45, 60, 49, 62, 55, 78, 96, 29, 22, 24, 13,
  14, 11, 11, 18, 12, 12, 30, 52, 52, 44, 28, 28, 20, 56, 40, 31, 50, 40, 46, 42,
  29, 19, 36, 25, 22, 17, 19, 26, 30, 20, 15, 21, 11, 8, 8, 19, 5, 8, 8, 11,
  11, 8, 3, 9, 5, 4, 7, 3, 6, 3, 5, 4, 5, 6,
];
const LANGS = new Set(["ru", "tg", "uz", "tr", "en"]);
const ROUTE = /^\/tr\/([a-z]{2})\/([a-z0-9]{1,32})\/(\d{3})(\d{3})\.mp3$/;
const CACHE = "public, max-age=31536000, immutable";

const hits = new Map(); // ip -> {minute, n}; per isolate, best effort
function rateLimited(ip, limit) {
  const minute = Math.floor(Date.now() / 60000);
  const h = hits.get(ip);
  if (!h || h.minute !== minute) {
    if (hits.size > 5000) hits.clear();
    hits.set(ip, { minute, n: 1 });
    return false;
  }
  h.n += 1;
  return h.n > limit;
}

const text = (status, msg) => new Response(msg, { status, headers: { "content-type": "text/plain" } });

function audioResponse(obj, request, status = 200) {
  const headers = new Headers({
    "content-type": "audio/mpeg",
    "cache-control": CACHE,
    "access-control-allow-origin": "*",
    "accept-ranges": "bytes",
    etag: obj.httpEtag || "",
  });
  let body = obj.body;
  if (obj.range && request.headers.get("range")) {
    status = 206;
    const { offset = 0, length = obj.size - offset } = obj.range;
    headers.set("content-range", `bytes ${offset}-${offset + length - 1}/${obj.size}`);
  }
  return new Response(body, { status, headers });
}

export default {
  async fetch(request, env) {
    if (request.method !== "GET" && request.method !== "HEAD") return text(405, "method not allowed");
    const m = ROUTE.exec(new URL(request.url).pathname);
    if (!m) return text(404, "not found");
    const [, lang, voice, sss, aaa] = m;
    const surah = parseInt(sss, 10), ayah = parseInt(aaa, 10);
    if (!LANGS.has(lang) || surah < 1 || surah > 114 || ayah < 1 || ayah > AYAH_COUNTS[surah - 1]) {
      return text(404, "not found");
    }

    const key = `audio/${lang}/${voice}/${sss}${aaa}.mp3`;
    const hit = await env.BUCKET.get(key, { range: request.headers });
    if (hit) return audioResponse(hit, request);

    if (env.ALLOW_GENERATE !== "1" || !env.ELEVENLABS_API_KEY) return text(404, "not generated");

    // Voice allow-list and text come only from the uploaded texts file.
    const textsObj = await env.BUCKET.get(`texts/${lang}.json`);
    if (!textsObj) return text(404, "not found");
    const data = await textsObj.json();
    const v = data.voices && data.voices[voice];
    const list = data.surahs && data.surahs[String(surah)];
    if (!v || !list || !list[ayah - 1]) return text(404, "not found");

    const ip = request.headers.get("cf-connecting-ip") || "unknown";
    if (rateLimited(ip, parseInt(env.RATE_LIMIT_PER_MIN || "20", 10))) {
      return new Response("too many requests", { status: 429, headers: { "retry-after": "60" } });
    }

    const body = { text: list[ayah - 1], model_id: v.model_id };
    if (v.language_code) body.language_code = v.language_code;
    if (v.voice_settings) body.voice_settings = v.voice_settings;
    if (v.context) {
      if (list[ayah - 2]) body.previous_text = list[ayah - 2];
      if (list[ayah]) body.next_text = list[ayah];
    }
    const fmt = data.output_format || "mp3_44100_64";
    const res = await fetch(
      `https://api.elevenlabs.io/v1/text-to-speech/${encodeURIComponent(v.voice_id)}?output_format=${fmt}`,
      {
        method: "POST",
        headers: { "xi-api-key": env.ELEVENLABS_API_KEY, "content-type": "application/json", accept: "audio/mpeg" },
        body: JSON.stringify(body),
      },
    );
    if (!res.ok) return text(502, "upstream error"); // never forward upstream bodies/headers
    const bytes = await res.arrayBuffer();
    if (bytes.byteLength === 0) return text(502, "upstream error");
    await env.BUCKET.put(key, bytes, { httpMetadata: { contentType: "audio/mpeg", cacheControl: CACHE } });
    return new Response(bytes, {
      headers: { "content-type": "audio/mpeg", "cache-control": CACHE, "access-control-allow-origin": "*" },
    });
  },
};
