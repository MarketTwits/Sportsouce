// Fixed upstream hosts. Only the SportSauce browser client's routes are exposed.
const routes = {
  GET: [
    /^start(?:\/[\w-]+(?:\/(?:info|promocode|distances|related-start-series|related-start-archive|refund-rules\/effective))?)?$/,
    /^(?:kind-of-sport|season|organizer|city|team|member-result|race\/analyze-results\/\d+|donations\/check)$/,
    /^(?:news(?:\/(?:category\/)?[\w-]+)?|news-category|hash-tag|album(?:\/[\w-]+)?|photo-archive\/starts|comment\/start\/\d+)$/,
    /^(?:trainer|workout|schedule|subscription\/grouped|club-settings|question|club\/v1\/public\/(?:catalog|schedule))$/,
    /^(?:product(?:\/[\w-]+)?|category|product-option|order\/user-history\/[\w-]+)$/,
    /^(?:authentication|user\/startsByUser(?:Id|Data)\/\d+|favorites\/\d+|external-registrations|member-template(?:\/\d+)?)$/,
    /^member-start(?:\/(?:paid|\d+\/(?:filters|unpaid-additional-fields)|receipts\/[\w-]+))?$/,
    /^identity\/(?:me\/completeness|team|unmatched-results|claims|candidates(?:\/dismissed)?|suggestions|invitations\/sent|registrations\/\d+\/transfer-options)$/,
    /^(?:notifications(?:\/unread-count)?|my-results\/(?:feed|series|summary|progress))$/,
  ],
  POST: [
    /^authentication\/(?:log-in|register|reset-password)$/,
    /^(?:comment(?:\/sub-comment)?|favorites|order(?:\/check)?|workout-request(?:\/price)?|donations|file\/upload|member-template|external-registrations)$/,
    /^member-start(?:\/(?:(?:\d+\/)?price|\d+\/(?:unpaid-additional-fields\/payment|additional-field-change-requests)|additional-field-change-requests\/\d+\/payment|payment\/[\w-]+\/yokassa-refund))?$/,
    /^identity\/(?:claims|trusted|registration-preview|missing-event-requests|candidates\/\d+\/(?:accept|dismiss|restore)|(?:suggestions|conflicts)\/\d+\/respond)$/,
    /^identity\/(?:team\/requests(?:\/\d+\/(?:accept|reject))?|registrations\/\d+\/(?:transfer|transfer-recipient|corrections)|invitations\/\d+\/(?:revoke|pay-fee))$/,
  ],
  PUT: [
    /^(?:user\/(?:\d+|attach-regs)|authentication\/change-password|member-start\/\d+\/repayment|identity\/team\/people\/\d+\/relation|(?:member-template|external-registrations)\/\d+)$/,
  ],
  PATCH: [/^(?:identity\/(?:me\/preferences|trusted\/\d+)|notifications\/(?:read-all|[\w-]+\/read))$/],
  DELETE: [/^(?:favorites|(?:member-template|external-registrations)\/\d+)$/],
};

const widths = new Set([48, 96, 160, 240, 320, 480, 640, 800, 960, 1200, 1600, 2048]);
const publicParams = new Set(["v", "version", "name", "user"]);

function imageTarget(url) {
  const match = /^\/images\/(\d+)$/.exec(url.pathname);
  const width = Number(match?.[1]);
  if (!widths.has(width) || url.searchParams.size !== 1) return null;
  const src = url.searchParams.get("src");
  if (!src || src.length > 2048 || !src.startsWith("https://cdn.sportsauce.ru/")) return null;
  const photo = URL.parse(src);
  if (!photo || photo.origin !== "https://cdn.sportsauce.ru" || photo.hash ||
      !/\.(?:png|jpe?g|webp)$/i.test(photo.pathname) ||
      [...photo.searchParams.keys()].some(key => !publicParams.has(key.toLowerCase()))) return null;

  // Match PhotoVariants so the browser shares resized images with native clients.
  const quality = width === 48 ? 40 : width <= 160 ? 65 : width <= 480 ? 72 : width <= 960 ? 78 : 82;
  const plain = encodeURIComponent(src).replaceAll("%3A", ":").replaceAll("%2F", "/");
  return `https://img.sportsauce.ru/insecure/rs:fit:${width}:${width}/q:${quality}/plain/${plain}@webp`;
}

function error(status, message) {
  return Response.json({ message }, { status, headers: { "Cache-Control": "no-store" } });
}

async function serve(request, url, ctx) {
  const method = request.headers.get("Access-Control-Request-Method");
  const preflight = request.method === "OPTIONS";
  const verb = preflight ? method : request.method;
  const image = imageTarget(url);
  const api = url.pathname.startsWith("/api/") && Object.hasOwn(routes, verb) &&
    routes[verb].some(rule => rule.test(url.pathname.slice(5)));
  if (!api && !(image && verb === "GET")) return error(404, "Unsupported route");
  if (preflight) {
    return new Response(null, { status: 204, headers: {
      "Access-Control-Allow-Methods": verb,
      "Access-Control-Allow-Headers": api ? "Authorization, Content-Type" : "Content-Type",
      "Access-Control-Max-Age": "600",
      "Cache-Control": "no-store",
    } });
  }

  // Cache only successful public WebP variants, without origin-specific headers.
  const cacheKey = image && new Request(url.origin + url.pathname + "?src=" + encodeURIComponent(url.searchParams.get("src")));
  if (image) {
    const cached = await caches.default.match(cacheKey);
    if (cached) return cached;
  }
  const headers = new Headers();
  if (api) {
    for (const name of ["Accept", "Content-Type", "Authorization"]) {
      if (request.headers.has(name)) headers.set(name, request.headers.get(name));
    }
  }
  const target = image || "https://api.sportsauce.ru" + url.pathname.slice(4) + url.search;
  const upstream = await fetch(target, {
    method: verb, headers, body: api ? request.body : null, redirect: "manual",
    cache: "no-store",
  });
  if (upstream.status >= 300 && upstream.status < 400) return error(502, "Unexpected redirect");
  const output = new Headers({ "Cache-Control": "no-store", "X-Content-Type-Options": "nosniff" });
  for (const name of ["Content-Type", "Retry-After", "Content-Disposition"]) {
    if (upstream.headers.has(name)) output.set(name, upstream.headers.get(name));
  }
  if (image && upstream.status === 200) {
    if (output.get("Content-Type")?.split(";")[0] !== "image/webp") return error(502, "Invalid image");
    output.set("Cache-Control", "public, max-age=86400");
  }
  const response = new Response(upstream.body, { status: upstream.status, headers: output });
  if (image && response.status === 200) ctx.waitUntil(caches.default.put(cacheKey, response.clone()));
  return response;
}

export default {
  async fetch(request, env, ctx) {
    const origin = request.headers.get("Origin");
    if (!origin || !env.ALLOWED_ORIGINS.split(",").includes(origin)) return error(403, "Origin not allowed");
    let result;
    try {
      result = await serve(request, new URL(request.url), ctx);
    } catch {
      result = error(502, "Upstream unavailable");
    }
    const response = new Response(result.body, result);
    response.headers.set("Access-Control-Allow-Origin", origin);
    response.headers.set("Access-Control-Expose-Headers", "Retry-After, Content-Disposition");
    response.headers.set("Vary", "Origin, Access-Control-Request-Method, Access-Control-Request-Headers");
    return response;
  },
};
